package com.example.aiagent.controller;

import com.example.aiagent.model.AgentAnalysisResponse;
import com.example.aiagent.model.KisanAnalysisRequest;
import com.example.aiagent.model.KisanAnalysisResponse;
import com.example.aiagent.model.KisanMarketContext;
import com.example.aiagent.model.MandiProfitEstimate;
import com.example.aiagent.model.MandiRate;
import com.example.aiagent.service.MandiService;
import com.example.aiagent.service.OpenAiService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/api/kisan")
@RequiredArgsConstructor
public class KisanController {

    private final MandiService mandiService;
    private final OpenAiService openAiService;

    @PostMapping("/analyze")
    public ResponseEntity<KisanAnalysisResponse> analyze(@Valid @RequestBody KisanAnalysisRequest request) {
        List<MandiRate> marketRates;
        List<MandiProfitEstimate> rankedMandis;
        try {
            marketRates = mandiService.getRates(request.crop(), request.location());
            rankedMandis = marketRates.stream()
                    .map(rate -> estimateProfit(rate, request.quantityQuintals()))
                    .sorted(Comparator.comparing(MandiProfitEstimate::netProfit).reversed())
                    .toList();
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }

        MandiProfitEstimate bestMandi = rankedMandis.get(0);
        String summary = marketSummary(request, rankedMandis);
        AgentAnalysisResponse advisor = openAiService.analyzeKisanMarket(new KisanMarketContext(
                summary,
                marketRates.get(0).crop(),
                request.quantityQuintals(),
                request.location().trim(),
                request.question(),
                bestMandi,
                rankedMandis
        ));

        return ResponseEntity.ok(new KisanAnalysisResponse(
                marketRates.get(0).crop(),
                request.quantityQuintals(),
                request.location().trim(),
                rankedMandis,
                bestMandi,
                advisor
        ));
    }

    private MandiProfitEstimate estimateProfit(MandiRate rate, BigDecimal quantityQuintals) {
        BigDecimal grossRevenue = money(rate.ratePerQuintal().multiply(quantityQuintals));
        BigDecimal transportCost = money(rate.transportCostPerQuintal().multiply(quantityQuintals));
        return new MandiProfitEstimate(
                rate.mandi(),
                rate.ratePerQuintal(),
                rate.distanceKm(),
                rate.transportCostPerQuintal(),
                grossRevenue,
                transportCost,
                money(grossRevenue.subtract(transportCost))
        );
    }

    private String marketSummary(KisanAnalysisRequest request, List<MandiProfitEstimate> rankedMandis) {
        String entries = rankedMandis.stream()
                .map((mandi) -> mandi.mandi() + ": rate Rs. " + mandi.ratePerQuintal()
                        + "/q, " + mandi.distanceKm() + " km, transport Rs. "
                        + mandi.transportCost() + ", net Rs. " + mandi.netProfit())
                .reduce((first, second) -> first + "; " + second)
                .orElse("No mandi quotes available");
        String question = request.question() == null || request.question().isBlank()
                ? "No additional farmer question."
                : request.question().trim();
        return "Crop: " + request.crop().trim() + "; quantity: " + request.quantityQuintals()
                + " quintals; origin: " + request.location().trim() + ". Ranked mandi estimates: " + entries
                + ". Farmer question: " + question;
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP);
    }
}
