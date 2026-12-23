package com.example.aiagent.model;

import java.math.BigDecimal;

/** A complete, per-mandi earning estimate for one farmer request. */
public record MandiProfitEstimate(
        String mandi,
        BigDecimal ratePerQuintal,
        int distanceKm,
        BigDecimal transportCostPerQuintal,
        BigDecimal grossRevenue,
        BigDecimal transportCost,
        BigDecimal netProfit
) {
}
