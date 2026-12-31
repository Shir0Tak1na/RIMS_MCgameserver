package io.github.shir0tak1na.rims.spike.prep;

import java.util.concurrent.atomic.AtomicInteger;

/** Recording assertion that a protected operation runs on the captured owner thread. */
public final class ThreadAffinityGuard {
    private final long ownerThreadId;
    private final String ownerThreadName;
    private final AtomicInteger checks = new AtomicInteger();
    private final AtomicInteger violations = new AtomicInteger();

    private ThreadAffinityGuard(Thread owner) { this.ownerThreadId = owner.threadId(); this.ownerThreadName = owner.getName(); }

    public static ThreadAffinityGuard captureCurrent() { return new ThreadAffinityGuard(Thread.currentThread()); }

    public void requireOwner(String operation) {
        checks.incrementAndGet();
        if (Thread.currentThread().threadId() != ownerThreadId) {
            violations.incrementAndGet();
            throw new IllegalStateException("THREAD_AFFINITY_VIOLATION operation=" + operation + " owner=" + ownerThreadName + " actual=" + Thread.currentThread().getName());
        }
    }

    public long ownerThreadId() { return ownerThreadId; }
    public String ownerThreadName() { return ownerThreadName; }
    public int checks() { return checks.get(); }
    public int violations() { return violations.get(); }
}
