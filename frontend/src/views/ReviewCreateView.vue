<template>
  <section class="panel">
    <div class="panel__header">
      <h2>创建 Review 任务</h2>
      <p>输入公开 GitHub Pull Request 链接，后端将创建任务并获取 PR 信息。</p>
    </div>

    <el-form label-position="top">
      <el-form-item label="PR 链接">
        <el-input
          placeholder="https://github.com/owner/repo/pull/123"
          size="large"
        />
      </el-form-item>

      <el-button type="primary" size="large">创建任务</el-button>
    </el-form>
  </section>
</template>
