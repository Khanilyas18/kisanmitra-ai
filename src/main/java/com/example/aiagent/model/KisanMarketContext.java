package com.example.aiagent.model;

import java.math.BigDecimal;
import java.util.List;

/** Context passed to the AI advisor after deterministic market calculations. */
public record KisanMarketContext(
        String marketSummary,
        String crop,
        BigDecimal quantityQuintals,
        String location,
        String question,
        MandiProfitEstimate bestMandi,
        List<MandiProfitEstimate> rankedMandis
) {
}
