package com.example.mediaportal.statistics;

import java.util.Locale;

public enum ContentType {
    ARTICLE,
    VIDEO,
    PODCAST;

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ContentType fromKey(String key) {
        return valueOf(key.toUpperCase(Locale.ROOT));
    }
}
