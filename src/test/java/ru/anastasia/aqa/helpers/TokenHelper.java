package ru.anastasia.aqa.helpers;

import java.util.UUID;

public final class TokenHelper {

    private TokenHelper() {
        throw new IllegalStateException("Utility class");
    }

    public static String generateToken() {
        return UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase();
    }
}