package io.github.shir0tak1na.rims.games.pubb.items;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.SOUL_SAND;
import static io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.SOUL_SOIL;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.*;

class PubbInventoryTest {
    static List<Stack> slots(){List<Stack> s=new ArrayList<>(java.util.Collections.nCopies(36,null));return s;}
    static Random fixed(int start,boolean bit){return new Random(){public int nextInt(int bound){return Math.floorMod(start,bound);}public boolean nextBoolean(){return bit;}};}
    @Test void erosionUsesCircularCursorFromRandomStartAndPreservesRemainderComponents(){
        List<Stack> s=slots();s.set(33,new Stack("minecraft:diamond_sword",5,"{damage:2}"));s.set(2,new Stack("minecraft:apple",1,"custom"));PubbInventory inv=PubbInventory.of(s);
        ErodeOutcome first=inv.erode(fixed(33,false));assertTrue(first.changed());assertEquals(33,first.slot());assertEquals(5,first.before().count());assertEquals(4,first.after().count());assertEquals("{damage:2}",first.after().components());assertEquals(new Stack("minecraft:apple",1,"custom"),first.inventory().slot(2));
        ErodeOutcome wrap=first.inventory().erode(fixed(34,false));assertEquals(2,wrap.slot());assertNull(wrap.after());assertNull(wrap.inventory().slot(2));assertTrue(wrap.inventory().isEmpty(2));
    }
    @Test void erosionOnEmptyInventoryIsNoop(){ErodeOutcome o=PubbInventory.empty().erodeFrom(0);assertFalse(o.changed());assertNull(o.before());assertNull(o.after());assertSame(PubbInventory.empty().slot(0),o.inventory().slot(0));}
    @Test void corruptionSingleCountReplacesWholeSlotWithChosenSoulVariant(){
        List<Stack> s=slots();s.set(1,new Stack("minecraft:shield",1,"{damage:5}"));PubbInventory inv=PubbInventory.of(s);
        CorruptOutcome sand=inv.corrupt(fixed(0,false));assertEquals(1,sand.sourceSlot());assertEquals(SOUL_SAND,sand.replacement().itemId());assertEquals(1,sand.inventory().slot(1).count());assertEquals("",sand.inventory().slot(1).components());assertNull(sand.decrementedSource());assertFalse(sand.dropped());
        CorruptOutcome soil=inv.corrupt(fixed(0,true));assertEquals(SOUL_SOIL,soil.replacement().itemId());
    }
    @Test void corruptionStackGreaterThanOneDecrementsSourceAndPlacesOrDropsOneReplacement(){
        List<Stack> s=slots();s.set(0,new Stack("minecraft:arrow",8,"{potion:poison}"));PubbInventory inv=PubbInventory.of(s);
        CorruptOutcome placed=inv.corrupt(fixed(0,true));assertEquals(0,placed.sourceSlot());assertEquals(7,placed.inventory().slot(0).count());assertEquals("{potion:poison}",placed.inventory().slot(0).components());assertEquals(1,placed.inventory().slot(1).count());assertEquals(SOUL_SOIL,placed.inventory().slot(1).itemId());assertEquals(1,placed.placedSlot());assertFalse(placed.dropped());
        List<Stack> full=new ArrayList<>(java.util.Collections.nCopies(36,new Stack("minecraft:stone",1,"")));full.set(20,new Stack("minecraft:arrow",2,"{tag:1}"));CorruptOutcome dropped=PubbInventory.of(full).corrupt(fixed(20,false));assertEquals(20,dropped.sourceSlot());assertEquals(1,dropped.inventory().slot(20).count());assertEquals(SOUL_SAND,dropped.replacement().itemId());assertEquals(-1,dropped.placedSlot());assertTrue(dropped.dropped());assertEquals(1,dropped.inventory().slot(20).count());
    }
    @Test void pollutionInsertUsesFirstEmptySlotElseDrops(){
        InsertOutcome one=PubbInventory.empty().insert(new Stack("minecraft:gray_stained_glass_pane",1,""));assertEquals(0,one.placedSlot());assertFalse(one.dropped());assertEquals("minecraft:gray_stained_glass_pane",one.inventory().slot(0).itemId());
        List<Stack> full=new ArrayList<>(java.util.Collections.nCopies(36,new Stack("minecraft:stone",1,"")));InsertOutcome drop=PubbInventory.of(full).insert(new Stack("minecraft:gray_stained_glass_pane",1,""));assertEquals(-1,drop.placedSlot());assertTrue(drop.dropped());assertEquals("minecraft:stone",drop.inventory().slot(0).itemId());
    }
    @Test void emptyCorruptionAndDefensiveCopyAndValidation(){
        CorruptOutcome o=PubbInventory.empty().corrupt(fixed(0,true));assertNull(o.replacement());assertEquals(-1,o.sourceSlot());assertFalse(o.dropped());
        List<Stack> s=slots();PubbInventory inv=PubbInventory.of(s);s.set(0,new Stack("bad",1,""));assertNull(inv.slot(0));
        assertThrows(IllegalArgumentException.class,()->new Stack("",1,""));assertThrows(IllegalArgumentException.class,()->new Stack("minecraft:stone",0,""));assertThrows(IllegalArgumentException.class,()->PubbInventory.of(new ArrayList<>()));
    }
}