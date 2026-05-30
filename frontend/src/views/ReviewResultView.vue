<script setup lang="ts">
import { computed, onBeforeUnmount, ref } from 'vue';
import type { ReviewComment, ReviewTaskResponse } from '../types/review';

const props = defineProps<{
  task: ReviewTaskResponse | null;
  loading: boolean;
  requestError: string | null;
}>();

const commentActionState = ref<{
  key: string | null;
  status: 'copied' | 'failed' | null;
}>({
  key: null,
  status: null
});
let commentActionResetTimer: ReturnType<typeof setTimeout> | null = null;

const reviewResult = computed(() => props.task?.reviewResult ?? null);
const pullRequest = computed(() => props.task?.pullRequest ?? null);

const fileMetrics = computed(() => {
  const files = pullRequest.value?.files ?? [];

  return files.reduce(
    (metrics, file) => {
      metrics.additions += file.additions;
      metrics.deletions += file.deletions;
      metrics.changes += file.changes;
      return metrics;
    },
    {
      additions: 0,
      deletions: 0,
      changes: 0
    }
  );
});

const repoPath = computed(() => {
  if (!pullRequest.value) {
    return '等待 GitHub PR 数据';
  }

  return `${pullRequest.value.owner}/${pullRequest.value.repo}`;
});

const branchFlow = computed(() => {
  if (!pullRequest.value) {
    return '等待分支信息';
  }

  return `${pullRequest.value.baseBranch} ← ${pullRequest.value.headBranch}`;
});

const reviewComments = computed(() => reviewResult.value?.reviewComments ?? []);
const highRiskIssues = computed(() => reviewResult.value?.highRiskIssues ?? []);
const prioritizedFiles = computed(() => {
  const filenames = [
    ...highRiskIssues.value.map((issue) => issue.filename),
    ...reviewComments.value.map((comment) => comment.filename)
  ].filter(Boolean);

  return [...new Set(filenames)];
});

const overviewTitle = computed(() => {
  if (props.requestError) {
    return '请求失败';
  }

  if (!props.task) {
    return '等待创建任务';
  }

  if (props.task.status === 'FAILED') {
    return '任务失败';
  }

  if (props.loading || props.task.status === 'PENDING' || props.task.status === 'RUNNING') {
    return '正在生成结构化 Review';
  }

  return '结构化 Review 已生成';
});

const overviewDescription = computed(() => {
  if (props.requestError) {
    return props.requestError;
  }

  if (!props.task) {
    return '先输入一个 GitHub PR 链接并创建任务，这里会优先展示任务状态、总体风险和改动规模。';
  }

  if (props.task.status === 'FAILED') {
    return props.task.errorMessage ?? '任务执行失败，请检查 GitHub PR 链接或后端日志。';
  }

  if (props.task.status === 'PENDING') {
    return '正在获取 GitHub PR 数据，请稍候查看任务状态和改动规模。';
  }

  if (props.loading || props.task.status === 'RUNNING') {
    return '正在生成结构化 Review，请稍候查看风险等级和问题列表。';
  }

  return reviewResult.value?.summary ?? 'Review 已完成。';
});

const failureSuggestion = computed(() => {
  const message = props.requestError ?? props.task?.errorMessage ?? null;

  if (props.task?.status !== 'FAILED' && !message) {
    return null;
  }

  return buildFailureSuggestion(message);
});

function buildFailureSuggestion(message: string | null) {
  const normalizedMessage = message?.toLowerCase() ?? '';

  if (
    normalizedMessage.includes('only github pull request urls are supported')
    || normalizedMessage.includes('prurl must not be blank')
  ) {
    return '请检查 PR 链接格式，并优先尝试公开仓库的 Pull Request 后重试。';
  }

  if (normalizedMessage.includes('pull request not found')) {
    return '请确认该 PR 仍然存在，并检查仓库或 PR 编号是否正确。';
  }

  if (
    normalizedMessage.includes('token is invalid')
    || normalizedMessage.includes('missing required access')
    || normalizedMessage.includes('forbidden')
    || normalizedMessage.includes('rate limited')
  ) {
    return '请检查 GitHub Token 权限或访问频率，也可以先用公开仓库 PR 验证当前链路。';
  }

  if (
    normalizedMessage.includes('network')
    || normalizedMessage.includes('request failed')
    || normalizedMessage.includes('请求失败')
  ) {
    return '请检查后端服务或网络连接，确认服务可访问后再稍后重试。';
  }

  return '请根据错误信息检查 PR 链接、访问权限或网络状态后重试。';
}

function statusLabel(status: ReviewTaskResponse['status'] | null) {
  switch (status) {
    case 'PENDING':
      return 'PENDING';
    case 'RUNNING':
      return 'RUNNING';
    case 'SUCCESS':
      return 'SUCCESS';
    case 'FAILED':
      return 'FAILED';
    default:
      return 'WAITING';
  }
}

function riskLabel() {
  return reviewResult.value?.overallRiskLevel ?? '待分析';
}

function toneClassByStatus(status: ReviewTaskResponse['status'] | null) {
  switch (status) {
    case 'FAILED':
      return 'is-danger';
    case 'SUCCESS':
      return 'is-success';
    case 'RUNNING':
      return 'is-running';
    case 'PENDING':
      return 'is-pending';
    default:
      return 'is-neutral';
  }
}

function toneClassByRisk(riskLevel: string | null | undefined) {
  switch (riskLevel) {
    case 'HIGH':
      return 'is-danger';
    case 'MEDIUM':
      return 'is-warning';
    case 'LOW':
      return 'is-success';
    default:
      return 'is-neutral';
  }
}

function buildCommentText(comment: ReviewComment) {
  return `${comment.filename}：${comment.body}`;
}

function commentKey(comment: ReviewComment, index: number) {
  return `${comment.filename}-${index}`;
}

async function copyComment(comment: ReviewComment, index: number) {
  const text = buildCommentText(comment);

  if (navigator.clipboard?.writeText) {
    try {
      await navigator.clipboard.writeText(text);
      setCommentActionState(comment, index, 'copied');
      return;
    } catch {
      // Fall through to the document copy fallback below.
    }
  }

  setCommentActionState(comment, index, fallbackCopyText(text) ? 'copied' : 'failed');
}

function fallbackCopyText(text: string) {
  const textarea = document.createElement('textarea');
  textarea.value = text;
  textarea.setAttribute('readonly', 'true');
  textarea.style.position = 'fixed';
  textarea.style.opacity = '0';
  textarea.style.pointerEvents = 'none';

  document.body.appendChild(textarea);
  textarea.focus();
  textarea.select();

  try {
    return document.execCommand('copy');
  } catch {
    return false;
  } finally {
    textarea.remove();
  }
}

function setCommentActionState(
  comment: ReviewComment,
  index: number,
  status: 'copied' | 'failed'
) {
  commentActionState.value = {
    key: commentKey(comment, index),
    status
  };

  if (commentActionResetTimer !== null) {
    clearTimeout(commentActionResetTimer);
  }

  commentActionResetTimer = setTimeout(() => {
    commentActionState.value = {
      key: null,
      status: null
    };
    commentActionResetTimer = null;
  }, 1800);
}

function commentButtonLabel(comment: ReviewComment, index: number) {
  const key = commentKey(comment, index);

  if (commentActionState.value.key !== key) {
    return '复制评论';
  }

  if (commentActionState.value.status === 'failed') {
    return '复制失败，请重试';
  }

  return '已复制';
}

onBeforeUnmount(() => {
  if (commentActionResetTimer !== null) {
    clearTimeout(commentActionResetTimer);
  }
});
</script>

<template>
  <section class="panel review-panel">
    <div class="panel__header">
      <h2>Review 结果</h2>
      <p>按风险优先展示结构化评审结果，方便演示价值和继续人工审阅。</p>
    </div>

    <div class="review-layout">
      <article class="overview-hero">
        <div class="overview-hero__header">
          <div>
            <span class="overview-hero__kicker">风险总览</span>
            <h3>{{ overviewTitle }}</h3>
            <p>{{ overviewDescription }}</p>
          </div>

          <div class="overview-badges">
            <div class="status-chip" :class="toneClassByStatus(task?.status ?? null)">
              <span class="status-chip__label">任务状态</span>
              <strong>{{ statusLabel(task?.status ?? null) }}</strong>
            </div>
            <div class="status-chip" :class="toneClassByRisk(reviewResult?.overallRiskLevel)">
              <span class="status-chip__label">总体风险</span>
              <strong>{{ riskLabel() }}</strong>
            </div>
          </div>
        </div>

        <div class="overview-main">
          <div class="overview-main__summary">
            <p class="overview-main__repo">{{ repoPath }}</p>
            <h4>{{ pullRequest?.title || '等待 PR 标题' }}</h4>
            <p class="overview-main__meta">
              {{ branchFlow }}
              <template v-if="pullRequest">
                · PR #{{ pullRequest.number }} · 作者 {{ pullRequest.author }}
              </template>
            </p>
          </div>

          <div class="overview-metrics">
            <article class="overview-metric">
              <span>变更文件</span>
              <strong>{{ pullRequest?.changedFiles ?? 0 }} 个文件</strong>
            </article>
            <article class="overview-metric">
              <span>新增行数</span>
              <strong>+{{ fileMetrics.additions }}</strong>
            </article>
            <article class="overview-metric">
              <span>删除行数</span>
              <strong>-{{ fileMetrics.deletions }}</strong>
            </article>
            <article class="overview-metric">
              <span>总变更量</span>
              <strong>{{ fileMetrics.changes }}</strong>
            </article>
          </div>
        </div>
      </article>

      <template v-if="task?.status === 'SUCCESS' && pullRequest && reviewResult">
        <section class="review-section">
          <div class="review-section__header">
            <h3>高风险问题列表</h3>
            <p>按问题、原因和修改建议拆解展示，避免只输出一段模型文本。</p>
          </div>

          <div class="issue-list">
            <article
              v-for="issue in highRiskIssues"
              :key="`${issue.filename}-${issue.title}`"
              class="issue-card"
            >
              <div class="issue-card__header">
                <div>
                  <p class="issue-card__file">{{ issue.filename }}</p>
                  <h4>{{ issue.title }}</h4>
                </div>
                <span class="issue-risk" :class="toneClassByRisk(issue.riskLevel)">
                  {{ issue.riskLevel }}
                </span>
              </div>

              <dl class="issue-card__content">
                <div>
                  <dt>问题</dt>
                  <dd>{{ issue.problem }}</dd>
                </div>
                <div>
                  <dt>原因</dt>
                  <dd>{{ issue.reason }}</dd>
                </div>
                <div>
                  <dt>建议</dt>
                  <dd>{{ issue.suggestion }}</dd>
                </div>
              </dl>
            </article>
          </div>
        </section>

        <div class="detail-grid">
          <section class="review-section review-section--compact">
            <div class="review-section__header">
              <h3>优先关注文件</h3>
              <p>基于结构化结果和变更上下文给出建议优先审阅的文件。</p>
            </div>

            <ul class="file-list">
              <li v-for="filename in prioritizedFiles" :key="filename">
                <span class="file-list__dot" />
                <code>{{ filename }}</code>
              </li>
            </ul>
          </section>

          <section class="review-section review-section--compact">
            <div class="review-section__header">
              <h3>可复制 Review 评论</h3>
              <p>可直接带到 GitHub Review 流程中继续人工处理。</p>
            </div>

            <div class="comment-list">
              <article
                v-for="(comment, index) in reviewComments"
                :key="commentKey(comment, index)"
                class="comment-card"
              >
                <div class="comment-card__header">
                  <code>{{ comment.filename }}</code>
                  <button
                    class="copy-button"
                    type="button"
                    :data-testid="`copy-comment-${index}`"
                    @click="copyComment(comment, index)"
                  >
                    {{ commentButtonLabel(comment, index) }}
                  </button>
                </div>
                <p>{{ comment.body }}</p>
              </article>
            </div>
          </section>
        </div>
      </template>

      <section
        v-else-if="failureSuggestion"
        class="review-section review-section--compact review-section--support"
      >
        <div class="review-section__header">
          <h3>下一步建议</h3>
          <p>{{ failureSuggestion }}</p>
        </div>
      </section>
    </div>
  </section>
</template>
