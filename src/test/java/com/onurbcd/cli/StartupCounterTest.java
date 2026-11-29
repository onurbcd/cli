package com.onurbcd.cli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

class StartupCounterTest {

    private static final long FAST_INTERVAL_MILLIS = 5;
    private static final long NEVER_TICKS_MILLIS = 60_000;
    private static final long AWAIT_SECONDS = 10;
    private static final String THREAD_NAME = "startup-counter";
    private static final String FRAME_0 = "\rStarting CLI... 0s";
    private static final String FRAME_1 = "\rStarting CLI... 1s";
    private static final String FRAME_2 = "\rStarting CLI... 2s";
    private static final String CLEAR_LINE = "\r\033[K";

    @Nested
    @DisplayName("start and stop")
    class StartAndStop {

        @Test
        @DisplayName("should print the elapsed seconds in order, one frame per interval, and clear the line on stop")
        void givenFastInterval_whenStartAndStop_shouldPrintFramesInOrderAndClearLine() throws InterruptedException {
            try (var output = new SignalingOutputStream(FRAME_2)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8), FAST_INTERVAL_MILLIS);

                counter.start();
                assertThat(output.await()).isTrue();
                counter.stop();

                assertThat(output.text()).startsWith(FRAME_0 + FRAME_1 + FRAME_2).endsWith(CLEAR_LINE);
                assertThat(output.text()).doesNotContain("-1s");
            }
        }

        @Test
        @DisplayName("should use a one second interval by default, so stopping right after the first frame prints no second frame")
        void givenDefaultInterval_whenStopRightAfterStart_shouldPrintOnlyFirstFrameAndClearLine() throws InterruptedException {
            try (var output = new SignalingOutputStream(FRAME_0)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8));

                counter.start();
                assertThat(output.await()).isTrue();
                counter.stop();

                assertThat(output.text()).isEqualTo(FRAME_0 + CLEAR_LINE);
            }
        }

        @Test
        @DisplayName("should run on a daemon thread so it never keeps the JVM alive")
        void givenStartedCounter_whenInspectThreads_shouldBeDaemon() throws InterruptedException {
            try (var output = new SignalingOutputStream(FRAME_0)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8), NEVER_TICKS_MILLIS);

                counter.start();
                assertThat(output.await()).isTrue();

                assertThat(Thread.getAllStackTraces().keySet())
                        .filteredOn(thread -> THREAD_NAME.equals(thread.getName()))
                        .singleElement()
                        .satisfies(thread -> assertThat(thread.isDaemon()).isTrue());

                counter.stop();

                assertThat(Thread.getAllStackTraces().keySet())
                        .noneMatch(thread -> THREAD_NAME.equals(thread.getName()));
            }
        }

        @Test
        @DisplayName("stop without start should print nothing")
        void givenNotStarted_whenStop_shouldPrintNothing() {
            try (var output = new SignalingOutputStream(FRAME_0)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8), FAST_INTERVAL_MILLIS);

                counter.stop();

                assertThat(output.text()).isEmpty();
            }
        }

        @Test
        @DisplayName("interrupting the counter thread itself should still clear the line and end the thread")
        void givenInterruptedCounterThread_whenRunning_shouldClearLineAndEnd() throws InterruptedException {
            try (var output = new SignalingOutputStream(FRAME_0)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8), NEVER_TICKS_MILLIS);
                counter.start();
                assertThat(output.await()).isTrue();
                var counterThread = Thread.getAllStackTraces().keySet().stream()
                        .filter(thread -> THREAD_NAME.equals(thread.getName()))
                        .findFirst()
                        .orElseThrow();

                counterThread.interrupt();
                counterThread.join(TimeUnit.SECONDS.toMillis(AWAIT_SECONDS));

                assertThat(counterThread.isAlive()).isFalse();
                assertThat(output.text()).isEqualTo(FRAME_0 + CLEAR_LINE);
                assertThat(output.interruptedAtLastFlush()).isTrue();
            }
        }

        @Test
        @DisplayName("stop called from an interrupted thread should keep the interrupt flag and still stop the counter")
        void givenInterruptedCaller_whenStop_shouldRestoreInterruptFlag() throws InterruptedException {
            try (var output = new SignalingOutputStream(FRAME_0)) {
                var counter = new StartupCounter(new PrintWriter(output, false, StandardCharsets.UTF_8), NEVER_TICKS_MILLIS);
                counter.start();
                assertThat(output.await()).isTrue();

                var counterThread = Thread.getAllStackTraces().keySet().stream()
                        .filter(thread -> THREAD_NAME.equals(thread.getName()))
                        .findFirst()
                        .orElseThrow();

                Thread.currentThread().interrupt();
                counter.stop();
                var interrupted = Thread.interrupted();
                counterThread.join(TimeUnit.SECONDS.toMillis(AWAIT_SECONDS));

                assertThat(interrupted).isTrue();
                assertThat(counterThread.isAlive()).isFalse();
                assertThat(output.text()).endsWith(CLEAR_LINE);
            }
        }
    }

    /**
     * Mimics a buffered terminal: bytes only become visible after {@code flush()}, and a latch is released once the
     * expected marker has been flushed.
     */
    private static final class SignalingOutputStream extends OutputStream {

        private final ByteArrayOutputStream pending = new ByteArrayOutputStream();
        private final ByteArrayOutputStream flushed = new ByteArrayOutputStream();
        private final CountDownLatch latch = new CountDownLatch(1);
        private final String marker;
        private volatile boolean interruptedAtLastFlush;

        SignalingOutputStream(String marker) {
            this.marker = marker;
        }

        @Override
        public synchronized void write(int b) {
            pending.write(b);
        }

        @Override
        public synchronized void flush() {
            interruptedAtLastFlush = Thread.currentThread().isInterrupted();
            flushed.writeBytes(pending.toByteArray());
            pending.reset();

            if (text().contains(marker)) {
                latch.countDown();
            }
        }

        boolean interruptedAtLastFlush() {
            return interruptedAtLastFlush;
        }

        boolean await() throws InterruptedException {
            return latch.await(AWAIT_SECONDS, TimeUnit.SECONDS);
        }

        synchronized String text() {
            return flushed.toString(StandardCharsets.UTF_8);
        }

        @Override
        public void close() {
            // nothing to release; present so it can be used in try-with-resources
        }
    }
}
