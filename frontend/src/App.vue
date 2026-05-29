<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue';
import { createReviewTask, getReviewTask } from './api/reviews';
import type { ReviewTaskResponse } from './types/review';
import ReviewCreateView from './views/ReviewCreateView.vue';
import ReviewResultView from './views/ReviewResultView.vue';

const prUrl = ref('');
const task = ref<ReviewTaskResponse | null>(null);
const submitting = ref(false);
const polling = ref(false);
const requestError = ref<string | null>(null);
const activeTaskId = ref<string | null>(null);
let pollTimer: ReturnType<typeof setTimeout> | null = null;

const loading = computed(() => submitting.value || polling.value);

async function submitReviewTask() {
  if (!prUrl.value.trim()) {
    requestError.value = '请输入 GitHub Pull Request 链接';
    task.value = null;
    return;
  }

  stopPolling();
  submitting.value = true;
  requestError.value = null;

  try {
    const createdTask = await createReviewTask(prUrl.value.trim());
    task.value = createdTask;
    activeTaskId.value = createdTask.taskId;

    if (createdTask.status === 'PENDING' || createdTask.status === 'RUNNING') {
      schedulePoll(createdTask.taskId);
    } else {
      polling.value = false;
    }
  } catch (error) {
    task.value = null;
    activeTaskId.value = null;
    requestError.value = toErrorMessage(error);
  } finally {
    submitting.value = false;
  }
}

function schedulePoll(taskId: string) {
  polling.value = true;
  clearPollTimer();
  pollTimer = setTimeout(() => {
    void refreshTask(taskId);
  }, 1000);
}

async function refreshTask(taskId: string) {
  try {
    const latestTask = await getReviewTask(taskId);

    if (activeTaskId.value !== taskId) {
      return;
    }

    task.value = latestTask;

    if (latestTask.status === 'PENDING' || latestTask.status === 'RUNNING') {
      schedulePoll(taskId);
      return;
    }

    polling.value = false;
    clearPollTimer();
  } catch (error) {
    if (activeTaskId.value !== taskId) {
      return;
    }

    polling.value = false;
    clearPollTimer();
    requestError.value = toErrorMessage(error);
  }
}

function clearPollTimer() {
  if (pollTimer !== null) {
    clearTimeout(pollTimer);
    pollTimer = null;
  }
}

function stopPolling() {
  polling.value = false;
  clearPollTimer();
}

function toErrorMessage(error: unknown) {
  if (error instanceof Error && error.message) {
    return error.message;
  }

  return '请求失败，请稍后重试';
}

onBeforeUnmount(() => {
  stopPolling();
});
</script>

<template>
  <div class="app-shell">
    <header class="hero">
      <div class="hero__content">
        <p class="hero__eyebrow">AI PR Review 助手</p>
        <h1>输入 GitHub Pull Request 链接</h1>
        <p class="hero__description">
          第一阶段先打通真实 GitHub PR 数据获取与结构化 Review 展示流程。
        </p>
      </div>
    </header>

    <main class="workspace">
      <ReviewCreateView
        v-model:pr-url="prUrl"
        :submitting="submitting"
        @submit="submitReviewTask"
      />
      <ReviewResultView
        :task="task"
        :loading="loading"
        :request-error="requestError"
      />
    </main>
  </div>
</template>
