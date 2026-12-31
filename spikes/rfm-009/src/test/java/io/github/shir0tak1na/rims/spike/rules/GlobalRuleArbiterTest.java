package io.github.shir0tak1na.rims.spike.rules;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GlobalRuleArbiterTest {
    @Test void firstAcquireChangesThenSameValueSharesAndConflictsAreRejected() {
        GlobalRuleArbiter a = new GlobalRuleArbiter("keep_inventory");
        assertEquals(GlobalRuleArbiter.Action.APPLY_TARGET, a.acquire("alpha", true, false)); assertEquals(false, a.record().original()); assertEquals(true, a.record().target());
        assertEquals(GlobalRuleArbiter.Action.SHARED, a.acquire("beta", true, true)); assertEquals(Set.of("alpha", "beta"), a.record().holders());
        assertEquals(GlobalRuleArbiter.Action.SHARED_IDEMPOTENT, a.acquire("alpha", true, true));
        assertEquals(GlobalRuleArbiter.Action.CONFLICT_REJECTED, a.acquire("gamma", false, true)); assertEquals(Set.of("alpha", "beta"), a.record().holders()); assertEquals(true, a.record().target());
    }

    @Test void onlyLastHolderRestoresOriginalAndOtherReleasesDoNotClear() {
        GlobalRuleArbiter a = new GlobalRuleArbiter("keep_inventory"); a.acquire("alpha", true, false); a.acquire("beta", true, true);
        assertEquals(GlobalRuleArbiter.Action.NOT_HELD, a.release("gamma", true));
        assertEquals(GlobalRuleArbiter.Action.RELEASED_STILL_HELD, a.release("alpha", true)); assertEquals(Set.of("beta"), a.record().holders());
        assertEquals(GlobalRuleArbiter.Action.RESTORE_ORIGINAL, a.release("beta", true)); assertFalse(a.hasRecord());
        assertEquals(GlobalRuleArbiter.Action.NO_RECORD, a.release("beta", true));
    }

    @Test void adminDriftIsLockedPreservedAndCanOnlyBeAcknowledgedExplicitly() {
        GlobalRuleArbiter a = new GlobalRuleArbiter("keep_inventory"); a.acquire("alpha", true, false);
        assertEquals(GlobalRuleArbiter.Action.DRIFT_REPORTED, a.inspect(false)); assertEquals(GlobalRuleArbiter.State.DRIFTED, a.record().state()); assertEquals(true, a.record().target());
        assertEquals(GlobalRuleArbiter.Action.DRIFT_LOCKED, a.acquire("beta", true, false)); assertEquals(GlobalRuleArbiter.Action.DRIFT_LOCKED, a.release("alpha", false));
        assertTrue(a.acknowledgeDrift()); assertFalse(a.hasRecord()); assertFalse(a.acknowledgeDrift());
    }

    @Test void recoveryRestoresTargetAndPreservesUnknownOrOriginalValues() {
        GlobalRuleArbiter a = new GlobalRuleArbiter("keep_inventory"); a.acquire("alpha", true, false);
        assertEquals(GlobalRuleArbiter.Action.RESTORE_ORIGINAL, a.recover(true)); assertFalse(a.hasRecord());
        a.installRestored(GlobalRuleArbiter.restored("keep_inventory", false, true, Set.of("alpha"), GlobalRuleArbiter.State.ACTIVE));
        assertEquals(GlobalRuleArbiter.Action.CLEARED_ALREADY_ORIGINAL, a.recover(false)); assertFalse(a.hasRecord());
        GlobalRuleArbiter twoValued = new GlobalRuleArbiter("keep_inventory"); twoValued.acquire("alpha", true, false); assertEquals(GlobalRuleArbiter.Action.DRIFT_REPORTED, twoValued.release("alpha", false)); assertEquals(GlobalRuleArbiter.State.DRIFTED, twoValued.record().state());
    }

    @Test void sameAsOriginalAcquireDoesNotNeedApplyAndReleaseClears() {
        GlobalRuleArbiter a = new GlobalRuleArbiter("keep_inventory");
        assertEquals(GlobalRuleArbiter.Action.SHARED, a.acquire("alpha", false, false)); assertEquals(GlobalRuleArbiter.Action.CLEARED_ALREADY_ORIGINAL, a.release("alpha", false)); assertFalse(a.hasRecord());
        a.acquire("alpha", true, false); assertEquals(GlobalRuleArbiter.Action.RESTORE_ORIGINAL, a.release("alpha", true)); assertFalse(a.hasRecord());
    }
}
