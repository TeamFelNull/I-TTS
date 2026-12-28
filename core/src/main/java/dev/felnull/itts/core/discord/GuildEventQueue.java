package dev.felnull.itts.core.discord;

import org.apache.logging.log4j.LogManager;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** ギルドごとにスレッドを増やさず、同じギルドのイベントを受信順に処理する。 */
final class GuildEventQueue {
    /** 共通の待ち行列では同じギルドの処理が並行するため、固定数のキューに振り分ける。 */
    private final ThreadPoolExecutor[] workers = new ThreadPoolExecutor[8];

    GuildEventQueue() {
        for (int i = 0; i < workers.length; i++) {
            workers[i] = new ThreadPoolExecutor(1, 1, 60, TimeUnit.SECONDS, new ArrayBlockingQueue<>(128),
                    Thread.ofPlatform().name("guild-events-" + i).daemon().factory());
            workers[i].allowCoreThreadTimeOut(true);
        }
    }

    boolean submit(long guildId, Runnable task) {
        int index = Math.floorMod(Long.hashCode(guildId ^ (guildId >>> 22)), workers.length);
        try {
            workers[index].execute(() -> {
                try {
                    task.run();
                } catch (RuntimeException ex) {
                    LogManager.getLogger(GuildEventQueue.class).warn("Guild event failed: {}", guildId, ex);
                }
            });
            return true;
        } catch (RejectedExecutionException ex) {
            LogManager.getLogger(GuildEventQueue.class).warn("Guild event queue full: {}", guildId);
            return false;
        }
    }
}
