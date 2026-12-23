package com.example.aiagent.model;

import java.math.BigDecimal;
import java.util.List;

public record KisanAnalysisResponse(
        String crop,
        BigDecimal quantityQuintals,
        String location,
        List<MandiProfitEstimate> mandis,
        MandiProfitEstimate bestMandi,
        AgentAnalysisResponse advisor
) {
}
