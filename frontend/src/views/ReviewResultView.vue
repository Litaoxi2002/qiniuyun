<script setup lang="ts">
import type { ReviewTaskResponse } from '../types/review';

defineProps<{
  task: ReviewTaskResponse | null;
  loading: boolean;
  requestError: string | null;
}>();
</script>

<template>
  <section class="panel">
    <div class="panel__header">
      <h2>Review 结果</h2>
      <p>这里展示任务状态、PR 概览、风险问题和可复制 Review 评论。</p>
    </div>

    <div v-if="!task && !requestError" class="result-grid">
      <article class="result-card">
        <span class="result-card__label">任务状态</span>
        <strong>等待创建任务</strong>
      </article>
      <article class="result-card">
        <span class="result-card__label">总体风险</span>
        <strong>待分析</strong>
      </article>
      <article class="result-card result-card--wide">
        <span class="result-card__label">结果占位</span>
        <p>提交 GitHub PR 链接后，这里会显示结构化评审结果。</p>
      </article>
    </div>

    <div v-else class="result-grid">
      <article class="result-card">
        <span class="result-card__label">任务状态</span>
        <strong>{{ task?.status || 'FAILED' }}</strong>
      </article>
      <article class="result-card">
        <span class="result-card__label">总体风险</span>
        <strong>{{ task?.reviewResult?.overallRiskLevel || '待分析' }}</strong>
      </article>
      <article class="result-card result-card--wide" v-if="loading">
        <span class="result-card__label">处理中</span>
        <p>正在获取最新 Review 结果，请稍候。</p>
      </article>
      <article class="result-card result-card--wide" v-else-if="requestError">
        <span class="result-card__label">请求失败</span>
        <p>{{ requestError }}</p>
      </article>
      <article class="result-card result-card--wide" v-else-if="task?.status === 'FAILED'">
        <span class="result-card__label">失败原因</span>
        <p>{{ task.errorMessage }}</p>
      </article>
      <template v-else-if="task?.pullRequest && task.reviewResult">
        <article class="result-card result-card--wide">
          <span class="result-card__label">PR 概要</span>
          <p>{{ task.pullRequest.title }}</p>
          <p>{{ task.reviewResult.summary }}</p>
        </article>
        <article class="result-card result-card--wide">
          <span class="result-card__label">高风险问题</span>
          <div
            v-for="issue in task.reviewResult.highRiskIssues"
            :key="`${issue.filename}-${issue.title}`"
            class="result-issue"
          >
            <p>{{ issue.title }}</p>
            <p>{{ issue.problem }}</p>
            <p>{{ issue.reason }}</p>
            <p>{{ issue.suggestion }}</p>
          </div>
        </article>
        <article class="result-card result-card--wide">
          <span class="result-card__label">影响文件</span>
          <p v-for="filename in task.reviewResult.affectedFiles" :key="filename">{{ filename }}</p>
        </article>
        <article class="result-card result-card--wide">
          <span class="result-card__label">可复制 Review 评论</span>
          <p v-for="comment in task.reviewResult.reviewComments" :key="`${comment.filename}-${comment.body}`">
            {{ comment.filename }}：{{ comment.body }}
          </p>
        </article>
      </template>
    </div>
  </section>
</template>
