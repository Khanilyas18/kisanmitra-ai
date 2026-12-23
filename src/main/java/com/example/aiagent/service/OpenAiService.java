package com.example.aiagent.service;

import com.example.aiagent.config.OpenAiProperties;
import com.example.aiagent.model.AgentAnalysisRequest;
import com.example.aiagent.model.AgentAnalysisResponse;
import com.example.aiagent.model.KisanMarketContext;
import com.example.aiagent.model.MandiProfitEstimate;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * Small boundary around the OpenAI Chat Completions API. The API key remains
 * server-side; it is never exposed to the browser.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OpenAiService {

    private static final String DEMO_MODE_KEY = "demo-mode";

    private final RestClient.Builder restClientBuilder;
    private final ObjectMapper objectMapper;
    private final OpenAiProperties openAiProperties;

    public AgentAnalysisResponse analyze(AgentAnalysisRequest request) {
        if (isDemoMode()) {
            return demoResponse(request);
        }

        try {
            JsonNode apiResponse = restClientBuilder.build()
                    .post()
                    .uri(openAiProperties.apiUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(openAiProperties.apiKey()))
                    .body(chatCompletionRequest(
                            "You are an expert assistant for the selected business domain. "
                                    + "Analyze the user's input carefully. Return only a JSON object with these fields: "
                                    + "summary (string), insights (array of strings), and recommendations (array of strings).",
                            "Domain: " + request.domain() + "\nUser input: " + request.input()
                    ))
                    .retrieve()
                    .body(JsonNode.class);

            return toAgentResponse(request.domain(), apiResponse);
        } catch (RestClientException | IllegalArgumentException exception) {
            log.warn("OpenAI request failed: {}", exception.getMessage());
            return unavailableResponse(request, "The AI service could not be reached. Please try again shortly.");
        }
    }

    /**
     * Gives the KisanMitra endpoint a focused advisor while keeping all price
     * calculations deterministic and server-side.
     */
    public AgentAnalysisResponse analyzeKisanMarket(KisanMarketContext context) {
        if (isDemoMode()) {
            return demoKisanResponse(context);
        }

        String instructions = "You are KisanMitra AI, a careful Madhya Pradesh mandi advisor. "
                + "Use only the supplied market calculations; do not invent current prices, forecasts, or government announcements. "
                + "Return only a concise JSON object with: recommendation (exactly SELL or HOLD), summary (string), "
                + "insights (array of up to 3 strings), and recommendations (array of up to 3 practical strings). "
                + "State that the farmer should confirm the live auction rate and grade before dispatching.";
        try {
            JsonNode apiResponse = restClientBuilder.build()
                    .post()
                    .uri(openAiProperties.apiUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(headers -> headers.setBearerAuth(openAiProperties.apiKey()))
                    .body(chatCompletionRequest(instructions, context.marketSummary()))
                    .retrieve()
                    .body(JsonNode.class);

            return toAgentResponse("KisanMitra AI", apiResponse);
        } catch (RestClientException | IllegalArgumentException exception) {
            log.warn("OpenAI request failed: {}", exception.getMessage());
            return unavailableResponse("KisanMitra AI", "The AI service could not be reached. The mandi profit comparison is still available.");
        }
    }

    private Map<String, Object> chatCompletionRequest(String instructions, String prompt) {

        return Map.of(
                "model", openAiProperties.model(),
                "messages", List.of(
                        Map.of("role", "system", "content", instructions),
                        Map.of("role", "user", "content", prompt)
                ),
                "response_format", Map.of("type", "json_object"),
                "temperature", 0.3
        );
    }

    private AgentAnalysisResponse toAgentResponse(String domain, JsonNode apiResponse) {
        String content = apiResponse == null
                ? ""
                : apiResponse.at("/choices/0/message/content").asText("").trim();

        if (content.isEmpty()) {
            log.warn("OpenAI returned a response without completion content");
            return unavailableResponse(domain, "The AI service returned an incomplete response. Please try again.");
        }

        try {
            JsonNode analysis = objectMapper.readTree(content);
            if (analysis.isObject()) {
                return new AgentAnalysisResponse(domain, "success", "openai", analysis);
            }
        } catch (JsonProcessingException exception) {
            log.debug("OpenAI response was not JSON; returning it as a summary", exception);
        }

        ObjectNode analysis = objectMapper.createObjectNode();
        analysis.put("summary", content);
        analysis.putArray("insights");
        analysis.putArray("recommendations");
        return new AgentAnalysisResponse(domain, "success", "openai", analysis);
    }

    private AgentAnalysisResponse demoResponse(AgentAnalysisRequest request) {
        ObjectNode analysis = baseAnalysis(
                "Demo mode is active. " + request.domain()
                        + " received your request and is ready for a live OpenAI key when you are.");
        ArrayNode insights = (ArrayNode) analysis.get("insights");
        insights.add("Your input contains " + request.input().trim().length() + " characters to analyze.");
        insights.add(demoInsightFor(request.domain()));
        ArrayNode recommendations = (ArrayNode) analysis.get("recommendations");
        recommendations.add("Add OPENAI_API_KEY to enable live, model-generated analysis.");
        recommendations.add(demoRecommendationFor(request.domain()));

        return new AgentAnalysisResponse(request.domain(), "success", "demo", analysis);
    }

    private AgentAnalysisResponse demoKisanResponse(KisanMarketContext context) {
        MandiProfitEstimate bestMandi = context.bestMandi();
        MandiProfitEstimate runnerUp = context.rankedMandis().size() > 1 ? context.rankedMandis().get(1) : null;
        ObjectNode analysis = baseAnalysis(
                "SELL at " + bestMandi.mandi() + ": the sample estimate leaves Rs. "
                        + bestMandi.netProfit() + " after transport for " + context.quantityQuintals()
                        + " quintals of " + context.crop() + "."
        );
        analysis.put("recommendation", "SELL");
        analysis.put("bestMandi", bestMandi.mandi());

        ArrayNode insights = (ArrayNode) analysis.get("insights");
        insights.add(bestMandi.mandi() + " offers Rs. " + bestMandi.ratePerQuintal()
                + "/q in this sample; estimated transport is Rs. " + bestMandi.transportCost()
                + " for the full load.");
        if (runnerUp != null) {
            insights.add("This is Rs. " + bestMandi.netProfit().subtract(runnerUp.netProfit())
                    + " more net income than " + runnerUp.mandi() + ".");
        }
        insights.add("The route from " + context.location() + " is " + bestMandi.distanceKm()
                + " km with an estimated Rs. " + bestMandi.transportCostPerQuintal() + "/q transport cost.");

        ArrayNode recommendations = (ArrayNode) analysis.get("recommendations");
        recommendations.add("Confirm today's auction bid, crop grade, deductions, and unloading charges at "
                + bestMandi.mandi() + " before dispatch.");
        recommendations.add("Book transport for the " + bestMandi.distanceKm()
                + " km route and carry the required sale documents.");
        if (context.question() != null && !context.question().isBlank()) {
            recommendations.add("For your question, use the displayed net-profit leader after verifying the live mandi rate.");
        }

        return new AgentAnalysisResponse("KisanMitra AI", "success", "demo", analysis);
    }

    private AgentAnalysisResponse unavailableResponse(AgentAnalysisRequest request, String message) {
        return unavailableResponse(request.domain(), message);
    }

    private AgentAnalysisResponse unavailableResponse(String domain, String message) {
        ObjectNode analysis = baseAnalysis(message);
        ((ArrayNode) analysis.get("recommendations")).add("Verify the API key, model access, and network connection, then try again.");
        return new AgentAnalysisResponse(domain, "fallback", "unavailable", analysis);
    }

    private ObjectNode baseAnalysis(String summary) {
        ObjectNode analysis = objectMapper.createObjectNode();
        analysis.put("summary", summary);
        analysis.putArray("insights");
        analysis.putArray("recommendations");
        return analysis;
    }

    private boolean isDemoMode() {
        String apiKey = openAiProperties.apiKey();
        return apiKey == null || apiKey.isBlank() || DEMO_MODE_KEY.equalsIgnoreCase(apiKey.trim());
    }

    private String demoInsightFor(String domain) {
        return switch (domain) {
            case "KisanMitra AI" -> "Start with crop, location, weather, and soil details for more useful farming guidance.";
            case "CodeGuard AI" -> "Include the relevant code, error output, and runtime context for a focused review.";
            case "LedgerFlow AI" -> "Include the transaction period, category, and reconciliation context for a clearer review.";
            default -> "Choose a specific domain context to make the analysis more actionable.";
        };
    }

    private String demoRecommendationFor(String domain) {
        return switch (domain) {
            case "KisanMitra AI" -> "Record the crop stage and recent weather observations before acting.";
            case "CodeGuard AI" -> "Reproduce the issue in a small test case before shipping a fix.";
            case "LedgerFlow AI" -> "Reconcile source documents and flag exceptions for review.";
            default -> "Add concrete context and a desired outcome to the next request.";
        };
    }
}
