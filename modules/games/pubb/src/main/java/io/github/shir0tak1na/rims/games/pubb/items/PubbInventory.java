package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/** Pure Java port of PUBB's 36-slot interference rules (27 main + 9 hotbar). Minecraft adapter is separate. */
public final class PubbInventory {
    public static final int TOTAL_SLOTS = 36; public static final String SOUL_SAND = "minecraft:soul_sand", SOUL_SOIL = "minecraft:soul_soil";
    private final List<Stack> slots;
    public record Stack(String itemId, int count, String components) { public Stack { if(itemId==null||itemId.isBlank())throw new IllegalArgumentException("itemId"); if(count<=0)throw new IllegalArgumentException("count"); components=components==null?"":components; } public Stack withCount(int c){return new Stack(itemId,c,components);} }
    public record ErodeOutcome(PubbInventory inventory,int slot,Stack before,Stack after){public boolean changed(){return slot>=0;}}
    public record CorruptOutcome(PubbInventory inventory,int sourceSlot,Stack before,Stack decrementedSource,int placedSlot,Stack replacement,boolean dropped){}
    public record InsertOutcome(PubbInventory inventory,int placedSlot,boolean dropped){}
    private PubbInventory(List<Stack> slots){this.slots=Collections.unmodifiableList(slots);}
    public static PubbInventory empty(){return new PubbInventory(new ArrayList<>(Collections.nCopies(TOTAL_SLOTS,null)));}
    public static PubbInventory of(List<Stack> source){if(source.size()!=TOTAL_SLOTS)throw new IllegalArgumentException("expected 36 slots");return new PubbInventory(new ArrayList<>(source));}
    public Stack slot(int index){return slots.get(index);} public boolean isEmpty(int index){return slots.get(index)==null;}
    public ErodeOutcome erode(RandomGenerator random){return erodeFrom(random.nextInt(TOTAL_SLOTS));}
    /** Random start then circular cursor; destroys exactly one item and preserves remainder/components. */
    public ErodeOutcome erodeFrom(int start){
        Objects.checkIndex(start,TOTAL_SLOTS); List<Stack> next=new ArrayList<>(slots);
        for(int offset=0;offset<TOTAL_SLOTS;offset++){int index=(start+offset)%TOTAL_SLOTS;Stack current=slots.get(index);if(current==null)continue;Stack after=current.count()==1?null:current.withCount(current.count()-1);next.set(index,after);return new ErodeOutcome(new PubbInventory(next),index,current,after);}
        return new ErodeOutcome(this,-1,null,null);
    }
    public CorruptOutcome corrupt(RandomGenerator random){return corruptFrom(random.nextInt(TOTAL_SLOTS),random.nextBoolean());}
    /** One item turns into soul sand/soil; stack>1 decrements source and inserts one replacement or drops it when full. */
    public CorruptOutcome corruptFrom(int start,boolean chooseSoil){
        Objects.checkIndex(start,TOTAL_SLOTS);String replacementId=chooseSoil?SOUL_SOIL:SOUL_SAND;List<Stack> next=new ArrayList<>(slots);
        for(int offset=0;offset<TOTAL_SLOTS;offset++){int index=(start+offset)%TOTAL_SLOTS;Stack current=slots.get(index);if(current==null)continue;if(current.count()==1){Stack replacement=new Stack(replacementId,1,"");next.set(index,replacement);return new CorruptOutcome(new PubbInventory(next),index,current,null,index,replacement,false);}Stack decremented=current.withCount(current.count()-1);next.set(index,decremented);Stack replacement=new Stack(replacementId,1,"");for(int slot=0;slot<TOTAL_SLOTS;slot++)if(next.get(slot)==null){next.set(slot,replacement);return new CorruptOutcome(new PubbInventory(next),index,current,decremented,slot,replacement,false);}return new CorruptOutcome(new PubbInventory(next),index,current,decremented,-1,replacement,true);}
        return new CorruptOutcome(this,-1,null,null,-1,null,false);
    }
    public PubbInventory swap(int a, int b){Objects.checkIndex(a,TOTAL_SLOTS);Objects.checkIndex(b,TOTAL_SLOTS);List<Stack> next=new ArrayList<>(slots);Stack tmp=next.get(a);next.set(a,next.get(b));next.set(b,tmp);return new PubbInventory(next);}
    /** Vanilla-like give: first empty slot else drop. Used for pollution pane and overfill corruption. */
    public InsertOutcome insert(Stack stack){Objects.requireNonNull(stack,"stack");List<Stack> next=new ArrayList<>(slots);for(int slot=0;slot<TOTAL_SLOTS;slot++)if(next.get(slot)==null){next.set(slot,stack);return new InsertOutcome(new PubbInventory(next),slot,false);}return new InsertOutcome(this,-1,true);}
}
