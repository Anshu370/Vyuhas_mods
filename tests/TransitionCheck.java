import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class TransitionCheck {
 public static void main(String[] args){
  var f=new VajraFormation();
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class);
  int id=0;for(var t:TroopType.values()){var g=new ArrayList<Integer>();for(int i=0;i<f.requirements().get(t);i++)g.add(id++);groups.put(t,g);}
  var staging=RegimentAssembler.plan(groups,0);
  double nearest=staging.stream().mapToDouble(a->a.slot().depth()).min().orElseThrow();
  for(int surplus:new int[]{0,1,50,100,500}){
   var reserve=ReserveManager.slots(surplus,f.footprint());
   double shift=MovementPolicy.forwardShift(f.footprint(),reserve);
   if(surplus==0&&shift!=44)throw new AssertionError("base shift");
   for(var slot:f.slots())if(nearest-(slot.depth()-shift)<8)throw new AssertionError("formation clearance");
   for(var slot:reserve)if(nearest-(slot.depth()-shift)<8)throw new AssertionError("reserve clearance");
  }
  for(var t:TroopType.values()){
   boolean mounted=RegimentAssembler.mounted(t);
   if(MovementPolicy.tolerance(t,true,false)!=(mounted?2:1.5)||MovementPolicy.tolerance(t,false,true)!=(mounted?2.5:1.5)||MovementPolicy.tolerance(t,false,false)!=(mounted?1.5:1))throw new AssertionError("tolerance");
  }
  System.out.println("PASS: compact staging, forward battlefield and reserve clearance, role-specific movement tolerances.");
 }
}
