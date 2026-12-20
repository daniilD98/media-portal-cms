package com.example.mediaportal.statistics;

public record PopularContentResponse(ContentType type, Long id, String title, long views) {
}
