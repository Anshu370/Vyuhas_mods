import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class DeploymentCheck {
 public static void main(String[] args){
  Formation f=new VajraFormation();
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class);
  int id=0; for(var t:TroopType.values()){var g=new ArrayList<Integer>();for(int i=0;i<f.requirements().get(t);i++)g.add(id++);groups.put(t,g);}
  var staging=RegimentAssembler.plan(groups,f.footprint());
  if(staging.size()!=284)throw new AssertionError("staging count");
  var ids=new HashSet<Integer>();
  for(var a:staging){if(!ids.add(a.unit())||!groups.get(a.slot().type()).contains(a.unit())||Math.max(Math.abs(a.slot().lateral()),Math.abs(a.slot().depth()))<44)throw new AssertionError("staging membership/bounds");
   for(var b:staging)if(!a.unit().equals(b.unit())){double d=Math.hypot(a.slot().lateral()-b.slot().lateral(),a.slot().depth()-b.slot().depth());double min=a.slot().type()==b.slot().type()?(RegimentAssembler.mounted(a.slot().type())?4:3):8;if(d<min-1e-8)throw new AssertionError("staging separation "+d);}}
  int[] count=new int[8];for(var s:f.slots())count[f.deploymentPhase(s)]++;
  if(!Arrays.equals(count,new int[]{0,12,32,40,12,64,80,44}))throw new AssertionError(Arrays.toString(count));
  var sorted=f.slots().stream().sorted(Comparator.comparingInt(f::deploymentPhase)).toList();
  groups.put(TroopType.NOMAD,List.of(1000,1001));var plan=SlotAllocator.allocate(groups,sorted);
  if(plan.assignments().stream().filter(a->a.slot().type()==TroopType.NOMAD).anyMatch(a->f.deploymentPhase(a.slot())!=1))throw new AssertionError("inner Nomads first");
  if(RegimentAssembler.plan(Map.of(),72).size()!=0)throw new AssertionError("empty");
  System.out.println("PASS: 284 staging positions, category separation, spacing, seven phase counts, partial inner Nomad priority, empty roster.");
 }
}
