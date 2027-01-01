package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * The READY_CHECK half of {@code /pubbgame go}: every participant has to be prepared before the round
 * is committed.
 *
 * <h2>Why this exists</h2>
 * <p>{@code /pubbgame go} used to switch the flow to {@code RUNNING} first and then teleport whoever
 * it could reach. A participant who was offline, or whose teleport the server refused, left the round
 * half initialised: the flow said {@code RUNNING}, the roster counted a survivor standing in another
 * dimension, and nobody had a rollback. The review's A-05 asked for the three-phase shape -
 * {@code PREPARE}, {@code READY}, {@code COMMIT} - with an explicit abort.</p>
 *
 * <h2>Shape</h2>
 * <p>The caller prepares every target and reports the answer per participant; this class decides the
 * verdict. Anything less than every target prepared is {@link Verdict#ABORT}, and the caller is then
 * responsible for putting back what it already moved. The class is pure Java, so the whole
 * ready/abort matrix is pinned by a plain unit test without a server.</p>
 */
final class RimsMatchReadiness {
    /** What one ready check decided. */
    enum Verdict {
        /** Every target was prepared; the round may enter {@code RUNNING}. */
        COMMIT,
        /** At least one target was not prepared, or there was nothing to prepare; do not start. */
        ABORT
    }

    /**
     * What one ready check found, so the caller can roll back exactly what it prepared.
     *
     * @param verdict whether the round may be committed
     * @param prepared targets this call prepared, in roster order; the caller restores these on abort
     * @param failed targets that could not be prepared, in roster order
     */
    record Outcome(Verdict verdict, List<String> prepared, List<String> failed) {
        Outcome {
            Objects.requireNonNull(verdict, "verdict");
            prepared = List.copyOf(prepared);
            failed = List.copyOf(failed);
            if (verdict == Verdict.COMMIT && !failed.isEmpty()) {
                throw new IllegalArgumentException("a committed ready check has no failed target");
            }
        }

        /** Whether the round may be committed. */
        boolean committed() {
            return verdict == Verdict.COMMIT;
        }

        /** The failed ids as {@code a,b}, or {@code none}. */
        String failList() {
            return failed.isEmpty() ? "none" : String.join(",", failed);
        }

        /** {@code verdict=.. prepared=.. failed=.. (names)}. */
        String describe() {
            return "verdict=" + verdict + " prepared=" + prepared.size() + " failed="
                    + failed.size() + " (" + failList() + ")";
        }
    }

    private RimsMatchReadiness() {
    }

    /**
     * Prepares every target and decides whether the round may be committed.
     *
     * @param targets the participants that have to be ready, in roster order
     * @param prepare what preparing one target means; {@code true} when it succeeded
     * @return the verdict plus the two id lists, never {@code null}
     * @throws NullPointerException when an argument is {@code null}
     */
    static Outcome prepare(List<String> targets, Predicate<String> prepare) {
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(prepare, "prepare");
        List<String> prepared = new ArrayList<>();
        List<String> failed = new ArrayList<>();
        for (String id : targets) {
            if (prepare.test(id)) {
                prepared.add(id);
            } else {
                failed.add(id);
            }
        }
        if (targets.isEmpty() || !failed.isEmpty()) {
            // Nothing to prepare is not a round either: an empty ready check used to enter RUNNING
            // with an empty roster and no way to win.
            return new Outcome(Verdict.ABORT, prepared, failed);
        }
        return new Outcome(Verdict.COMMIT, prepared, failed);
    }
}
