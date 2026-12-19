package io.github.hstefanov1.trafficjam;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public final class Runner {

    private static final Logger logger = Logger.getLogger(Runner.class.getName());

    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final Duration PROGRESS_INTERVAL = Duration.ofSeconds(5);

    private final int users;
    private final int requestsPerUser;
    private final long total;
    private final long maxDelayMs;
    private final HttpRequest request;
    private final Results results;

    public Runner(Config config, Results results) {
        this.users = Math.toIntExact(config.users());
        this.requestsPerUser = Math.toIntExact(config.requestsPerUser());
        this.total = (long) users * requestsPerUser;
        this.maxDelayMs = config.maxDelayMs();
        this.request = buildRequest(config);
        this.results = results;
    }

    /**
     * Blocks until every user has sent all of its requests.
     */
    public void run() {
        // the executor waits for all users, then the client closes
        try (HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(TIMEOUT)
            .build();
             ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int user = 0; user < users; user++) {
                int id = user;
                executor.execute(() -> runUser(client, id));
            }
            executor.shutdown();
            awaitWithProgress(executor);
        }
    }

    private void awaitWithProgress(ExecutorService executor) {
        try {
            while (!executor.awaitTermination(PROGRESS_INTERVAL.toMillis(), TimeUnit.MILLISECONDS)) {
                logProgress();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }

    private void logProgress() {
        long done = results.completed();
        logger.info("Progress: %d / %d completed (%d%%)".formatted(done, total, done * 100 / total));
    }

    private void runUser(HttpClient client, int user) {
        for (int i = 0; i < requestsPerUser; i++) {
            if (i > 0 && !pause()) {
                return;
            }
            if (!send(client, user, i)) {
                return;
            }
        }
    }

    /**
     * Returns false if the thread was interrupted and the user should stop.
     */
    private boolean send(HttpClient client, int user, int index) {
        long start = System.nanoTime();
        try {
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());
            results.recordResponse(user, index, System.nanoTime() - start, response.statusCode());
        } catch (IOException | RuntimeException e) {
            results.recordFailure(user, index, System.nanoTime() - start, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
        return true;
    }

    /**
     * Sleeps 1...maxDelayMs milliseconds. Returns false if interrupted.
     */
    private boolean pause() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(maxDelayMs) + 1);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private static HttpRequest buildRequest(Config config) {
        HttpRequest.BodyPublisher body = config.body() == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(config.body());
        HttpRequest.Builder builder = HttpRequest.newBuilder(config.url())
            .timeout(TIMEOUT)
            .method(config.method().name(), body);
        config.headers().forEach(builder::header);
        return builder.build();
    }
}
