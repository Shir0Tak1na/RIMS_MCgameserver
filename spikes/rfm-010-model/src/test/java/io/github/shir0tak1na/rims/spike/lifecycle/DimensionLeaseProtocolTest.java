package io.github.shir0tak1na.rims.spike.lifecycle;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.spike.lifecycle.DimensionLeaseProtocol.*;

class DimensionLeaseProtocolTest {
    static final class Journal implements DimensionLeaseProtocol.Journal { final List<LeaseRecord> writes = new ArrayList<>(); boolean failNext; public void append(LeaseRecord r) throws Exception { if (failNext) { failNext = false; throw new java.io.IOException("simulated disk failure"); } writes.add(r); } }
    private static final String D="rims:arena_pool_0";
    @Test void reservationPersistsBeforeFenceAndOnlyAvailableAllocatable() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,10); Fence f=p.reserve(D,"a",11);
        assertEquals(State.AVAILABLE,j.writes.get(j.writes.size()-2).state()); assertEquals(State.RESERVED,j.writes.get(j.writes.size()-1).state()); assertEquals(1,f.generation());
        assertEquals("NOT_AVAILABLE",assertThrows(ProtocolException.class,()->p.reserve(D,"b",12)).code); assertFalse(p.authorizeMutation(f)); assertThrows(ProtocolException.class,()->p.beginRelease(f,12));
    }
    @Test void persistenceFailureLeavesPreviousStateAndNoFence() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); j.failNext=true;
        assertThrows(ProtocolException.class,()->p.reserve(D,"a",1)); assertEquals(State.AVAILABLE,p.get(D).state()); assertEquals(0,p.get(D).generation());
        Fence f=p.reserve(D,"a",2); assertEquals(1,f.generation()); j.failNext=true; assertThrows(ProtocolException.class,()->p.activate(f,3)); assertEquals(State.RESERVED,p.get(D).state()); p.activate(f,4); assertEquals(State.ACTIVE,p.get(D).state());
    }
    @Test void lifecycleDrainsTasksVerifiesResetAndMonotonicGenerationRejectsOldFence() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); Fence old=p.reserve(D,"a",1); p.activate(old,2); assertTrue(p.authorizeMutation(old)); p.beginTask(old,3); p.beginRelease(old,4);
        assertFalse(p.authorizeMutation(old)); assertThrows(ProtocolException.class,()->p.beginTask(old,5)); assertEquals("TASK_DRAIN_PENDING",assertThrows(ProtocolException.class,()->p.beginReset(old,5)).code); p.completeTask(old,6); p.beginReset(old,7);
        assertThrows(ProtocolException.class,()->p.completeReset(old,8)); p.verifyReset(old,9); p.completeReset(old,10); assertEquals(State.AVAILABLE,p.get(D).state()); assertEquals(1,p.get(D).generation());
        Fence fresh=p.reserve(D,"b",11); p.activate(fresh,12); assertEquals(2,fresh.generation()); assertNotEquals(old.leaseId(),fresh.leaseId()); assertFalse(p.authorizeMutation(old)); assertEquals("STALE_FENCE",assertThrows(ProtocolException.class,()->p.heartbeat(old,13)).code); assertTrue(p.authorizeMutation(fresh));
    }
    @Test void resetFailureAndCrashStayQuarantinedUntilVerifiedRecoveryAndRecoveryIsIdempotent() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); Fence f=p.reserve(D,"a",1); p.activate(f,2); p.beginTask(f,3); p.beginRelease(f,4); p.completeTask(f,5); p.beginReset(f,6); p.failReset(f,7,"block_restore_failed");
        assertEquals(State.QUARANTINED,p.get(D).state()); assertEquals("NOT_AVAILABLE",assertThrows(ProtocolException.class,()->p.reserve(D,"b",8)).code);
        DimensionLeaseProtocol restarted=new DimensionLeaseProtocol(j); restarted.recoverOnStartup(j.writes); assertEquals(State.QUARANTINED,restarted.get(D).state()); assertEquals("INVALID_TRANSITION",assertThrows(ProtocolException.class,()->restarted.beginReset(f,9)).code); assertFalse(restarted.authorizeMutation(f));
        restarted.beginRecovery(D,10); restarted.beginRecovery(D,10); assertEquals(State.RECOVERING,restarted.get(D).state()); assertThrows(ProtocolException.class,()->restarted.completeRecovery(D,11)); restarted.verifyRecovery(D,12); restarted.verifyRecovery(D,12); assertTrue(restarted.completeRecovery(D,13)); assertFalse(restarted.completeRecovery(D,14)); assertEquals(State.AVAILABLE,restarted.get(D).state()); assertEquals(1,restarted.get(D).generation());
    }
    @Test void midResetCrashNeverBecomesAvailableBeforeCleanRecovery() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); Fence f=p.reserve(D,"a",1); p.activate(f,2); p.beginRelease(f,3); p.beginReset(f,4); p.verifyReset(f,5);
        DimensionLeaseProtocol restarted=new DimensionLeaseProtocol(j); restarted.recoverOnStartup(j.writes); assertEquals(State.QUARANTINED,restarted.get(D).state()); assertEquals("CRASH_RECOVERY_REQUIRED",restarted.get(D).recoveryPhase()); assertEquals("NOT_AVAILABLE",assertThrows(ProtocolException.class,()->restarted.reserve(D,"b",6)).code);
        DimensionLeaseProtocol fresh = new DimensionLeaseProtocol(j); fresh.recoverOnStartup(j.writes); assertEquals(State.QUARANTINED, fresh.get(D).state()); assertEquals("NOT_AVAILABLE", assertThrows(ProtocolException.class, () -> fresh.reserve(D, "c", 7)).code);
    }
    @Test void concurrentReservationsGrantExactlyOneLease() throws Exception {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); int n=24; ExecutorService ex=Executors.newFixedThreadPool(n); CountDownLatch start=new CountDownLatch(1); CountDownLatch done=new CountDownLatch(n); AtomicInteger ok=new AtomicInteger(); AtomicInteger rejected=new AtomicInteger();
        for(int i=0;i<n;i++){final int id=i;ex.submit(()->{try{start.await();p.reserve(D,"inst-"+id,10);ok.incrementAndGet();}catch(ProtocolException e){if("NOT_AVAILABLE".equals(e.code))rejected.incrementAndGet();}catch(Exception e){throw new RuntimeException(e);}finally{done.countDown();}});}
        start.countDown(); assertTrue(done.await(10,TimeUnit.SECONDS)); ex.shutdownNow(); assertEquals(1,ok.get()); assertEquals(n-1,rejected.get()); LeaseRecord r=p.get(D); assertEquals(State.RESERVED,r.state()); assertEquals(1,r.generation());
    }
    @Test void leaseExpiryOnlyQuarantinesAndOldTasksCannotMutateAfterReuse() {
        Journal j=new Journal(); DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); p.provision(D,0); Fence a=p.reserve(D,"a",1); p.activate(a,2); p.beginTask(a,3); p.heartbeat(a,100); assertFalse(p.expireIfStale(D,150,100)); assertTrue(p.expireIfStale(D,250,100)); assertEquals(State.QUARANTINED,p.get(D).state()); assertFalse(p.authorizeMutation(a));
        p.beginRecovery(D,251); p.verifyRecovery(D,252); p.completeRecovery(D,253); Fence b=p.reserve(D,"b",254); p.activate(b,255); assertTrue(p.authorizeMutation(b)); assertFalse(p.authorizeMutation(a)); assertThrows(ProtocolException.class,()->p.completeTask(a,256));
    }
    @Test void malformedKeysAndInvalidTransitionsFailClosed() {
        Journal j=new Journal(); DimensionLegacy: { DimensionLeaseProtocol p=new DimensionLeaseProtocol(j); assertThrows(ProtocolException.class,()->p.provision("BAD KEY",0)); assertThrows(ProtocolException.class,()->p.get("rims:missing")); p.provision(D,0); Fence f=p.reserve(D,"a",1); assertThrows(ProtocolException.class,()->p.activate(new Fence(D,"a",f.leaseId(),99),2)); assertThrows(ProtocolException.class,()->p.verifyReset(f,2)); assertThrows(ProtocolException.class,()->p.beginRecovery(D,2)); }
    }
}
