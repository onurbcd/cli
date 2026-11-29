package com.onurbcd.cli;

import java.io.PrintWriter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Prints a once-per-second elapsed-time counter on the console while the application is starting,
 * so the user gets feedback before the interactive shell prompt is available.
 */
final class StartupCounter {

    private static final long DEFAULT_INTERVAL_MILLIS = 1000;
    private static final long JOIN_TIMEOUT_MILLIS = 1000;
    private static final String CLEAR_LINE = "\r\033[K";

    private final PrintWriter out;
    private final long intervalMillis;
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final Thread thread;

    StartupCounter(PrintWriter out) {
        this(out, DEFAULT_INTERVAL_MILLIS);
    }

    StartupCounter(PrintWriter out, long intervalMillis) {
        this.out = out;
        this.intervalMillis = intervalMillis;
        this.thread = Thread.ofPlatform().daemon().name("startup-counter").unstarted(this::run);
    }

    void start() {
        thread.start();
    }

    void stop() {
        stopped.countDown();

        try {
            thread.join(JOIN_TIMEOUT_MILLIS);
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private void run() {
        var seconds = 0;
        print(seconds);

        try {
            while (!stopped.await(intervalMillis, TimeUnit.MILLISECONDS)) {
                seconds++;
                print(seconds);
            }
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }

        out.print(CLEAR_LINE);
        out.flush();
    }

    private void print(int seconds) {
        out.print("\rStarting CLI... " + seconds + "s");
        out.flush();
    }
}
