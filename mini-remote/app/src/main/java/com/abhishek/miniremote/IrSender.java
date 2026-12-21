package com.abhishek.miniremote;

import android.os.Handler;
import android.os.HandlerThread;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Off-main-thread IR sending with a small pending cap (like the original
 * app): at most {@link #MAX_PENDING} taps queue up, extra taps are dropped
 * instead of flooding the hardware queue.
 */
final class IrSender {

    private static final int MAX_PENDING = 2;

    private final HandlerThread thread;
    private final Handler handler;
    private final AtomicInteger pending = new AtomicInteger(0);

    IrSender() {
        thread = new HandlerThread("ir-worker");
        thread.start();
        handler = new Handler(thread.getLooper());
    }

    /** Queue a tap. Returns false when the queue is full (tap dropped). */
    boolean post(Runnable task) {
        if (pending.get() >= MAX_PENDING) {
            return false;
        }
        pending.incrementAndGet();
        handler.post(() -> {
            try {
                task.run();
            } finally {
                pending.decrementAndGet();
            }
        });
        return true;
    }

    /** Queue a multi-command sequence as one unit (bypasses the tap cap). */
    void postSequence(Runnable task) {
        handler.post(task);
    }

    void shutdown() {
        thread.quitSafely();
    }
}
