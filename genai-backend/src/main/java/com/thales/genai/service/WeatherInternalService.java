package com.thales.genai.service;

import com.thales.genai.dto.WeatherResponse;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class WeatherInternalService {

    private static final Map<String, String> conditions = new HashMap<>();
    static {
        conditions.put("CA", "Sunny");
        conditions.put("NY", "Cloudy");
        conditions.put("TX", "Hot");
        conditions.put("WA", "Rainy");
        conditions.put("FL", "Humid");
        conditions.put("MA", "Cloudy");
        conditions.put("MI", "Cloudy");
        conditions.put("CO", "Sunny");
    }

    private final Random random = new Random();

    public WeatherResponse getWeatherData(String state) {
        String stateUpper = state.toUpperCase();
        String condition = conditions.getOrDefault(stateUpper, "Clear");
        double temperature = 60.0 + (random.nextDouble() * 20.0);

        return new WeatherResponse(
            stateUpper,
            String.format("%.1f", temperature),
            "F",
            condition
        );
    }
}
