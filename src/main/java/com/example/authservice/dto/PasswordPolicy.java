package com.example.authservice.dto;

/**
 * Shared password validation constraints enforced on registration and password changes.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 128;
    public static final String COMPLEXITY_REGEX = "^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9\\s]).+$";
    public static final String LENGTH_MESSAGE = "Password must be between 8 and 128 characters";
    public static final String COMPLEXITY_MESSAGE =
            "Password must contain at least 1 uppercase letter, 1 number, and 1 special character";

    private PasswordPolicy() {
    }
}
