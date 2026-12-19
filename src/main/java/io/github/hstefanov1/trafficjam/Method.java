package io.github.hstefanov1.trafficjam;

public enum Method {

    GET,
    POST,
    PUT,
    PATCH,
    DELETE;

    public static Method of(String method) {
        if (method != null) {
            String normalized = method.trim();
            for (Method candidate : values()) {
                if (candidate.name().equalsIgnoreCase(normalized)) {
                    return candidate;
                }
            }
        }
        throw new IllegalArgumentException(Errors.invalidMethod(method));
    }
}
