package io.github.shir0tak1na.rims.games.pubb.items;
import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.*;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.*;

class PubbInterferenceRulesTest {
    static Random fixed(int start,boolean bit){return new Random(){public int nextInt(int bound){return Math.floorMod(start,bound);}public boolean nextBoolean(){return bit;}};}
    @Test void pollutionSwordDropsPaneOnlyWhenFull(){AttackResult ok=PubbInterferenceRules.onHit(Tool.POLLUTION_SWORD,PubbInventory.empty(),fixed(0,false));assertEquals("pollute",ok.effect());assertTrue(ok.drops().isEmpty());assertEquals(PubbInterferenceTools.POLLUTION_PANE,ok.inventory().slot(0).itemId());List<Stack> full=new ArrayList<>(Collections.nCopies(36,new Stack("minecraft:stone",1,"")));AttackResult drop=PubbInterferenceRules.onHit(Tool.POLLUTION_SWORD,PubbInventory.of(full),fixed(0,false));assertEquals(1,drop.drops().size());assertEquals(PubbInterferenceTools.POLLUTION_PANE,drop.drops().get(0).itemId());}
    @Test void erosionSwordRemovesExactlyOneAndReportsEmptyNoop(){List<Stack> s=new ArrayList<>(Collections.nCopies(36,null));s.set(5,new Stack("minecraft:arrow",3,"{a:1}"));AttackResult r=PubbInterferenceRules.onHit(Tool.EROSION_SWORD,PubbInventory.of(s),fixed(0,false));assertEquals("erode",r.effect());assertEquals(2,r.inventory().slot(5).count());assertTrue(r.drops().isEmpty());AttackResult empty=PubbInterferenceRules.onHit(Tool.EROSION_SWORD,PubbInventory.empty(),fixed(0,false));assertEquals("noop_empty",empty.effect());}
    @Test void tidyMasterAndCorruptionReportExpectedOutcome(){List<Stack> s=new ArrayList<>(Collections.nCopies(36,null));s.set(0,new Stack("minecraft:apple",1,""));s.set(35,new Stack("minecraft:bread",2,"{x:1}"));AttackResult tidy=PubbInterferenceRules.onHit(Tool.TIDY_MASTER,PubbInventory.of(s),new Random(1));assertEquals("tidy_master",tidy.effect());assertEquals(3,java.util.stream.IntStream.range(0,36).mapToObj(tidy.inventory()::slot).filter(x->x!=null).mapToInt(Stack::count).sum());AttackResult corrupt=PubbInterferenceRules.onHit(Tool.CORRUPTION_SWORD,PubbInventory.of(s),fixed(0,true));assertEquals("corrupt",corrupt.effect());assertTrue(corrupt.drops().isEmpty());Stack replaced=java.util.stream.IntStream.range(0,36).mapToObj(corrupt.inventory()::slot).filter(x->x!=null&&(x.itemId().equals(PubbInventory.SOUL_SAND)||x.itemId().equals(PubbInventory.SOUL_SOIL))).findFirst().orElseThrow();assertEquals(PubbInventory.SOUL_SOIL,replaced.itemId());}
}