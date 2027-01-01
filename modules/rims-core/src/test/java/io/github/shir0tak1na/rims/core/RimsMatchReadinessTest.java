package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the READY_CHECK of {@code /pubbgame go}: a round only commits when every target was prepared.
 *
 * <p>The command used to enter {@code RUNNING} first and teleport afterwards, which is how a round
 * ended up half initialised. The verdict and the two id lists are the whole contract here.</p>
 */
class RimsMatchReadinessTest {
    @Test
    void everyTargetPreparedCommits() {
        RimsMatchReadiness.Outcome outcome =
                RimsMatchReadiness.prepare(List.of("alice", "bob"), id -> true);

        assertTrue(outcome.committed());
        assertEquals(RimsMatchReadiness.Verdict.COMMIT, outcome.verdict());
        assertEquals(List.of("alice", "bob"), outcome.prepared());
        assertEquals(List.of(), outcome.failed());
        assertEquals("none", outcome.failList());
        assertEquals("verdict=COMMIT prepared=2 failed=0 (none)", outcome.describe());
    }

    @Test
    void oneUnpreparedTargetAbortsAndNamesIt() {
        RimsMatchReadiness.Outcome outcome = RimsMatchReadiness.prepare(List.of("alice", "bob", "carol"),
                id -> !id.equals("bob"));

        assertFalse(outcome.committed());
        assertEquals(RimsMatchReadiness.Verdict.ABORT, outcome.verdict());
        assertEquals(List.of("alice", "carol"), outcome.prepared());
        assertEquals(List.of("bob"), outcome.failed());
        assertEquals("bob", outcome.failList());
    }

    /** Nothing to prepare is not a round either: an empty roster must not enter RUNNING. */
    @Test
    void anEmptyRosterAborts() {
        RimsMatchReadiness.Outcome outcome = RimsMatchReadiness.prepare(List.of(), id -> true);

        assertFalse(outcome.committed());
        assertEquals(RimsMatchReadiness.Verdict.ABORT, outcome.verdict());
        assertEquals(List.of(), outcome.prepared());
        assertEquals(List.of(), outcome.failed());
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class, () -> RimsMatchReadiness.prepare(null, id -> true));
        assertThrows(NullPointerException.class,
                () -> RimsMatchReadiness.prepare(List.of("alice"), null));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsMatchReadiness.Outcome(RimsMatchReadiness.Verdict.COMMIT,
                        List.of("alice"), List.of("bob")));
    }
}
