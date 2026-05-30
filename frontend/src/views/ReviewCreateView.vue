<script setup lang="ts">
defineProps<{
  prUrl: string;
  submitting: boolean;
  helperMessage: string | null;
  demoPrUrl: string;
}>();

const emit = defineEmits<{
  'update:prUrl': [value: string];
  submit: [];
  fillDemo: [];
}>();
</script>

<template>
  <section class="panel">
    <div class="panel__header">
      <h2>创建 Review 任务</h2>
      <p>输入公开 GitHub Pull Request 链接，后端将创建任务并获取 PR 信息。</p>
    </div>

    <div class="create-guidance">
      <button
        class="demo-button"
        type="button"
        data-testid="fill-demo-pr"
        @click="emit('fillDemo')"
      >
        填充示例 PR
      </button>
      <p class="create-guidance__text">
        推荐演示用的公开 GitHub PR：
        <code>{{ demoPrUrl }}</code>
      </p>
    </div>

    <el-form label-position="top" @submit.prevent="emit('submit')">
      <el-form-item label="PR 链接">
        <el-input
          :model-value="prUrl"
          placeholder="https://github.com/owner/repo/pull/123"
          size="large"
          @update:model-value="emit('update:prUrl', $event)"
        />
      </el-form-item>

      <el-button
        type="primary"
        size="large"
        :loading="submitting"
        data-testid="submit-review-task"
        @click="emit('submit')"
      >
        创建任务
      </el-button>
    </el-form>

    <div class="create-hints">
      <p v-if="helperMessage" class="create-hints__message">{{ helperMessage }}</p>
      <p>仅支持 GitHub Pull Request 链接。</p>
      <p>当前阶段使用真实 GitHub 数据 + Mock AI 结果。</p>
    </div>
  </section>
</template>
