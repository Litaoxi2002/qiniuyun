export interface PullRequestFile {
  filename: string;
  status: string;
  additions: number;
  deletions: number;
  changes: number;
  patch: string | null;
}

export interface PullRequestSummary {
  owner: string;
  repo: string;
  number: number;
  title: string;
  author: string;
  state: string;
  baseBranch: string;
  headBranch: string;
  htmlUrl: string;
  changedFiles: number;
  files: PullRequestFile[];
}

export interface ReviewIssue {
  title: string;
  riskLevel: string;
  filename: string;
  problem: string;
  reason: string;
  suggestion: string;
}

export interface ReviewComment {
  filename: string;
  body: string;
}

export interface ReviewResult {
  summary: string;
  overallRiskLevel: string;
  highRiskIssues: ReviewIssue[];
  affectedFiles: string[];
  reviewComments: ReviewComment[];
}

export interface ReviewTaskResponse {
  taskId: string;
  prUrl: string;
  status: 'PENDING' | 'RUNNING' | 'SUCCESS' | 'FAILED';
  pullRequest: PullRequestSummary | null;
  reviewResult: ReviewResult | null;
  errorMessage: string | null;
}
