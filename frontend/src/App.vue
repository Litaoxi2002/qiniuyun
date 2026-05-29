<script setup lang="ts">
import ReviewCreateView from './views/ReviewCreateView.vue';
import ReviewResultView from './views/ReviewResultView.vue';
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
      <ReviewCreateView />
      <ReviewResultView />
    </main>
  </div>
</template>
