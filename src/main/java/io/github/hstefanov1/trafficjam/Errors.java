package io.github.hstefanov1.trafficjam;

import java.util.Arrays;

public final class Errors {

    private Errors() {
    }

    // Option

    public static String invalidOption(String arg) {
        return "Invalid argument, expected --option=value, got: " + arg;
    }

    public static String unknownOption(String option) {
        return "Unknown option: " + option;
    }

    public static String duplicateOption(Option option) {
        return "Duplicate option: " + option.flag();
    }

    public static String missingOption(Option option) {
        return "Option must be set: " + option.flag();
    }

    public static String notNumber(Option option, String value) {
        return "Option %s must be a valid number, got: %s".formatted(option.flag(), value);
    }

    public static String notPositive(Option option, String value) {
        return "Option %s must be greater than 0, got: %s".formatted(option.flag(), value);
    }

    // Header

    public static String invalidHeader(String value) {
        return "Invalid header: " + value;
    }

    public static String invalidHeader(String value, String reason) {
        return "Invalid header: %s (%s)".formatted(value, reason);
    }

    public static String duplicateHeader(String name) {
        return "Duplicate header: " + name;
    }

    // Method

    public static String invalidMethod(String method) {
        return "Invalid method: %s (possible values: %s)".formatted(method, Arrays.toString(Method.values()));
    }

    // URL

    public static String invalidUrl(Option option, String value) {
        return "Option %s must be an absolute http or https URL, got: %s".formatted(option.flag(), value);
    }

    // Results

    public static String tooManyRequests(long users, long requestsPerUser) {
        return "%s x %s must not exceed %d requests in total, got: %d x %d"
            .formatted(Option.USERS.flag(), Option.REQUESTS_PER_USER.flag(), Integer.MAX_VALUE, users, requestsPerUser);
    }
}
