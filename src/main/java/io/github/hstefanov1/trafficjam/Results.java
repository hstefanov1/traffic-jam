package io.github.hstefanov1.trafficjam;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.concurrent.atomic.LongAdder;

public final class Results {

    private static final int NO_RESPONSE = 0; // HTTP status codes are never 0

    private final int requestsPerUser;
    private final AtomicLongArray latenciesNanos; // 0 = not recorded yet
    private final AtomicIntegerArray statuses;
    private final Map<String, LongAdder> failures = new ConcurrentHashMap<>();
    private final LongAdder completed = new LongAdder();

    public Results(long users, long requestsPerUser) {
        long total;
        try {
            total = Math.multiplyExact(users, requestsPerUser);
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(Errors.tooManyRequests(users, requestsPerUser), e);
        }
        if (total > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(Errors.tooManyRequests(users, requestsPerUser));
        }
        this.requestsPerUser = (int) requestsPerUser;
        this.latenciesNanos = new AtomicLongArray((int) total);
        this.statuses = new AtomicIntegerArray((int) total);
    }

    public void recordResponse(int user, int request, long latencyNanos, int status) {
        store(slot(user, request), status, latencyNanos);
    }

    public void recordFailure(int user, int request, long latencyNanos, Throwable error) {
        failures.computeIfAbsent(error.getClass().getSimpleName(), name -> new LongAdder()).increment();
        store(slot(user, request), NO_RESPONSE, latencyNanos);
    }

    /**
     * Number of requests finished so far, with or without a response. Cheap to call.
     */
    public long completed() {
        return completed.sum();
    }

    private void store(int slot, int status, long latencyNanos) {
        statuses.set(slot, status);
        latenciesNanos.set(slot, Math.max(1, latencyNanos)); // written last, publishes the slot
        completed.increment();
    }

    private int slot(int user, int request) {
        return user * requestsPerUser + request;
    }

    /**
     * Copies what has been recorded so far. Safe to call while users are still running.
     */
    public Snapshot snapshot() {
        int size = latenciesNanos.length();
        long[] latencies = new long[size];
        Map<Integer, Long> statusCounts = new TreeMap<>();
        int count = 0;
        for (int i = 0; i < size; i++) {
            long latency = latenciesNanos.get(i);
            if (latency == 0) {
                continue;
            }
            latencies[count++] = latency;
            int status = statuses.get(i);
            if (status != NO_RESPONSE) {
                statusCounts.merge(status, 1L, Long::sum);
            }
        }
        Arrays.sort(latencies, 0, count);

        Map<String, Long> failureCounts = new TreeMap<>();
        failures.forEach((name, adder) -> failureCounts.put(name, adder.sum()));

        return new Snapshot(
            Arrays.copyOf(latencies, count),
            Collections.unmodifiableMap(statusCounts),
            Collections.unmodifiableMap(failureCounts)
        );
    }

    public static final class Snapshot {

        private final long[] sortedLatenciesNanos;
        private final Map<Integer, Long> statusCounts;
        private final Map<String, Long> failureCounts;

        private Snapshot(long[] sortedLatenciesNanos, Map<Integer, Long> statusCounts, Map<String, Long> failureCounts) {
            this.sortedLatenciesNanos = sortedLatenciesNanos;
            this.statusCounts = statusCounts;
            this.failureCounts = failureCounts;
        }

        /**
         * Requests that finished, with or without a response.
         */
        public long completed() {
            return sortedLatenciesNanos.length;
        }

        /**
         * Requests that got an HTTP response, whatever its status.
         */
        public long responses() {
            return sum(statusCounts.values());
        }

        /**
         * Responses with a 2xx status.
         */
        public long successes() {
            long total = 0;
            for (Map.Entry<Integer, Long> entry : statusCounts.entrySet()) {
                if (entry.getKey() >= 200 && entry.getKey() < 300) {
                    total += entry.getValue();
                }
            }
            return total;
        }

        /**
         * Responses with any other status.
         */
        public long errors() {
            return responses() - successes();
        }

        /**
         * Requests that got no response at all (timeout, connection refused, ...).
         */
        public long failures() {
            return sum(failureCounts.values());
        }

        public Map<Integer, Long> statusCounts() {
            return statusCounts;
        }

        public Map<String, Long> failureCounts() {
            return failureCounts;
        }

        public long maxNanos() {
            int n = sortedLatenciesNanos.length;
            return n == 0 ? 0 : sortedLatenciesNanos[n - 1];
        }

        /**
         * Nearest-rank percentile, with percentile between 0 and 100. Returns 0 when nothing was recorded.
         */
        public long percentileNanos(double percentile) {
            int n = sortedLatenciesNanos.length;
            if (n == 0) {
                return 0;
            }
            int rank = (int) Math.ceil(percentile / 100.0 * n);
            return sortedLatenciesNanos[Math.clamp(rank, 1, n) - 1];
        }

        private static long sum(Iterable<Long> values) {
            long total = 0;
            for (long value : values) {
                total += value;
            }
            return total;
        }
    }
}
