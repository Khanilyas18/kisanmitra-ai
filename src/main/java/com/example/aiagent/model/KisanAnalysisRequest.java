package com.example.aiagent.model;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record KisanAnalysisRequest(
        @NotBlank(message = "crop is required") String crop,
        @NotNull(message = "quantityQuintals is required")
        @DecimalMin(value = "0.01", message = "quantityQuintals must be greater than zero")
        BigDecimal quantityQuintals,
        @NotBlank(message = "location is required") String location,
        @Size(max = 1_000, message = "question must not exceed 1000 characters") String question
) {
}
