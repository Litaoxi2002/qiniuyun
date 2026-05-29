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
