package io.github.hstefanov1.trafficjam;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public enum Option {
    USERS("--users"),
    REQUESTS_PER_USER("--requests-per-user"),
    MAX_DELAY_MS("--max-delay-ms"),
    METHOD("--method"),
    URL("--url"),
    HEADER("--header"),
    BODY("--body");

    private static final Map<String, Option> BY_FLAG = Arrays.stream(values())
        .collect(Collectors.toUnmodifiableMap(Option::flag, Function.identity()));

    private final String flag;

    Option(String flag) {
        this.flag = flag;
    }

    public String flag() {
        return flag;
    }

    public static Optional<Option> fromFlag(String flag) {
        return Optional.ofNullable(BY_FLAG.get(flag));
    }
}
