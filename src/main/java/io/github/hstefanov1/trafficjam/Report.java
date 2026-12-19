package io.github.hstefanov1.trafficjam;

import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

public final class Report {

    private static final Logger logger = Logger.getLogger(Report.class.getName());

    private static final int BOX_WIDTH = 22;
    private static final int LABEL_WIDTH = 19;

    private Report() {
    }

    public static void print(Results.Snapshot snapshot, long elapsedMs) {
        double throughput = snapshot.completed() * 1000.0 / Math.max(1, elapsedMs);

        header("┌", "RESULTS");
        line("Elapsed", elapsedMs + "ms");
        line("Throughput", String.format(Locale.ROOT, "%.1f req/s", throughput));
        line("Completed", snapshot.completed());
        line("Successes (2xx)", snapshot.successes());
        line("Errors (non-2xx)", snapshot.errors());
        line("Failures", snapshot.failures());

        header("├", "LATENCY");
        line("p50", millis(snapshot.percentileNanos(50)));
        line("p95", millis(snapshot.percentileNanos(95)));
        line("p99", millis(snapshot.percentileNanos(99)));
        line("max", millis(snapshot.maxNanos()));

        section("STATUS CODES", snapshot.statusCounts());
        section("FAILURES", snapshot.failureCounts());

        logger.info("└" + "─".repeat(BOX_WIDTH - 1));
    }

    private static void section(String title, Map<?, Long> counts) {
        if (counts.isEmpty()) {
            return;
        }
        header("├", title);
        counts.forEach((key, count) -> line(String.valueOf(key), count));
    }

    private static void header(String corner, String title) {
        int dashes = Math.max(3, BOX_WIDTH - (title.length() + 5));
        logger.info(corner + "── " + title + " " + "─".repeat(dashes));
    }

    private static void line(String label, Object value) {
        String dots = ".".repeat(Math.max(2, LABEL_WIDTH - label.length()));
        logger.info("│ " + label + dots + ": " + value);
    }

    private static String millis(long nanos) {
        return String.format(Locale.ROOT, "%.1fms", nanos / 1_000_000.0);
    }
}
