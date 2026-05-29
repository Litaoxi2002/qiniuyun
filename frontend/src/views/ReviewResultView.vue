<template>
  <section class="panel">
    <div class="panel__header">
      <h2>Review 结果预览</h2>
      <p>这里将展示 PR 总结、风险等级、高风险问题和可复制 Review 评论。</p>
    </div>

    <div class="result-grid">
      <article class="result-card">
        <span class="result-card__label">任务状态</span>
        <strong>待接入后端接口</strong>
      </article>
      <article class="result-card">
        <span class="result-card__label">总体风险</span>
        <strong>待分析</strong>
      </article>
      <article class="result-card result-card--wide">
        <span class="result-card__label">结果占位</span>
        <p>完成 GitHub PR 获取和 Mock AI 分析后，这里会显示结构化评审结果。</p>
      </article>
    </div>
  </section>
</template>
