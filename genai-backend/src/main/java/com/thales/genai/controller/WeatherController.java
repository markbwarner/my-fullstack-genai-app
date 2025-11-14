package com.thales.genai.controller;

import com.thales.genai.dto.WeatherResponse;
import com.thales.genai.service.WeatherInternalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherInternalService weatherInternalService;

    public WeatherController(WeatherInternalService weatherInternalService) {
        this.weatherInternalService = weatherInternalService;
    }

    @GetMapping("/{state}")
    public ResponseEntity<WeatherResponse> getWeather(@PathVariable String state) {
        WeatherResponse response = weatherInternalService.getWeatherData(state);
        return ResponseEntity.ok(response);
    }
}

