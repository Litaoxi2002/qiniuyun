# AI PR Review 助手设计文档

## 1. 项目背景

本项目面向比赛题目“AI PR Review 助手”。

产品目标是：用户输入 GitHub Pull Request 链接后，系统自动获取 PR 基本信息与代码变更，经过 AI Review 分析层处理后，输出结构化的代码评审结果，并在前端页面中展示。

比赛要求直接影响实现策略：

- 必须通过持续、小步的 PR 方式开发，不能最后一次性提交全部代码。
- 每个 PR 只聚焦一个小功能或一个明确改动点。
- 每次 PR 合并后，主分支都必须保持可运行状态。
- `README` 必须说明项目背景、功能、技术栈、启动方式、第三方依赖和开发记录。
- 使用的第三方库、框架、UI 组件或模型 API 都必须在 `README` 中说明。

## 2. 第一阶段范围

第一阶段采用“真实 GitHub 数据接入 + Mock AI 评审输出”的策略。

第一阶段包含：

- 解析 GitHub Pull Request 链接
- 创建 Review 任务
- 从 GitHub 获取 PR 基本信息
- 从 GitHub 获取 changed files 和 patch diff
- 通过 `AiReviewService` 生成结构化 Review 结果
- 第一阶段使用 `MockAiReviewService`
- 前端展示 PR 概览、变更文件和结构化评审结果

第一阶段明确不做：

- 接入真实大模型或模型 API
- 将 Review 评论回写到 GitHub
- 实现复杂的 diff 分块算法
- 支持 Gitee、GitLab 等多代码托管平台

## 3. 产品方向

本项目的第一阶段不追求“模型回答像聊天机器人”，而是追求“AI Review 结果更像真实可用的代码评审输出”。

第一阶段产品价值定义为：

> 输入一个 GitHub PR 链接，系统返回结构化、风险优先的评审结果，重点展示高风险问题、影响文件、原因说明和修改建议。

前端与接口应重点围绕以下信息设计：

- PR 总结
- 总体风险等级
- 高风险问题列表
- 影响文件
- 问题原因
- 修改建议
- 可复制 Review 评论

## 4. 架构决策

本项目评估过三种实现方式：

1. 同步直出型：一次请求内完成全部处理并直接返回结果
2. 异步任务型：先创建任务，再异步执行 GitHub 获取与 AI 分析
3. 前端拼装型：前端分别请求多个接口后自行组织状态

推荐方案是“异步任务型”，原因如下：

- 更适合管理任务状态
- 更方便后续从 Mock AI 平滑切换到真实模型
- 更容易处理超时、失败、重试等情况
- 更符合比赛对“开发过程与质量”的评分偏好

主流程如下：

1. 用户提交 GitHub PR 链接
2. 后端创建 `ReviewTask`
3. 后端异步执行任务
4. 后端从 GitHub 获取 PR 信息和文件 diff
5. 后端调用 `AiReviewService`
6. `MockAiReviewService` 返回稳定的结构化 Review JSON
7. 前端轮询任务状态并展示结果

## 5. 仓库结构

推荐使用单仓库（monorepo）方式，降低开发门槛，也方便评委查看完整开发过程。

推荐目录结构如下：

```text
qiniuyun/
  backend/
  frontend/
  docs/
  sql/
  scripts/
  README.md
  AGENTS.md
  .gitignore
```

选择单仓库的原因：

- 前端、后端、文档、开发记录都集中在一个仓库中
- 更适合经验较少的开发者管理项目
- 更方便持续提交小 PR
- 更便于 README 和开发记录直接关联前后端实现

## 6. 后端结构

后端技术栈：

- Java 17
- Spring Boot 3.x
- Maven
- MySQL
- Redis 可选，第一阶段不是必需项

推荐在 `backend/src/main/java/...` 下采用如下分层：

- `controller/`：处理创建 Review 任务、查询任务详情/状态接口
- `service/`：编排 Review 主流程
- `github/`：PR URL 解析、GitHub API 调用、数据映射
- `ai/`：`AiReviewService`、`MockAiReviewService`、后续 `RealAiReviewService`
- `domain/`：核心领域模型，如 `ReviewTask`、`PullRequestSnapshot`、`ReviewResult`
- `dto/`：接口输入输出模型
- `common/`：统一响应、异常、错误码
- `config/`：GitHub Token、AI provider、环境配置

这套结构足够清晰，同时不会在第一阶段引入过重的复杂度。

## 7. 前端结构

前端技术栈：

- Vue 3
- Vite
- Element Plus

推荐结构如下：

- `views/`：PR 提交页、Review 结果页
- `components/`：PR 概览卡片、风险总览卡片、高风险问题列表、影响文件列表、可复制 Review 评论面板
- `api/`：后端接口请求封装
- `types/`：结构化 Review 结果类型定义

第一阶段前端应突出“结果清晰可读”，让评委在几秒内看懂系统价值。

## 8. 核心数据模型

第一阶段先稳定三类核心数据，不急于上复杂数据库设计。

### 8.1 ReviewTask

表示一次评审任务。

建议字段：

- `id`
- `prUrl`
- `platform`，第一阶段固定为 `GITHUB`
- `status`：`PENDING`、`RUNNING`、`SUCCESS`、`FAILED`
- `errorMessage`
- `createdAt`
- `updatedAt`

### 8.2 PullRequestSnapshot

表示从 GitHub 拉取到的 PR 快照。

建议字段：

- `owner`
- `repo`
- `prNumber`
- `title`
- `author`
- `state`
- `baseBranch`
- `headBranch`
- `htmlUrl`
- `changedFiles`
- `files[]`

其中 `files[]` 每项包含：

- `filename`
- `status`
- `additions`
- `deletions`
- `changes`
- `patch`

### 8.3 ReviewResult

表示 AI 评审结果。即使第一阶段使用 Mock，也必须保持结构化。

建议字段：

- `summary`
- `overallRiskLevel`：`HIGH`、`MEDIUM`、`LOW`
- `highRiskIssues[]`
- `reviewComments[]`
- `affectedFiles[]`

其中 `highRiskIssues[]` 每项建议包含：

- `title`
- `riskLevel`
- `filename`
- `problem`
- `reason`
- `suggestion`

`reviewComments[]` 用于前端提供“可复制 Review 评论”能力。

## 9. 接口设计

第一阶段接口保持最小闭环即可。

### 9.1 创建 Review 任务

`POST /api/reviews`

请求参数：

- `prUrl`

返回内容：

- `taskId`
- `status`

### 9.2 查询 Review 任务详情

`GET /api/reviews/{taskId}`

返回内容应包括：

- 任务基本信息和状态
- PR 基本信息
- 变更文件列表
- 结构化 Review 结果（如已生成）
- 失败原因（如任务失败）

### 9.3 可选状态接口

`GET /api/reviews/{taskId}/status`

该接口在第一阶段可选。如果详情接口已能满足轮询需求，可以暂不单独拆分。

## 10. AI 抽象层设计

Mock 结果不能直接写死在控制器或主流程代码中，必须保留 AI 适配接口。

必须具备的抽象：

- `AiReviewService.review(PullRequestSnapshot snapshot): ReviewResult`

第一阶段实现：

- `MockAiReviewService`

后续扩展实现：

- `RealAiReviewService`

对 Mock 层的要求：

- 必须支持通过配置切换实现
- 必须返回稳定的结构化 JSON
- 数据结构应尽量接近真实模型输出
- 不能只返回一段随意的自由文本
- 不能硬编码 API Key、模型地址等敏感信息

这样后续切换真实模型时，不需要改动主流程和前端协议。

## 11. GitHub 集成规则

第一阶段 GitHub 数据必须真实获取，不能 Mock。

必须满足：

- 支持解析 GitHub Pull Request 链接
- 调用 GitHub API 获取 PR 基本信息
- 调用 GitHub API 获取 changed files 和 patch diff
- 返回或保存 `filename`、`status`、`additions`、`deletions`、`changes`、`patch`
- 如果配置了 GitHub Token，则优先使用
- 对公开仓库，允许无 Token 访问
- 不能硬编码 Token 或凭据

必须清晰处理以下失败场景：

- PR 链接格式错误
- PR 不存在
- 仓库不可访问
- GitHub API 鉴权失败
- GitHub API 限流
- 网络异常或上游接口失败

如果某个文件没有 `patch`，系统应继续处理其他内容，而不是整个任务失败。

## 12. 错误处理策略

第一阶段的目标是“失败清楚、页面可解释”，而不是过度设计复杂容错。

建议行为如下：

- PR 链接不合法：快速失败，并返回明确提示
- PR 不存在或不可访问：任务标记为 `FAILED`，前端展示具体原因
- GitHub API 失败：区分 `401`、`403`、`404`、限流、网络异常等常见情况
- Mock AI 执行失败：任务标记为 `FAILED`
- 单个文件缺少 `patch`：允许继续执行

前端至少应区分：

- 输入校验错误
- 任务执行中
- 任务成功
- 任务失败

## 13. 主分支可运行策略

为了满足比赛要求，主分支在每次合并后都必须保持可运行。

建议约束如下：

- 后端和前端都可以独立启动
- 未配置 GitHub Token 时，公开 PR 仍可访问
- 第一阶段默认 AI provider 为 `mock`
- 页面和 README 中都应明确说明：当前阶段采用“真实 GitHub 数据 + Mock AI 分析”

这样即使真实模型尚未接入，项目也始终可以演示。

## 14. 第一阶段测试边界

第一阶段测试以“证明工程质量”和“保证主链路稳定”为目标，不追求一次性覆盖所有情况。

推荐后端单元测试：

- GitHub PR URL 解析测试
- `MockAiReviewService` 输出结构校验
- `ReviewTask` 基础状态流转测试

推荐后端集成测试：

- `POST /api/reviews`
- `GET /api/reviews/{taskId}`

推荐前端验证点：

- PR 链接提交流程
- 成功态结果展示
- 失败态提示展示

这样既能体现工程规范，也不会在第一阶段过度投入测试成本。

## 15. README 规划

`README` 应明确包含：

- 项目背景
- 核心功能
- 架构概览
- 技术栈
- 启动方式
- 配置说明和环境变量
- 第三方依赖与框架说明
- 当前阶段说明：真实 GitHub 获取 + Mock AI 分析
- 开发记录 / PR 计划演进

`README` 是比赛作品的一部分，不应在最后补写，而应作为持续维护的文档。

## 16. AGENTS.md 规划

仓库内的 `AGENTS.md` 应进一步约束协作者或编码代理：

- 每个 PR 只做一个小功能
- 主分支始终保持可运行
- 不做无关重构
- 新增依赖必须更新 `README`
- 禁止硬编码敏感信息
- AI 逻辑必须通过接口抽象隔离
- 第一阶段 GitHub 数据真实，AI 输出为 Mock

同时应说明推荐的后端包结构与主流程，避免后续代码落错层级。

## 17. 首批 PR 顺序建议

第一批 PR 应优先体现“持续开发、结构清晰、每次都可运行”。

推荐顺序如下：

1. 仓库初始化与文档基础建设
2. 后端 Spring Boot 脚手架与健康检查接口
3. 前端 Vue/Vite 脚手架与基础页面壳
4. ReviewTask 领域模型与基础接口契约
5. GitHub PR URL 解析与 GitHub PR 基本信息获取
6. changed files 和 patch diff 获取
7. AI 抽象层与 `MockAiReviewService`
8. 结构化 Review 结果展示页
9. `README` 完善与开发记录补充

每个 PR 都应保持范围单一、可独立合并、合并后主分支仍可运行。

## 18. 非目标

第一阶段不应尝试以下内容：

- 生产级完整持久化设计
- 模型供应商能力对比和优化
- 自动回写 GitHub Review 评论
- 多平台代码托管支持
- 高级 diff 语义切块

这些都可以留到后续阶段，否则会稀释第一阶段交付质量。

## 19. 第一阶段完成标准

当满足以下条件时，可认为第一阶段达成：

1. 用户可以提交公开 GitHub PR 链接
2. 系统可以真实获取 PR 基本信息和变更文件
3. 系统可以创建并处理 Review 任务
4. 系统可以通过 AI 抽象层返回结构化评审结果
5. 前端可以展示 PR 总结、风险等级、高风险问题、影响文件、原因、建议和可复制 Review 评论
6. 后续可以在不改动主流程的前提下，将 Mock AI 替换为真实 AI 实现
