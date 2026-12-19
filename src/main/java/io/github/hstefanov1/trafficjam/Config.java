package io.github.hstefanov1.trafficjam;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Map;
import java.util.logging.Logger;

public record Config(
    long users,
    long requestsPerUser,
    long maxDelayMs,
    Method method,
    URI url,
    Map<String, String> headers,
    String body
) {

    private static final Logger logger = Logger.getLogger(Config.class.getName());

    public Config {
        headers = Map.copyOf(headers);
    }

    public void printConfig() {
        String headersDetails = headers.isEmpty() ? "No" : "Yes (size: %d)".formatted(headers.size());
        String bodyDetails = body == null ? "No" : "Yes (length: %d)".formatted(body.length());
        logger.info("┌── CONFIGURATIONS ───");
        logger.info("│ Users..............: " + users);
        logger.info("│ Requests-per-user..: " + requestsPerUser);
        logger.info("│ Max-delay..........: " + maxDelayMs + "ms");
        logger.info("│ Method.............: " + method);
        logger.info("│ URL................: " + url);
        logger.info("│ Headers............: " + headersDetails);
        logger.info("│ Body...............: " + bodyDetails);
        logger.info("└─────────────────────");
    }

    public static Config create(Map<Option, String> options, Map<String, String> headers) {
        long users = requirePositiveLong(options, Option.USERS);
        long requestsPerUser = requirePositiveLong(options, Option.REQUESTS_PER_USER);
        long maxDelayMs = requirePositiveLong(options, Option.MAX_DELAY_MS);
        Method method = Method.of(requireStr(options, Option.METHOD));
        URI url = getUrl(options);
        String body = options.get(Option.BODY);
        return new Config(users, requestsPerUser, maxDelayMs, method, url, headers, body);
    }

    private static long requirePositiveLong(Map<Option, String> options, Option option) {
        String value = requireStr(options, option);
        long parsed;
        try {
            parsed = Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(Errors.notNumber(option, value), e);
        }
        if (parsed < 1) {
            throw new IllegalArgumentException(Errors.notPositive(option, value));
        }
        return parsed;
    }

    private static URI getUrl(Map<Option, String> options) {
        Option option = Option.URL;
        String value = requireStr(options, option).trim();
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException(Errors.invalidUrl(option, value), e);
        }
        boolean httpScheme = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
        if (!httpScheme || uri.getHost() == null) {
            throw new IllegalArgumentException(Errors.invalidUrl(option, value));
        }
        return uri;
    }

    private static String requireStr(Map<Option, String> options, Option option) {
        String value = options.get(option);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(Errors.missingOption(option));
        }
        return value;
    }
}
