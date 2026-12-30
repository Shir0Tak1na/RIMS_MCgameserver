package io.github.shir0tak1na.rims.spike.recovery;

/** Fails closed when recovery code is invoked away from its owning server thread. */
@FunctionalInterface
public interface ServerThreadGuard {
    void requireServerThread();
}
