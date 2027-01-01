package com.example.movie_booking;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

public class BookingLoadTest {

    private static final HttpClient client =
            HttpClient.newHttpClient();

    private static final ObjectMapper mapper =
            new ObjectMapper();

    private static final Map<Integer, Integer> bookings =
            Map.of(
                    1, 50,
                    2, 100,
                    3, 150,
                    4, 75,
                    5, 125
            );

    public static void main(String[] args) throws Exception {

        int totalRequests = bookings.values()
                .stream()
                .mapToInt(Integer::intValue)
                .sum();

        ExecutorService executor =
                Executors.newVirtualThreadPerTaskExecutor();

        CountDownLatch ready = new CountDownLatch(totalRequests);
        CountDownLatch start = new CountDownLatch(1);

        AtomicInteger success = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        AtomicInteger duplicateBookings = new AtomicInteger();

        Map<Integer, AtomicInteger> seatSuccess =
                new ConcurrentHashMap<>();

        Map<Long, String> assignedSeats =
                new ConcurrentHashMap<>();

        Map<Integer, AtomicInteger> httpStatusCounts =
                new ConcurrentHashMap<>();

        Map<String, AtomicInteger> exceptionCounts =
                new ConcurrentHashMap<>();

        bookings.forEach((seatId, users) -> {

            seatSuccess.put(seatId, new AtomicInteger());

            for (int i = 1; i <= users; i++) {

                String username = "User_" + seatId + "_" + i;

                executor.submit(() -> {

                    ready.countDown();

                    try {
                        start.await();

                        String url = "http://localhost:8080"
                                + "/api/seats/" + seatId
                                + "/book?username=" + username;

                        HttpRequest request = HttpRequest.newBuilder()
                                .uri(URI.create(url))
                                .timeout(Duration.ofSeconds(30))
                                .POST(HttpRequest.BodyPublishers.noBody())
                                .build();

                        HttpResponse<String> response = client.send(
                                request,
                                HttpResponse.BodyHandlers.ofString()
                        );

                        int status = response.statusCode();

                        httpStatusCounts
                                .computeIfAbsent(
                                        status, k -> new AtomicInteger())
                                .incrementAndGet();

                        switch (status) {

                            case 200 -> {

                                long assignedSeatId = mapper
                                        .readTree(response.body())
                                        .get("id")
                                        .asLong();

                                success.incrementAndGet();

                                seatSuccess.get(seatId)
                                        .incrementAndGet();

                                String previousUser =
                                        assignedSeats.putIfAbsent(
                                                assignedSeatId, username);

                                if (previousUser != null) {

                                    duplicateBookings.incrementAndGet();

                                    System.err.println(
                                            "DOUBLE BOOKING | Seat: "
                                                    + assignedSeatId
                                                    + " | Previous user: "
                                                    + previousUser
                                                    + " | Current user: "
                                                    + username
                                    );
                                }
                            }

                            case 409 -> conflict.incrementAndGet();

                            default -> {

                                failed.incrementAndGet();

                                System.err.println(
                                        username
                                                + " | HTTP " + status
                                                + " | Body: " + response.body()
                                );
                            }
                        }

                    } catch (Exception e) {

                        failed.incrementAndGet();

                        exceptionCounts
                                .computeIfAbsent(
                                        e.getClass().getSimpleName(),
                                        k -> new AtomicInteger())
                                .incrementAndGet();

                        System.err.println(
                                username
                                        + " | " + e.getClass().getName()
                                        + " | " + e.getMessage()
                        );

                        e.printStackTrace();

                        if (e instanceof InterruptedException) {
                            Thread.currentThread().interrupt();
                        }
                    }
                });
            }
        });

        ready.await();

        long startTime = System.currentTimeMillis();

        start.countDown();

        executor.shutdown();

        if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {

            executor.shutdownNow();

            System.out.println("Test timed out");

            return;
        }

        long duration = System.currentTimeMillis() - startTime;

        System.out.println("\n===== TEST RESULTS =====");

        System.out.println("Total Requests     : " + totalRequests);
        System.out.println("Success            : " + success.get());
        System.out.println("Conflict           : " + conflict.get());
        System.out.println("Other Failures     : " + failed.get());
        System.out.println("Unique Seats       : " + assignedSeats.size());
        System.out.println("Duplicate Bookings : " + duplicateBookings.get());
        System.out.println("Duration           : " + duration + " ms");

        System.out.printf(
                "Throughput         : %.2f requests/sec%n",
                totalRequests * 1000.0 / Math.max(duration, 1)
        );

        System.out.println("\n===== HTTP STATUS COUNTS =====");

        httpStatusCounts.forEach((status, count) ->
                System.out.println("HTTP " + status + " : " + count.get())
        );

        System.out.println("\n===== EXCEPTION COUNTS =====");

        if (exceptionCounts.isEmpty()) {
            System.out.println("No exceptions");
        } else {
            exceptionCounts.forEach((exception, count) ->
                    System.out.println(exception + " : " + count.get())
            );
        }

        System.out.println("\n===== REQUESTED SEAT GROUPS =====");

        seatSuccess.forEach((seatId, count) ->
                System.out.println(
                        "Requested Seat " + seatId
                                + " -> Successful bookings: " + count.get()
                )
        );

        System.out.println("\n===== ACTUAL SEAT ALLOCATION =====");

        assignedSeats.entrySet()
                .stream()
                .sorted(Map.Entry.comparingByKey())
                .forEach(entry ->
                        System.out.println(
                                "Seat " + entry.getKey()
                                        + " -> " + entry.getValue()
                        )
                );
    }
}