package com.example.codereview.ai;

public record ReviewIssue(
        String title,
        RiskLevel riskLevel,
        String filename,
        String problem,
        String reason,
        String suggestion
) {
}
