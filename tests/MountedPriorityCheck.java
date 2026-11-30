import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class MountedPriorityCheck {
 public static void main(String[] args) {
  if(!RegimentAssembler.order().equals(List.of(TroopType.NOMAD,TroopType.HORSEMAN,TroopType.SHIELDMAN,TroopType.RECRUIT,TroopType.BOWMAN,TroopType.CROSSBOWMAN))) throw new AssertionError("order");
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class); int id=0;
  for(var e:new VajraFormation().requirements().entrySet()){var g=new ArrayList<Integer>();for(int i=0;i<e.getValue();i++)g.add(id++);groups.put(e.getKey(),g);}
  for(int footprint:new int[]{0,72}) {
   var slots=RegimentAssembler.plan(groups,footprint).stream().map(a->a.slot()).toList();
   double backMounted=slots.stream().filter(s->RegimentAssembler.mounted(s.type())).mapToDouble(FormationSlot::depth).max().orElseThrow();
   double frontInfantry=slots.stream().filter(s->!RegimentAssembler.mounted(s.type())).mapToDouble(FormationSlot::depth).min().orElseThrow();
   if(frontInfantry-backMounted<8)throw new AssertionError("mounted front clearance");
   double leftMax=slots.stream().filter(s->List.of(TroopType.NOMAD,TroopType.SHIELDMAN,TroopType.BOWMAN).contains(s.type())).mapToDouble(FormationSlot::lateral).max().orElseThrow();
   double rightMin=slots.stream().filter(s->List.of(TroopType.HORSEMAN,TroopType.RECRUIT,TroopType.CROSSBOWMAN).contains(s.type())).mapToDouble(FormationSlot::lateral).min().orElseThrow();
   if(rightMin-leftMax<8)throw new AssertionError("central corridor");
  }
  if(RegimentAssembler.plan(Map.of(TroopType.NOMAD,List.of(1)),0).size()!=1)throw new AssertionError("partial roster");
  System.out.println("PASS: mounted-first order, mounted front row, central corridor, compact and formation staging, partial roster.");
 }
}
