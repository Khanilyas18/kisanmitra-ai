package com.example.aiagent.service;

import com.example.aiagent.model.MandiRate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Sample Madhya Pradesh market data used by the demo. Rates are illustrative
 * and deliberately kept in code so the application works with no external
 * price feed. Distances and transport estimates are route-level estimates.
 */
@Service
public class MandiService {

    public static final List<String> CROPS = List.of("Soybean JS 9560", "Wheat", "Chana", "Garlic");
    public static final List<String> MANDIS = List.of("Indore", "Sehore", "Kalapipal", "Dewas");

    private static final Map<String, Map<String, BigDecimal>> SAMPLE_RATES = Map.of(
            "Soybean JS 9560", rates(4740, 4650, 4690, 4710),
            "Wheat", rates(2660, 2625, 2640, 2650),
            "Chana", rates(5850, 5780, 5820, 5800),
            "Garlic", rates(10200, 9850, 9950, 10050)
    );

    private static final Map<String, RouteEstimate> ROUTES = Map.ofEntries(
            route("Indore", "Sehore", 162, 110),
            route("Indore", "Kalapipal", 158, 108),
            route("Indore", "Dewas", 40, 32),
            route("Sehore", "Kalapipal", 82, 60),
            route("Sehore", "Dewas", 128, 90),
            route("Kalapipal", "Dewas", 145, 100)
    );

    public List<MandiRate> getRates(String crop, String origin) {
        String normalizedCrop = supportedCrop(crop);
        String normalizedOrigin = supportedMandi(origin);
        Map<String, BigDecimal> cropRates = SAMPLE_RATES.get(normalizedCrop);

        return MANDIS.stream()
                .map(mandi -> {
                    RouteEstimate route = routeBetween(normalizedOrigin, mandi);
                    return new MandiRate(
                            normalizedCrop,
                            mandi,
                            cropRates.get(mandi),
                            route.distanceKm(),
                            route.transportCostPerQuintal()
                    );
                })
                .sorted(Comparator.comparing(MandiRate::mandi))
                .toList();
    }

    private String supportedCrop(String crop) {
        return findIgnoringCase(CROPS, crop)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported crop. Choose Soybean JS 9560, Wheat, Chana, or Garlic."));
    }

    private String supportedMandi(String mandi) {
        return findIgnoringCase(MANDIS, mandi)
                .orElseThrow(() -> new IllegalArgumentException("Unsupported location. Choose Indore, Sehore, Kalapipal, or Dewas."));
    }

    private Optional<String> findIgnoringCase(List<String> choices, String value) {
        if (value == null) {
            return Optional.empty();
        }
        return choices.stream().filter(choice -> choice.equalsIgnoreCase(value.trim())).findFirst();
    }

    private RouteEstimate routeBetween(String origin, String destination) {
        if (origin.equals(destination)) {
            return new RouteEstimate(0, BigDecimal.ZERO);
        }
        RouteEstimate estimate = ROUTES.get(routeKey(origin, destination));
        if (estimate == null) {
            throw new IllegalStateException("No transport estimate configured for " + origin + " to " + destination);
        }
        return estimate;
    }

    private static Map.Entry<String, RouteEstimate> route(String first, String second, int distanceKm, int transportCostPerQuintal) {
        return Map.entry(routeKey(first, second), new RouteEstimate(distanceKm, BigDecimal.valueOf(transportCostPerQuintal)));
    }

    private static String routeKey(String first, String second) {
        return List.of(first, second).stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .sorted()
                .collect(Collectors.joining("|"));
    }

    private static Map<String, BigDecimal> rates(int indore, int sehore, int kalapipal, int dewas) {
        Map<String, BigDecimal> rates = new LinkedHashMap<>();
        rates.put("Indore", BigDecimal.valueOf(indore));
        rates.put("Sehore", BigDecimal.valueOf(sehore));
        rates.put("Kalapipal", BigDecimal.valueOf(kalapipal));
        rates.put("Dewas", BigDecimal.valueOf(dewas));
        return Map.copyOf(rates);
    }

    private record RouteEstimate(int distanceKm, BigDecimal transportCostPerQuintal) {
    }
}
