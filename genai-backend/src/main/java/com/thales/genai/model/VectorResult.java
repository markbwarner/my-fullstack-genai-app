package com.thales.genai.model;

/**
 * Simple immutable holder for a vector search result.
 */
public record VectorResult(String title, String summary, String source, float score) {
    @Override
    public String toString() {
        return String.format("Title: %s\nSummary: %s\nSource: %s\nScore: %.3f",
                title == null ? "" : title,
                summary == null ? "" : summary,
                source == null ? "" : source,
                score);
    }
}
