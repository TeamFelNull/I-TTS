package dev.felnull.itts.core.statistics;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 読み上げ統計の書き込みキュー
 */
final class StatisticsWriteQueue {
    /** 並行して実行する書き込みの上限 */
    private static final int WORKERS = 2;

    /** 実行待ちの書き込みの上限 */
    private static final int CAPACITY = 128;

    /** 統計専用ワーカー */
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(WORKERS, WORKERS, 30, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(CAPACITY), Thread.ofPlatform().daemon().name("statistics-writer-", 1).factory());

    StatisticsWriteQueue() {
        executor.allowCoreThreadTimeOut(true);
    }

    boolean offer(Runnable write) {
        try {
            executor.execute(write);
            return true;
        } catch (RejectedExecutionException e) {
            // 呼び出し元で実行すると音声再生までDBの応答待ちになる。
            return false;
        }
    }
}
