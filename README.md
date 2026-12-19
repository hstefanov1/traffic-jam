# traffic-jam

> Jam your endpoint with traffic (responsibly).

Zero-dependency HTTP load generator written in pure Java 21, using virtual threads and the JDK `HttpClient`. It simulates a number of concurrent users, each sending a fixed number of requests with a random delay between them.

> **Use responsibly.** Only run traffic-jam against systems you own or have explicit permission to test.

## Features

- Pure Java 21, no third-party dependencies
- One virtual thread per simulated user
- Configurable method, URL, headers and body
- Random delay between each user's requests
- Single runnable jar

## Requirements

- JDK 21 or newer
- Maven 3.9+ (only needed to build)

## Build

```bash
mvn clean package
```

The runnable jar is produced at `target/traffic-jam.jar`.

## Usage

```bash
java -jar target/traffic-jam.jar [options]
```

Each option is a single argument in the form `--option=value`. Quote the value if it contains spaces or characters your shell treats specially.

| Option                | Description                                                                                    |
|-----------------------|------------------------------------------------------------------------------------------------|
| `--users`             | Number of simulated users running in parallel                                                  |
| `--requests-per-user` | Number of requests each user sends, one after another                                          |
| `--max-delay-ms`      | Upper bound of the random delay between a user's requests, in milliseconds. Must be at least 1 |
| `--method`            | HTTP method                                                                                    |
| `--url`               | Target endpoint, an absolute `http` or `https` URL                                             |
| `--header`            | Request header as `Name:value`. Repeatable                                                     |
| `--body`              | Request body as a string                                                                       |

Total requests sent = `users` x `requests-per-user`. It must not exceed 2,147,483,647. Every request keeps its latency in memory (roughly 12 bytes each), so very large runs are also limited by the JVM heap, which you can raise with `java -Xmx`.

`--users`, `--requests-per-user` and `--max-delay-ms` must be greater than zero. `--method` is case-insensitive and accepts `GET`, `POST`, `PUT`, `PATCH` and `DELETE`. `--body` is optional.

Headers are split on the first colon and trimmed. Header names are case-insensitive, so `Content-Type` and `content-type` count as duplicates. Restricted headers such as `Host`, `Content-Length`, `Connection` and `Upgrade` are rejected, because the JDK `HttpClient` does not allow them.

## Load model

Each simulated user is a virtual thread that:

1. Sends a request and waits for the response.
2. Sleeps for a random delay of up to `max-delay-ms` milliseconds.
3. Repeats until it has sent `requests-per-user` requests.

All users start together, so at most `users` requests are in flight at any moment.

## License

[MIT](LICENSE)
