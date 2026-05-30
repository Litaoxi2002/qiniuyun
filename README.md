# AI PR Review 助手

## 项目简介

本项目是一个面向 GitHub Pull Request 的 AI 代码评审工具。

用户输入 GitHub PR 链接后，系统将自动获取 PR 基本信息、变更文件和 patch diff，再通过 AI Review 层输出结构化评审结果，帮助用户快速理解代码变更风险和修改建议。

当前比赛目标不仅是实现功能，还要通过持续 PR 的方式体现工程规范、代码质量和开发过程透明度。

## 当前阶段说明

当前仓库已完成第一阶段文档基础、前后端基础脚手架、ReviewTask 基础接口，以及 GitHub PR 基本信息、changed files、patch diff 的真实获取和 Mock AI 结构化评审输出，采用的产品策略是：

- GitHub PR 数据真实获取
- AI 分析结果先使用 Mock 输出

当前阶段的核心目标是先跑通完整主链路：

`输入 PR 链接 -> 创建 Review 任务 -> 获取 GitHub PR 数据 -> 生成结构化 Review 结果 -> 前端展示`

说明：

- 当前主分支已经具备可运行的后端服务、基础 ReviewTask 接口、GitHub PR 基本信息与变更文件 diff 获取能力、Mock AI 结构化结果输出，以及前端真实接口联调能力。
- 当前前端已补充示例 PR 填充、空状态引导和失败态下一步建议，提升演示体验。
- 当前本地开发通过 Vite `/api` 代理转发到后端 Spring Boot 服务，便于直接演示完整主链路。
- 当前仓库已配置 GitHub Actions CI，用于自动执行前后端测试与构建检查。
- 真实大模型 API 接入会在后续 PR 中补齐。

## 项目目标

第一阶段完成以下能力：

1. 支持输入 GitHub PR 链接
2. 支持真实获取 PR 基本信息
3. 支持真实获取 changed files 和 patch diff
4. 支持创建 ReviewTask 并跟踪状态
5. 通过 AI 抽象层输出结构化 Review 结果
6. 前端展示风险优先的评审页面

第一阶段暂不实现：

- 真实大模型 API 接入
- GitHub 评论回写
- 复杂 diff 分块
- 多平台代码托管支持

## 核心功能设计

第一阶段重点展示“结构化 AI Review 结果”，而不是简单文本回答。

前端结果页至少包含：

- PR 总结
- 总体风险等级
- 高风险问题列表
- 影响文件
- 问题原因
- 修改建议
- 可复制 Review 评论

## 技术栈

### 后端

- Java 17
- Spring Boot 3.x
- Maven
- MySQL
- Redis（预留，可后续接入）

### 前端

- Vue 3
- Vite
- Element Plus
- Vitest
- Vue Test Utils

### 集成与平台

- GitHub REST API
- AI 模型适配层（第一阶段使用 Mock 实现）

## 项目结构规划

```text
qiniuyun/
  backend/     后端服务
  frontend/    前端应用
  docs/        设计文档、PR 计划、开发记录
  sql/         初始化脚本
  scripts/     本地脚本
  README.md
  AGENTS.md
  .gitignore
```

## 架构概览

推荐采用“异步任务驱动”的实现方式：

1. 用户提交 GitHub PR 链接
2. 后端创建 ReviewTask
3. 后端异步获取 GitHub PR 信息与文件 diff
4. 后端调用 `AiReviewService`
5. 第一阶段由 `MockAiReviewService` 返回结构化 ReviewResult
6. 前端轮询任务状态并展示结果

这样做的好处是：

- 方便后续接入真实模型
- 更容易扩展任务状态管理
- 更适合比赛中的演示与工程化表达

## AI 适配策略

第一阶段要求：

- 不能把 Mock 结果直接写死在控制器或主业务代码里
- 必须定义 AI 抽象接口，例如 `AiReviewService`
- 提供 `MockAiReviewService` 实现
- 后续通过配置切换到 `RealAiReviewService`

当前阶段说明：

- GitHub 数据：真实获取
- AI 结果：Mock 输出
- 默认 Provider：`app.ai.provider=mock`

## 配置说明

后续会通过配置文件或环境变量管理以下配置：

- `GITHUB_TOKEN`
- `APP_AI_PROVIDER`
- AI API Key
- 模型地址
- 数据库连接信息

约束：

- 禁止在代码中硬编码 Token、API Key、数据库密码等敏感信息
- 对公开仓库，允许无 `GITHUB_TOKEN` 访问
- 如果配置了 `GITHUB_TOKEN`，则优先使用
- 当前默认通过 `app.ai.provider=mock` 启用 `MockAiReviewService`
- 后续新增 `RealAiReviewService` 后，可通过修改 `app.ai.provider` 切换实现

## 启动方式

当前状态：

- 后端 Spring Boot 服务可运行
- 前端 Vue 3 + Vite 页面可运行
- 本地开发默认通过 Vite 代理将 `/api/*` 请求转发到 `http://localhost:8080`

推荐本地启动顺序：

1. 启动后端
   - `cd backend`
   - `mvn "-Dmaven.repo.local=.m2/repository" spring-boot:run`
2. 启动前端
   - `cd frontend`
   - `corepack pnpm install`
   - `corepack pnpm dev`
3. 打开前端开发地址
   - 默认是 `http://localhost:5173`
4. 输入一个公开 GitHub PR 链接，或直接点击“填充示例 PR”
   - 当前推荐演示链接：`https://github.com/octocat/Hello-World/pull/9627`

推荐本地验证命令：

- 后端测试
  - `cd backend`
  - `mvn "-Dmaven.repo.local=.m2/repository" test`
- 前端测试
  - `cd frontend`
  - `corepack pnpm test`
- 前端构建
  - `cd frontend`
  - `corepack pnpm build`

当前已提供的后端接口：

- `GET /api/health`
- `POST /api/reviews`
- `GET /api/reviews/{taskId}`

当前 `POST /api/reviews`、`GET /api/reviews/{taskId}` 返回的 PR 数据已包含：

- 基本信息
- `changedFiles`
- 每个文件的 `filename`、`status`、`additions`、`deletions`、`changes`、`patch`

当前 `POST /api/reviews`、`GET /api/reviews/{taskId}` 返回的评审结果已包含：

- `summary`
- `overallRiskLevel`
- `highRiskIssues`
- `affectedFiles`
- `reviewComments`

当前前端已支持：

- 提交 GitHub PR 链接创建任务
- 一键填充推荐演示用的公开 GitHub PR
- 根据任务状态展示加载中、成功和失败结果
- 展示输入规则、当前阶段说明以及首次使用引导
- 展示风险总览区，包括任务状态、总体风险、仓库与分支信息、变更文件数和增删行统计
- 展示高风险问题列表、影响文件和可复制 Review 评论

演示建议：

1. 先启动后端，再启动前端
2. 在创建页点击“填充示例 PR”，快速进入完整链路
3. 重点展示结果页顶部的风险总览、高风险问题列表和可复制 Review 评论
4. 如果 GitHub 返回失败，可用失败态说明当前已经区分 PR 不存在、权限/限流和请求异常等场景

录屏演示资料：

- [录屏讲解稿](docs/project/2026-05-30-demo-script.md)
- [录屏前检查清单](docs/project/2026-05-30-demo-checklist.md)
- [第一阶段交付总结](docs/project/2026-05-30-phase1-delivery-summary.md)

## 第三方依赖与框架说明

当前已确定将使用的主要技术或依赖包括：

- Spring Boot
- Maven
- Vue 3
- Vite
- Element Plus
- Vitest
- Vue Test Utils
- GitHub REST API

后续如果新增：

- HTTP 客户端库
- JSON 处理库
- UI 组件
- AI 模型 SDK

必须同步更新本节说明其用途。

## 开发计划

首批开发将严格按“小 PR、单一职责、主分支可运行”的方式推进。

建议顺序：

1. 仓库初始化与文档基础建设
2. 后端 Spring Boot 脚手架
3. 前端 Vue 3 脚手架
4. ReviewTask 模型与基础接口
5. GitHub PR URL 解析与 PR 基本信息获取
6. changed files 和 patch diff 获取
7. AI 抽象层与 MockAiReviewService
8. 结构化 Review 页面展示
9. README 与开发记录完善

详细计划见：

- [设计文档](docs/superpowers/specs/2026-05-29-ai-pr-review-assistant-design.md)
- [首批 PR 计划](docs/project/2026-05-29-first-batch-pr-plan.md)
- [实施计划](docs/superpowers/plans/2026-05-29-phase1-foundation-plan.md)

## 开发记录

### 2026-05-29

- 明确比赛目标与评分重点
- 确定第一阶段采用“真实 GitHub 数据 + Mock AI 分析”策略
- 完成项目结构、核心数据模型、接口边界和阶段目标设计
- 产出设计文档、README 初稿、AGENTS 约束和首批 PR 计划
- 完成后端 Spring Boot 脚手架和 `/api/health` 健康检查接口
- 完成 `ReviewTask` 内存模型和 `POST /api/reviews`、`GET /api/reviews/{taskId}` 基础接口
- 完成前端 Vue 3 + Vite + Element Plus 脚手架与页面骨架
- 完成 GitHub PR URL 解析与 PR 基本信息真实获取
- 完成 GitHub changed files 和 patch diff 真实获取
- 完成 AI 抽象层与 `MockAiReviewService`，支持输出结构化 ReviewResult
- 完成前端与后端真实接口联调，打通提交与结果展示主流程
- 完成结果页仪表盘式展示优化，增强风险总览和问题卡片层次
- 完成示例 PR 填充、空状态引导和失败态建议，降低 demo 演示摩擦

### 2026-05-30

- 完成本地开发代理配置，前端可通过 Vite `/api` 代理直接联调后端
- 完成浏览器内真实联调验证，确认页面可提交公开 GitHub PR 并展示结构化结果
- 修复默认示例 PR 链接失效问题，降低首次演示失败概率
- 补充录屏讲解稿、录屏前检查清单和 README 收尾说明，用于比赛展示准备
- 接入 GitHub Actions CI，自动执行后端测试、后端构建、前端测试和前端构建
