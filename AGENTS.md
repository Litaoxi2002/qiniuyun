# AGENTS.md

## 项目概述

本项目是一个面向 GitHub Pull Request 场景的 AI PR Review 助手。

用户输入 GitHub PR 链接后，系统目标是完成以下流程：

1. 解析 GitHub PR 链接
2. 获取 PR 基本信息
3. 获取 changed files 和 patch diff
4. 调用 AI Review 服务生成结构化评审结果
5. 在前端展示 PR 总结、风险问题和修改建议

## 第一阶段范围

第一阶段采用：

- 真实 GitHub 数据获取
- Mock AI 评审结果输出

第一阶段必须做到：

- 支持 GitHub PR URL 解析
- 支持获取 PR 基本信息、changed files、patch diff
- 支持创建 ReviewTask 并跟踪状态
- 通过 `AiReviewService` 抽象生成结构化 ReviewResult
- 默认使用 `MockAiReviewService`
- 前端展示结构化评审结果

第一阶段明确不做：

- 真实模型 API 接入
- GitHub Review 评论回写
- 复杂 diff 分块算法
- Gitee / GitLab 支持

## 开发规则

- 每次只实现一个小功能。
- 每个功能都应该对应一个独立 PR。
- 每个 PR 必须有清晰标题、描述、实现思路和测试方式。
- 每个 PR 合并后，主分支必须保持可运行或至少可验证状态。
- 不允许一次性实现完整系统。
- 不允许大范围无关重构。
- 不允许引入未说明用途的第三方依赖。
- 新增依赖时必须同步更新 `README.md`。
- 重要配置不能硬编码，例如 GitHub Token、AI API Key、数据库密码。
- 后端接口必须有基础错误处理。
- Mock 结果不能写死在控制器或主流程中，必须经过 AI 抽象层。

## PR 提交规范

- 必须基于 PR 持续提交代码，不允许最后一次性提交全部实现。
- 每个 PR 只做一件事，只实现或修改一个单一功能点。
- 鼓励尽可能小、粒度尽可能细的 PR。
- 如果功能较大，必须拆分为多个独立 PR 分步提交。
- PR 标题必须用一句话准确说明本 PR 新增或修改了什么。
- PR 描述必须完整包含以下内容：
  - 功能描述：该功能的作用与使用方式。
  - 实现思路：技术选型或核心实现逻辑。
  - 测试方式：如何验证该功能正常运行。
- PR 描述内容必须与实际代码变更保持一致。
- 如果 PR 引入了第三方库、框架、UI 组件或模型相关 SDK，必须同步在 `README.md` 中列明依赖，并说明其用途。
- 如果复用了自己过去的代码片段，必须在 PR 描述中注明来源和复用范围。
- 每个 PR 合并后，主分支代码必须保持可运行或至少可验证状态。

## 无效情形约束

- PR 描述空白。
- PR 描述与实际代码变更严重不符。
- 引用了第三方库或框架，但没有在 `README.md` 中列明依赖，也没有说明原创功能部分。
- 复用了自己过去的代码片段，但没有在 PR 描述中注明来源。
- 一个 PR 同时混入多个无关功能、无关重构或与本阶段目标无关的改动。

## 合并前要求

- 合并前必须完成至少一轮 code review，可以是自查，也可以是协作者 review。
- code review 重点检查：
  - PR 是否只做一件事
  - PR 标题和描述是否完整且与改动一致
  - 是否包含无关文件、构建产物、缓存目录或脏数据
  - 新增依赖是否已写入 `README.md`
  - 测试、构建或运行验证是否真实执行
- 只有在当前 PR 可运行或可验证、且主分支合并后仍可复现当前阶段效果时，才允许 merge。

## 推荐仓库结构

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

## 推荐后端结构

后端使用：

- Java 17
- Spring Boot 3.x
- Maven
- MySQL
- Redis 可选

推荐目录：

```text
backend/
  src/main/java/com/example/codereview/
    controller/
    service/
    domain/
    dto/
    config/
    ai/
    github/
    common/
```

职责约束：

- `controller/` 只负责接口输入输出，不写复杂业务。
- `service/` 负责编排 Review 主流程。
- `github/` 负责 GitHub PR URL 解析与 GitHub API 调用。
- `ai/` 负责 `AiReviewService` 抽象及具体实现。
- `domain/` 放核心领域模型，例如 `ReviewTask`、`PullRequestSnapshot`、`ReviewResult`。
- `common/` 放统一异常、响应结构和错误码。

## 推荐前端结构

前端使用：

- Vue 3
- Vite
- Element Plus

推荐目录：

```text
frontend/
  src/
    views/
    components/
    api/
    types/
```

职责约束：

- `views/` 负责页面级组合。
- `components/` 负责 PR 概览、风险展示、问题列表、评论面板等组件。
- `api/` 负责后端接口封装。
- `types/` 负责结构化 Review 数据类型定义。

## 关键实现约束

### GitHub 集成

- 必须真实获取 GitHub PR 数据。
- 允许公开仓库无 Token 访问。
- 如果配置了 GitHub Token，则优先使用 Token。
- 必须处理 URL 非法、PR 不存在、鉴权失败、限流、网络异常等情况。

### AI 抽象

- 必须保留 `AiReviewService` 抽象接口。
- 第一阶段提供 `MockAiReviewService`。
- 后续应支持通过配置切换到真实模型实现。
- Mock 数据必须保持结构化，不能只是一段自由文本。

### 结果展示

第一阶段前端至少展示：

- PR 总结
- 总体风险等级
- 高风险问题列表
- 影响文件
- 问题原因
- 修改建议
- 可复制 Review 评论

## 文档要求

- `README.md` 必须持续维护。
- `README.md` 必须说明项目背景、功能、技术栈、启动方式、第三方依赖和开发记录。
- `README.md` 必须说明当前阶段采用“真实 GitHub 数据 + Mock AI 分析”。
- 设计文档、PR 计划、开发记录建议统一放在 `docs/` 下。
