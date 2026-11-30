import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class MountedPriorityCheck {
 public static void main(String[] args) {
  if(!RegimentAssembler.order().equals(List.of(TroopType.NOMAD,TroopType.HORSEMAN,TroopType.SHIELDMAN,TroopType.RECRUIT,TroopType.BOWMAN,TroopType.CROSSBOWMAN))) throw new AssertionError("order");
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class); int id=0;
  for(var e:new VajraFormation().requirements().entrySet()){var g=new ArrayList<Integer>();for(int i=0;i<e.getValue();i++)g.add(id++);groups.put(e.getKey(),g);}
  var compact=RegimentAssembler.plan(groups,0).stream().map(a->a.slot()).toList();
  var sides=RegimentAssembler.plan(groups,72).stream().map(a->a.slot()).toList();
  var near=List.of(TroopType.NOMAD,TroopType.SHIELDMAN,TroopType.HORSEMAN);
  double nearFar=compact.stream().filter(s->near.contains(s.type())).mapToDouble(FormationSlot::depth).min().orElseThrow();
  double farNear=compact.stream().filter(s->!near.contains(s.type())).mapToDouble(FormationSlot::depth).max().orElseThrow();
  if(nearFar-farNear<8)throw new AssertionError("row gap");
  for(var s:sides){switch(s.type()){
    case RECRUIT,CROSSBOWMAN -> {if(s.lateral()>-44)throw new AssertionError("left");}
    case SHIELDMAN,BOWMAN -> {if(s.lateral()<44)throw new AssertionError("right");}
    case NOMAD,HORSEMAN -> {if(s.depth()>-44)throw new AssertionError("rear");}
  }}
  for(var slots:List.of(compact,sides))for(var a:slots)for(var b:slots)if(a!=b){double gap=a.type()==b.type()?(RegimentAssembler.mounted(a.type())?4:3):8;if(Math.hypot(a.lateral()-b.lateral(),a.depth()-b.depth())<gap-1e-8)throw new AssertionError("gap");}
  if(RegimentAssembler.plan(Map.of(TroopType.NOMAD,List.of(1)),0).size()!=1)throw new AssertionError("partial roster");
  System.out.println("PASS: mounted-first order, two rows and three sides, spacing, partial roster.");
 }
}
