import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class TransitionCheck {
 public static void main(String[] args){
  var f=new VajraFormation();
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class);
  int id=0;for(var t:TroopType.values()){var g=new ArrayList<Integer>();for(int i=0;i<f.requirements().get(t);i++)g.add(id++);groups.put(t,g);}
  var staging=RegimentAssembler.plan(groups,72);
  for(var a:staging)if(Math.max(Math.abs(a.slot().lateral()),Math.abs(a.slot().depth()))<44)throw new AssertionError("battlefield clearance");
  if(!MovementPolicy.arrived(1.7,0,0,2)||MovementPolicy.arrived(2.1,0,0,2)||MovementPolicy.arrived(0,3,0,2))throw new AssertionError("arrival metric");
  for(var t:TroopType.values()){
   boolean mounted=RegimentAssembler.mounted(t);
   if(MovementPolicy.tolerance(t,true,false)!=(mounted?2:1.5)||MovementPolicy.tolerance(t,false,true)!=(mounted?2.5:1.5)||MovementPolicy.tolerance(t,false,false)!=(mounted?2:1))throw new AssertionError("tolerance");
  }
  System.out.println("PASS: battlefield clearance, horizontal arrival metric, role-specific movement tolerances.");
 }
}
