package com.example.aiagent.model;

import java.math.BigDecimal;

/**
 * A sample mandi quote for a crop, calculated from the farmer's selected
 * origin. All monetary values are Indian rupees per quintal.
 */
public record MandiRate(
        String crop,
        String mandi,
        BigDecimal ratePerQuintal,
        int distanceKm,
        BigDecimal transportCostPerQuintal
) {
}
