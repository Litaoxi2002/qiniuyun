# Phase 1 Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用小 PR 节奏完成第一阶段基础建设，让项目具备“真实 GitHub 数据获取 + Mock AI 评审输出 + 前端结构化展示”的完整可演示主链路。

**Architecture:** 采用单仓库结构，前后端分目录维护，后端使用异步 ReviewTask 驱动 GitHub 拉取与 AI 评审流程，AI 层通过接口抽象隔离 Mock 和后续真实模型实现。第一阶段优先保证文档、脚手架、接口边界和主链路稳定，再逐步补齐结果展示与 README 开发记录。

**Tech Stack:** Java 17, Spring Boot 3.x, Maven, Vue 3, Vite, Element Plus, GitHub REST API

---

## 文件结构映射

- 根目录 `README.md`：项目背景、阶段说明、技术栈、启动方式、依赖说明、开发记录
- 根目录 `AGENTS.md`：协作者与编码代理约束
- `backend/`：后端服务
- `frontend/`：前端应用
- `docs/project/2026-05-29-first-batch-pr-plan.md`：首批 PR 计划
- `docs/superpowers/specs/2026-05-29-ai-pr-review-assistant-design.md`：设计文档

### Task 1: 文档基线与比赛材料

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\README.md`
- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\AGENTS.md`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\docs\project\2026-05-29-first-batch-pr-plan.md`

- [ ] **Step 1: 校对文档范围与比赛要求**

核对文档是否明确写出以下内容：

```text
项目背景
第一阶段范围
真实 GitHub 数据 + Mock AI 策略
技术栈
后续小 PR 节奏
README 持续维护要求
```

- [ ] **Step 2: 运行文档关键字自检**

Run: `rg -n "Mock AI|GitHub|PR|技术栈|开发记录" README.md AGENTS.md docs/project/2026-05-29-first-batch-pr-plan.md`

Expected: 输出上述文档中的关键章节，确认信息覆盖完整。

- [ ] **Step 3: 提交文档基线 PR**

```bash
git add README.md AGENTS.md docs/project/2026-05-29-first-batch-pr-plan.md docs/superpowers/specs/2026-05-29-ai-pr-review-assistant-design.md
git commit -m "docs: add project foundation docs and phase1 plan"
```

### Task 2: 后端脚手架与健康检查

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\pom.xml`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\CodeReviewApplication.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\controller\HealthController.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\test\java\com\example\codereview\CodeReviewApplicationTests.java`

- [ ] **Step 1: 初始化 Spring Boot 工程结构**

创建如下骨架：

```text
backend/
  pom.xml
  src/main/java/com/example/codereview/
  src/test/java/com/example/codereview/
```

- [ ] **Step 2: 提供最小可启动应用与健康检查接口**

目标接口：

```java
@RestController
@RequestMapping("/api/health")
public class HealthController {
    @GetMapping
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }
}
```

- [ ] **Step 3: 运行后端测试**

Run: `mvn test`

Expected: Spring Boot 上下文测试通过。

- [ ] **Step 4: 提交后端脚手架 PR**

```bash
git add backend README.md
git commit -m "feat: scaffold backend service with health endpoint"
```

### Task 3: 前端脚手架与页面骨架

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\package.json`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\main.ts`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\App.vue`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\views\ReviewCreateView.vue`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\views\ReviewResultView.vue`

- [ ] **Step 1: 初始化 Vue 3 + Vite + Element Plus**

保留最小页面结构：

```text
frontend/src/
  App.vue
  main.ts
  views/
    ReviewCreateView.vue
    ReviewResultView.vue
```

- [ ] **Step 2: 构建基础页面壳**

页面至少包含：

```text
PR 链接输入区域
任务状态区域
Review 结果占位区域
```

- [ ] **Step 3: 启动前端验证**

Run: `npm run dev`

Expected: 本地开发服务器启动，页面可访问。

- [ ] **Step 4: 提交前端脚手架 PR**

```bash
git add frontend README.md
git commit -m "feat: scaffold frontend app and review pages"
```

### Task 4: ReviewTask 与基础 API

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\domain\ReviewTask.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\dto\CreateReviewRequest.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\controller\ReviewController.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\service\ReviewTaskService.java`

- [ ] **Step 1: 定义任务领域模型**

任务状态至少包含：

```java
public enum ReviewTaskStatus {
    PENDING,
    RUNNING,
    SUCCESS,
    FAILED
}
```

- [ ] **Step 2: 提供最小接口**

接口目标：

```text
POST /api/reviews
GET /api/reviews/{taskId}
```

- [ ] **Step 3: 使用内存存储先跑通流程**

实现要求：

```text
先不接数据库
先支持创建任务、查询任务
先把状态流转跑通
```

- [ ] **Step 4: 运行接口测试**

Run: `mvn test`

Expected: 创建任务与查询任务的测试通过。

- [ ] **Step 5: 提交基础 API PR**

```bash
git add backend README.md
git commit -m "feat: add review task domain and basic review APIs"
```

### Task 5: GitHub PR 解析与元数据获取

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\github\GitHubPrUrlParser.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\github\GitHubClient.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\domain\PullRequestSnapshot.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\test\java\com\example\codereview\github\GitHubPrUrlParserTest.java`

- [ ] **Step 1: 实现 GitHub PR URL 解析**

必须支持：

```text
https://github.com/{owner}/{repo}/pull/{number}
```

- [ ] **Step 2: 实现 PR 基本信息拉取**

至少拉取：

```text
owner
repo
prNumber
title
author
state
baseBranch
headBranch
htmlUrl
```

- [ ] **Step 3: 处理无 Token 与有 Token 两种模式**

配置要求：

```text
支持环境变量或配置文件读取 GITHUB_TOKEN
配置存在时优先使用
未配置时允许访问公开仓库
```

- [ ] **Step 4: 运行解析与接口验证**

Run: `mvn test`

Expected: URL 解析测试通过；公开 PR 的基础拉取流程可验证。

- [ ] **Step 5: 提交 GitHub 元数据 PR**

```bash
git add backend README.md
git commit -m "feat: add github pr parser and metadata fetch"
```

### Task 6: changed files 与 patch diff 获取

**Files:**

- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\github\GitHubClient.java`
- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\domain\PullRequestSnapshot.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\domain\PullRequestFileSnapshot.java`

- [ ] **Step 1: 扩展 PR 文件快照模型**

每个文件至少包含：

```text
filename
status
additions
deletions
changes
patch
```

- [ ] **Step 2: 拉取 changed files 并容忍 patch 缺失**

实现要求：

```text
单文件 patch 为空时继续执行
不要因为个别文件缺少 patch 直接失败
```

- [ ] **Step 3: 更新任务详情接口输出**

目标：

```text
GET /api/reviews/{taskId}
返回 PR 基本信息和文件变更列表
```

- [ ] **Step 4: 提交 changed files PR**

```bash
git add backend README.md
git commit -m "feat: fetch github changed files and patch diff"
```

### Task 7: AI 抽象层与 Mock Review 结果

**Files:**

- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\ai\AiReviewService.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\ai\MockAiReviewService.java`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\domain\ReviewResult.java`
- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\backend\src\main\java\com\example\codereview\service\ReviewTaskService.java`

- [ ] **Step 1: 定义 AI 接口和结果模型**

目标接口：

```java
public interface AiReviewService {
    ReviewResult review(PullRequestSnapshot snapshot);
}
```

- [ ] **Step 2: 提供稳定的 Mock 结构化结果**

至少输出：

```text
summary
overallRiskLevel
highRiskIssues
reviewComments
affectedFiles
```

- [ ] **Step 3: 将 ReviewTask 主流程接入 AI 抽象层**

要求：

```text
控制器不直接拼接 Mock 数据
主流程只依赖 AiReviewService
```

- [ ] **Step 4: 提交 Mock AI PR**

```bash
git add backend README.md
git commit -m "feat: add ai abstraction and mock review service"
```

### Task 8: 前端结构化结果展示

**Files:**

- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\views\ReviewCreateView.vue`
- Modify: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\views\ReviewResultView.vue`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\components\RiskSummaryCard.vue`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\components\HighRiskIssueList.vue`
- Create: `C:\Users\lihuzhi\Documents\qiniuyun\frontend\src\components\ReviewCommentPanel.vue`

- [ ] **Step 1: 接入创建任务和查询任务接口**

前端最小流程：

```text
输入 PR URL
提交创建任务
轮询任务状态
成功后跳转或刷新结果区
```

- [ ] **Step 2: 按风险优先渲染结构化结果**

页面必须展示：

```text
PR 总结
总体风险等级
高风险问题列表
影响文件
问题原因
修改建议
可复制 Review 评论
```

- [ ] **Step 3: 验证成功态与失败态**

Run: `npm run dev`

Expected: 能看到成功结果；输入异常或任务失败时有明确提示。

- [ ] **Step 4: 提交结果页 PR**

```bash
git add frontend README.md
git commit -m "feat: render structured review result page"
```

## 自检清单

- [ ] `README.md` 与当前代码状态一致，不夸大已完成功能
- [ ] 所有新增依赖都写入 `README.md`
- [ ] 所有敏感配置都通过环境变量或配置文件读取
- [ ] Mock AI 没有直接写死在控制器
- [ ] 主分支在每个 PR 合并后都能运行或至少完成对应验证

## 执行交接

Plan complete and saved to `docs/superpowers/plans/2026-05-29-phase1-foundation-plan.md`. Two execution options:

1. Subagent-Driven (recommended) - I dispatch a fresh subagent per task, review between tasks, fast iteration
2. Inline Execution - Execute tasks in this session using executing-plans, batch execution with checkpoints

Which approach?
