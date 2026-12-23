package com.example.aiagent.model;

import com.fasterxml.jackson.databind.JsonNode;

public record AgentAnalysisResponse(
        String domain,
        String status,
        String source,
        JsonNode analysis
) {
}
