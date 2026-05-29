package com.example.codereview.ai;

import java.util.List;

public record ReviewResult(
        String summary,
        RiskLevel overallRiskLevel,
        List<ReviewIssue> highRiskIssues,
        List<String> affectedFiles,
        List<ReviewComment> reviewComments
) {
}
