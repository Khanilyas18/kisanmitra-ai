package com.example.aiagent.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentAnalysisRequest(
        @NotBlank(message = "domain is required") String domain,
        @NotBlank(message = "input is required")
        @Size(max = 10_000, message = "input must not exceed 10000 characters") String input
) {
}
