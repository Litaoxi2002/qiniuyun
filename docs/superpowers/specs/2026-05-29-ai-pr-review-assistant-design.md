# AI PR Review Assistant Design

## 1. Background

This project targets a competition problem: build an AI-powered code review assistant for GitHub Pull Requests.

The product goal is to accept a GitHub PR URL, fetch PR metadata and file diffs, analyze the changes through an AI review layer, and present a structured review result to the user.

Competition constraints shape the implementation strategy:

- Development must proceed through continuous small PRs rather than a single final dump.
- Each PR should focus on one small concern.
- The main branch must remain runnable after each merge.
- The repository README must document project background, functionality, stack, startup, dependencies, and development history.
- Third-party libraries, frameworks, UI components, and model APIs must be disclosed in README.

## 2. Phase 1 Scope

Phase 1 is intentionally limited to a real GitHub data pipeline plus a mocked AI analysis layer.

Included in Phase 1:

- Parse GitHub Pull Request URLs
- Create a review task
- Fetch PR metadata from GitHub
- Fetch changed files and patch diff from GitHub
- Generate a structured review result through `AiReviewService`
- Use `MockAiReviewService` as the Phase 1 implementation
- Display PR overview, changed files, and structured review output in the frontend

Explicitly excluded from Phase 1:

- Real LLM or model API integration
- GitHub review comment write-back
- Complex diff chunking algorithms
- Multi-platform support such as Gitee or GitLab

## 3. Product Direction

The project should optimize for structured AI review presentation rather than generic chat output.

Phase 1 product value is:

> Input a GitHub PR URL and return a structured risk-oriented review result that highlights high-risk issues, impacted files, explanation, and actionable suggestions.

The first innovation focus is not “more model power”, but “more usable review output”. The UI and API should therefore prioritize:

- PR summary
- Overall risk level
- High-risk issue list
- Affected files
- Root cause / reason
- Suggested fix
- Copyable review comments

## 4. Architecture Decision

Three implementation shapes were considered:

1. Synchronous end-to-end request
2. Asynchronous task-driven workflow
3. Frontend-orchestrated weak-state workflow

The recommended option is the asynchronous task-driven workflow because it better supports:

- Clear task lifecycle states
- Future replacement of mock AI with real model calls
- Better timeout, retry, and failure handling
- Stronger “engineering quality” impression for competition judging

Main flow:

1. User submits a GitHub PR URL
2. Backend creates a `ReviewTask`
3. Backend processes the task asynchronously
4. Backend fetches PR metadata and file diffs from GitHub
5. Backend calls `AiReviewService`
6. `MockAiReviewService` returns a stable structured review JSON
7. Frontend polls task status and renders the result

## 5. Repository Structure

The project should use a single repository (monorepo) to reduce coordination cost and make the development trail easier for judges to inspect.

Recommended top-level structure:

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

Rationale:

- One repository lowers the learning cost for a less experienced team
- Frontend, backend, docs, and PR history stay in one place
- Continuous small PRs are easier to review and explain
- README and development records can directly reference both apps

## 6. Backend Structure

Backend stack:

- Java 17
- Spring Boot 3.x
- Maven
- MySQL
- Redis optional, not required in Phase 1

Recommended package structure under `backend/src/main/java/...`:

- `controller/`: create review task, query task detail/status
- `service/`: orchestrate the review workflow
- `github/`: PR URL parsing, GitHub API client, DTO mapping
- `ai/`: `AiReviewService`, `MockAiReviewService`, later `RealAiReviewService`
- `domain/`: core models such as `ReviewTask`, `PullRequestSnapshot`, `ReviewResult`
- `dto/`: API request/response models
- `common/`: unified response format, exceptions, error codes
- `config/`: GitHub token, AI provider, and environment-backed settings

This structure keeps orchestration, external integrations, and core models separated enough for future extension without introducing heavy complexity in Phase 1.

## 7. Frontend Structure

Frontend stack:

- Vue 3
- Vite
- Element Plus

Recommended structure:

- `views/`: PR submission page, review result page
- `components/`: PR summary card, risk overview, high-risk issue list, changed file list, copyable review comments panel
- `api/`: backend request wrappers
- `types/`: structured review result typings

The UI should optimize for clear review output instead of generic dashboard density. Judges should be able to understand the result in a few seconds.

## 8. Core Domain Model

Phase 1 should stabilize three core data shapes before any deeper persistence design.

### 8.1 ReviewTask

Represents one review request.

Suggested fields:

- `id`
- `prUrl`
- `platform` with Phase 1 fixed to `GITHUB`
- `status`: `PENDING`, `RUNNING`, `SUCCESS`, `FAILED`
- `errorMessage`
- `createdAt`
- `updatedAt`

### 8.2 PullRequestSnapshot

Represents the PR data fetched from GitHub.

Suggested fields:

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

Each `files[]` item should include:

- `filename`
- `status`
- `additions`
- `deletions`
- `changes`
- `patch`

### 8.3 ReviewResult

Represents AI-generated output and must be returned in a structured form even when mocked.

Suggested fields:

- `summary`
- `overallRiskLevel`: `HIGH`, `MEDIUM`, `LOW`
- `highRiskIssues[]`
- `reviewComments[]`
- `affectedFiles[]`

Each `highRiskIssues[]` item should include:

- `title`
- `riskLevel`
- `filename`
- `problem`
- `reason`
- `suggestion`

`reviewComments[]` exists specifically to support copyable review output in the UI.

## 9. API Design

Phase 1 APIs should stay minimal.

### 9.1 Create Review Task

`POST /api/reviews`

Request:

- `prUrl`

Response:

- `taskId`
- `status`

### 9.2 Query Review Task Detail

`GET /api/reviews/{taskId}`

Response should include:

- task metadata and status
- PR basic information
- changed file list
- structured review result when available
- failure message when applicable

### 9.3 Optional Status Endpoint

`GET /api/reviews/{taskId}/status`

This endpoint is optional in Phase 1. It can be omitted if the detail endpoint already carries enough status information for polling.

## 10. AI Abstraction

Mock output must not be hardcoded inline inside controller or orchestration logic.

Required abstraction:

- `AiReviewService.review(PullRequestSnapshot snapshot): ReviewResult`

Phase 1 implementation:

- `MockAiReviewService`

Planned future implementation:

- `RealAiReviewService`

Requirements for the mock layer:

- Must be swappable through configuration
- Must return stable structured JSON close to expected real model output
- Must not return an arbitrary free-form paragraph
- Must not hardcode secrets or model endpoints

This allows the team to replace the AI provider later without changing orchestration or frontend contracts.

## 11. GitHub Integration Rules

Phase 1 GitHub integration is real, not mocked.

Requirements:

- Support GitHub Pull Request URL parsing
- Fetch PR metadata through GitHub API
- Fetch changed files and patch diff through GitHub API
- Return or persist `filename`, `status`, `additions`, `deletions`, `changes`, `patch`
- Prefer GitHub token when configured
- Allow public repository access without a token
- Do not hardcode token or credentials

Failure cases that must be handled clearly:

- invalid PR URL format
- PR not found
- repository not accessible
- GitHub API authentication failure
- GitHub API rate limiting
- network or upstream API failure

If a file lacks `patch`, the system should keep processing the task instead of failing the whole review.

## 12. Error Handling Strategy

Phase 1 should favor clear and user-visible failure states over sophisticated resilience mechanisms.

Recommended behaviors:

- Invalid PR URL: fail fast with a clear validation message
- PR missing / inaccessible: mark task `FAILED` and show a precise error
- GitHub API failure: map common failure categories such as `401`, `403`, `404`, rate limit, and network failure
- Mock AI failure: mark task `FAILED`
- Missing single-file patch: tolerate and continue

The frontend should distinguish:

- input validation error
- task running state
- task success state
- task failed state

## 13. Main-Branch Runnability Rules

To satisfy the competition process requirement, the main branch should remain runnable after every merged PR.

Rules:

- Backend and frontend should be startable independently
- The system should still work for public PRs without GitHub token configuration
- The default AI provider in Phase 1 should be `mock`
- The UI and README should clearly state that Phase 1 uses mock AI output with real GitHub data

This keeps the project demonstrable even before real model integration lands.

## 14. Testing Boundary for Phase 1

Phase 1 testing should be meaningful but limited.

Recommended backend unit tests:

- GitHub PR URL parsing
- `MockAiReviewService` output structure validation
- basic `ReviewTask` state transition tests

Recommended backend integration tests:

- `POST /api/reviews`
- `GET /api/reviews/{taskId}`

Recommended frontend verification:

- PR URL submission flow
- success-state rendering
- failure-state rendering

The goal is to prove the project is engineered, not to over-invest in exhaustive testing before the core workflow exists.

## 15. README Planning

The README should explicitly include:

- project background
- core features
- architecture overview
- tech stack
- startup instructions
- configuration and environment variables
- third-party dependencies and frameworks
- current phase note: real GitHub fetch + mock AI analysis
- development record / PR progression

The README is part of the judged artifact and should be treated as a first-class deliverable, not a late add-on.

## 16. AGENTS.md Planning

The repository `AGENTS.md` should reinforce execution constraints for contributors or coding agents:

- one small feature per PR
- main branch must stay runnable
- no unrelated refactor
- document new dependencies in README
- no hardcoded secrets
- keep AI abstraction isolated behind interface
- Phase 1 GitHub data is real, AI output is mock

It should also describe the expected backend package structure and major product flow so contributors make changes in the right layer.

## 17. Suggested Early PR Sequence

The first batch of PRs should optimize for visible progress, stable main branch, and easy review.

Suggested sequence:

1. Repository bootstrap and documentation foundation
2. Backend Spring Boot scaffold and basic health endpoint
3. Frontend Vue/Vite scaffold and basic page shell
4. Review task API contract and in-memory domain flow
5. GitHub PR URL parser and GitHub metadata client
6. Changed files + patch diff fetch flow
7. AI abstraction and `MockAiReviewService`
8. Structured review result page
9. README enhancement and development record completion

Each PR should stay focused on one concern and remain mergeable on its own.

## 18. Non-Goals

The following should not be attempted in Phase 1:

- full production-grade persistence design
- model vendor optimization
- automated review comment publishing
- multi-platform repository support
- advanced diff semantic chunking

These are valid future extensions but would reduce delivery quality if pulled into the first milestone.

## 19. Success Criteria for Phase 1

Phase 1 is considered successful when:

1. A public GitHub PR URL can be submitted
2. The system fetches real PR metadata and changed files
3. The system creates and processes a review task
4. The system returns structured review data through the AI abstraction layer
5. The frontend displays PR summary, risk level, high-risk issues, affected files, reasons, suggestions, and copyable review comments
6. Mock AI can later be replaced with a real implementation without changing the main flow
