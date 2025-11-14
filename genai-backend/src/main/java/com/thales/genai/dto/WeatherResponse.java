
package com.thales.genai.dto;
/**
 * Data Transfer Object (DTO) for the weather API response.
 * Spring Boot will automatically serialize this object to JSON.
 */
public class WeatherResponse {

    private String state;
    private String temperature;
    private String unit;
    private String condition;

    // Default constructor (needed for JSON deserialization, though not strictly for this response)
    public WeatherResponse() {
    }

    // Constructor for easy object creation
    public WeatherResponse(String state, String temperature, String unit, String condition) {
        this.state = state;
        this.temperature = temperature;
        this.unit = unit;
        this.condition = condition;
    }

    // --- Getters and Setters ---
    // These are necessary for the Jackson library (used by Spring) to serialize the object.

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public String getTemperature() {
        return temperature;
    }

    public void setTemperature(String temperature) {
        this.temperature = temperature;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public String getCondition() {
        return condition;
    }

    public void setCondition(String condition) {
        this.condition = condition;
    }
}
