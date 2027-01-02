package io.github.shir0tak1na.rims.games.pubb.runtime;

import io.github.shir0tak1na.rims.games.pubb.items.PubbProjectileWeapons;
import java.util.Objects;

/**
 * The PUBB side of one server run: the single owner of every piece of PUBB runtime state.
 *
 * <h2>Why this exists (S2-B)</h2>
 * <p>Until this class, the only per-server PUBB runtime state - the projectile weapon records - was a
 * static field inside {@link PubbInterferenceAdapter}. A static field belongs to the JVM, not to a
 * world: a reloaded server would have inherited the previous instance's shots, and there was no place
 * to hang the state the later slices need (session, zone, projectiles, traps, stats).</p>
 *
 * <p>There is exactly one {@code PubbRuntime} per server run. It is created by the composition root
 * when the server starts, handed to the event adapters through a {@code Supplier}, and closed when the
 * server stops. A closed runtime is inert: the adapters skip it, and any direct use fails loudly</p>
 * <p>instead of reading cleared state.</p>
 *
 * <h2>Contract (S2-C)</h2>
 * <table>
 *   <caption>ownership</caption>
 *   <tr><th>owner</th><td>the composition root ({@code RimsCore}); created per server run</td></tr>
 *   <tr><th>created</th><td>{@code SERVER_STARTED}</td></tr>
 *   <tr><th>destroyed</th><td>{@code SERVER_STOPPING} via {@link #close()}, idempotent</td></tr>
 *   <tr><th>thread</th><td>server thread only; never created, closed or read from another thread</td></tr>
 *   <tr><th>mutable</th><td>yes, server thread only; the sub-objects are append/remove state</td></tr>
 *   <tr><th>cross-session</th><td>never: a new server run gets a new instance and the old one is closed</td></tr>
 *   <tr><th>nullable</th><td>no; the adapters hold a {@code Supplier} that may answer {@code null}
 *       before the server starts, and must skip the callback in that case</td></tr>
 * </table>
 *
 * <p>Pure Java: no Minecraft type is imported, so the lifecycle is pinned by a plain unit test.</p>
 */
public final class PubbRuntime {
    /** The weapons that fired the projectiles currently in flight. */
    private final PubbProjectileWeapons projectiles = new PubbProjectileWeapons();

    /** Set by {@link #close()}; a closed runtime never hands out its state again. */
    private boolean closed;

    private PubbRuntime() {
    }

    /**
     * Starts one server run's PUBB runtime; called by the composition root at {@code SERVER_STARTED}.
     *
     * @return a fresh, open runtime, never {@code null}
     */
    public static PubbRuntime start() {
        return new PubbRuntime();
    }

    /**
     * The projectile weapon records of this run.
     *
     * @return the tracker, never {@code null}
     * @throws IllegalStateException when the runtime was already closed
     */
    public PubbProjectileWeapons projectiles() {
        if (closed) {
            throw new IllegalStateException("the PUBB runtime is closed; a stopped server has no"
                    + " projectile state");
        }
        return projectiles;
    }

    /**
     * Whether this runtime was closed.
     *
     * @return {@code true} after {@link #close()}
     */
    public boolean closed() {
        return closed;
    }

    /**
     * Stops this run: drops every projectile record and makes the runtime inert.
     *
     * <p>Idempotent on purpose - both the shutdown path and a failed start may call it - and the
     * tracker is cleared before the flag so nothing can be read out of a half-closed object.</p>
     */
    public void close() {
        if (closed) {
            return;
        }
        projectiles.clear();
        closed = true;
    }

    @Override
    public String toString() {
        return "PubbRuntime[closed=" + closed + ", shots=" + projectiles.size() + "]";
    }
}
