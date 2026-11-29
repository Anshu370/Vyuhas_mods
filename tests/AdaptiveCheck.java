import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class AdaptiveCheck {
 public static void main(String[] args){
  if(AssemblyPolicy.ready(39,44)||!AssemblyPolicy.ready(40,44)||!AssemblyPolicy.ready(80,80))throw new AssertionError("threshold");
  var a=new WaypointPlanner.Point(0,0);var b=new WaypointPlanner.Point(0,20);
  if(AssemblyPolicy.routesConflict(a,List.of(new WaypointPlanner.Point(20,0)),b,List.of(new WaypointPlanner.Point(20,20)),4))throw new AssertionError("parallel routes");
  if(!AssemblyPolicy.routesConflict(a,List.of(new WaypointPlanner.Point(20,20)),b,List.of(new WaypointPlanner.Point(20,0)),4))throw new AssertionError("crossing routes");
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class);int id=0;
  for(var e:new VajraFormation().requirements().entrySet()){var g=new ArrayList<Integer>();for(int i=0;i<e.getValue();i++)g.add(id++);groups.put(e.getKey(),g);}
  var compact=RegimentAssembler.plan(groups,0);var normal=RegimentAssembler.plan(groups,72);
  if(compact.size()!=284||normal.size()!=284)throw new AssertionError("count");
  for(int i=0;i<compact.size();i++){var x=compact.get(i).slot();var y=normal.get(i).slot();if(x.lateral()!=y.lateral()||Math.abs(y.depth()-x.depth()-41)>1e-8)throw new AssertionError("compact shift");}
  System.out.println("PASS: 90% readiness, safe overlap policy, compact staging 41 blocks closer.");
 }
}
