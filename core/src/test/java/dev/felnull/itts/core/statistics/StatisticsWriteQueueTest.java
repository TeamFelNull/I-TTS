package dev.felnull.itts.core.statistics;

import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 統計DBの応答待ちが続いたときの受付上限
 */
class StatisticsWriteQueueTest {
    @Test
    void rejectsOverflowWithoutRunningOnCallerAndResumesAfterDraining() throws InterruptedException {
        StatisticsWriteQueue writes = new StatisticsWriteQueue();
        CountDownLatch started = new CountDownLatch(2);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch drained = new CountDownLatch(128);
        try {
            for (int i = 0; i < 2; i++) {
                assertTrue(writes.offer(() -> {
                    started.countDown();
                    try {
                        release.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }));
            }
            assertTrue(started.await(5, TimeUnit.SECONDS));
            for (int i = 0; i < 128; i++) {
                assertTrue(writes.offer(drained::countDown));
            }
            assertFalse(writes.offer(() -> fail("Overflow must not run on the caller")));
            assertEquals(128, drained.getCount());
        } finally {
            release.countDown();
        }
        assertTrue(drained.await(5, TimeUnit.SECONDS));
        CountDownLatch resumed = new CountDownLatch(1);
        assertTrue(writes.offer(resumed::countDown));
        assertTrue(resumed.await(5, TimeUnit.SECONDS));
    }
}
