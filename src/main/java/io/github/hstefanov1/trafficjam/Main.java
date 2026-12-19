package io.github.hstefanov1.trafficjam;

import java.net.http.HttpRequest;
import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.logging.Logger;

public final class Main {

    private static final Logger logger = Logger.getLogger(Main.class.getName());

    private static final String OPTION_SEPARATOR = "=";
    private static final String HEADER_SEPARATOR = ":";

    static {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tF %1$tT [%4$s] %5$s%6$s%n");
    }

    private Main() {
    }

    public static void main(String[] args) {
        Config config;
        Results results;
        try {
            config = parse(args);
            results = new Results(config.users(), config.requestsPerUser());
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.exit(2);
            return;
        }
        config.printConfig();

        long total = config.users() * config.requestsPerUser();
        logger.info("Started: %d users, %d requests in total".formatted(config.users(), total));
        long start = System.nanoTime();
        new Runner(config, results).run();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        logger.info("Finished");

        Results.Snapshot snapshot = results.snapshot();
        logger.info("┌── RESULTS ──────────");
        logger.info("│ Elapsed............: " + elapsedMs + "ms");
        logger.info("│ Completed..........: " + snapshot.completed());
        logger.info("│ Responses..........: " + snapshot.responses());
        logger.info("│ Failures...........: " + snapshot.failures());
        logger.info("│ Status-codes.......: " + snapshot.statusCounts());
        logger.info("│ Failure-types......: " + snapshot.failureCounts());
        logger.info("└─────────────────────");
    }

    private static Config parse(String[] args) {
        Map<Option, String> options = new EnumMap<>(Option.class);
        Map<String, String> headers = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);

        for (String arg : args) {
            Pair pair = split(arg, OPTION_SEPARATOR, Errors::invalidOption);
            Option option = Option.fromFlag(pair.key())
                .orElseThrow(() -> new IllegalArgumentException(Errors.unknownOption(pair.key())));

            if (option == Option.HEADER) {
                Pair header = split(pair.value(), HEADER_SEPARATOR, Errors::invalidHeader);
                validateHeader(header);
                if (headers.putIfAbsent(header.key(), header.value()) != null) {
                    throw new IllegalArgumentException(Errors.duplicateHeader(header.key()));
                }
            } else if (options.put(option, pair.value()) != null) {
                throw new IllegalArgumentException(Errors.duplicateOption(option));
            }
        }
        return Config.create(options, headers);
    }

    private static Pair split(String input, String separator, Function<String, String> error) {
        String[] parts = input.split(separator, 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException(error.apply(input));
        }
        String key = parts[0].trim();
        String value = parts[1].trim();
        if (key.isBlank() || value.isBlank()) {
            throw new IllegalArgumentException(error.apply(input));
        }
        return new Pair(key, value, input.trim());
    }

    private static void validateHeader(Pair header) {
        try {
            HttpRequest.newBuilder().header(header.key(), header.value());
        } catch (IllegalArgumentException e) {
            String message = Errors.invalidHeader(header.arg(), e.getMessage());
            throw new IllegalArgumentException(message, e);
        }
    }
}
