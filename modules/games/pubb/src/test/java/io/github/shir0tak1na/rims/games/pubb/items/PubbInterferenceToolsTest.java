package io.github.shir0tak1na.rims.games.pubb.items;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.*;
class PubbInterferenceToolsTest {
    static List<Stack> sample(){List<Stack> s=new ArrayList<>(Collections.nCopies(36,null));for(int i=0;i<36;i++)s.set(i,new Stack("minecraft:item_"+i,i+1,"{slot:"+i+"}"));return s;}
    @Test void pollutionInsertsPaneOrDropsWhenFull(){InsertOutcome ok=PubbInterferenceTools.pollute(PubbInventory.empty());assertFalse(ok.dropped());assertEquals(0,ok.placedSlot());assertEquals(PubbInterferenceTools.POLLUTION_PANE,ok.inventory().slot(0).itemId());assertEquals(1,ok.inventory().slot(0).count());List<Stack> full=new ArrayList<>(Collections.nCopies(36,new Stack("minecraft:stone",1,"")));InsertOutcome drop=PubbInterferenceTools.pollute(PubbInventory.of(full));assertTrue(drop.dropped());assertEquals(-1,drop.placedSlot());assertEquals("minecraft:stone",drop.inventory().slot(0).itemId());}
    @Test void tidyMasterIsPermutationOfAll36StacksPreservingComponents(){PubbInventory before=PubbInventory.of(sample());PubbInventory after=PubbInterferenceTools.tidyMaster(before,new Random(20261231));Map<String,Stack> b=new TreeMap<>(),a=new TreeMap<>();for(int i=0;i<36;i++){b.put(stable(before.slot(i)),before.slot(i));a.put(stable(after.slot(i)),after.slot(i));}assertEquals(b,a);assertEquals(36,a.size());assertNotEquals(stable(before.slot(0)),stable(after.slot(0)));}
    @Test void tidyMasterHandlesEmptySlotsAndHasNoLostStack(){List<Stack> s=new ArrayList<>(Collections.nCopies(36,null));s.set(3,new Stack("minecraft:diamond",2,"{x:1}"));s.set(35,new Stack("minecraft:apple",5,""));PubbInventory after=PubbInterferenceTools.tidyMaster(PubbInventory.of(s),new Random(7));int non=0;for(int i=0;i<36;i++)if(!after.isEmpty(i)){non++;assertNotNull(after.slot(i));}assertEquals(2,non);assertTrue(java.util.stream.IntStream.range(0,36).mapToObj(after::slot).filter(java.util.Objects::nonNull).anyMatch(x->x.equals(new Stack("minecraft:diamond",2,"{x:1}"))));}
    static String stable(Stack s){return s.itemId()+"|"+s.count()+"|"+s.components();}
}
