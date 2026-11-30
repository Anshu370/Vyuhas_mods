import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class AchalaCheck {
 public static void main(String[] args){
  Formation f=FormationRegistry.get("achala");
  var expected=Map.of(TroopType.NOMAD,26,TroopType.CROSSBOWMAN,30,TroopType.BOWMAN,48,TroopType.RECRUIT,120,TroopType.HORSEMAN,62,TroopType.SHIELDMAN,144);
  if(f.slots().size()!=430||!f.requirements().equals(expected)||f.width()!=80||f.length()!=70)throw new AssertionError("Roster/dimensions");
  int[] counts=new int[8];Set<String> points=new HashSet<>();double min=Double.POSITIVE_INFINITY;
  for(var a:f.slots()){
   counts[f.deploymentPhase(a)]++;
   if(!points.add(a.lateral()+","+a.depth()))throw new AssertionError("Duplicate coordinate");
   if(Math.abs(a.lateral())<4&&Math.abs(a.depth())<3)throw new AssertionError("Commander space");
   for(var b:f.slots())if(a!=b)min=Math.min(min,Math.hypot(a.lateral()-b.lateral(),a.depth()-b.depth()));
   for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})if(f.slots().stream().noneMatch(b->b.type()==a.type()&&f.deploymentPhase(b)==f.deploymentPhase(a)&&Math.abs(b.lateral()-x*a.lateral())<1e-6&&Math.abs(b.depth()-z*a.depth())<1e-6))throw new AssertionError("Symmetry: "+a);
  }
  if(!Arrays.equals(counts,new int[]{0,18,32,40,70,64,94,112})||min<1.99999)throw new AssertionError("Layer counts/spacing "+Arrays.toString(counts)+" "+min);
  var groups=new EnumMap<TroopType,List<Integer>>(TroopType.class);int id=0;
  for(var t:TroopType.values()){var g=new ArrayList<Integer>();for(int i=0;i<expected.get(t);i++)g.add(id++);groups.put(t,g);}
  var sorted=f.slots().stream().sorted(Comparator.comparingInt(f::deploymentPhase)).toList();
  var full=SlotAllocator.allocate(groups,sorted);
  if(full.assignments().size()!=430)throw new AssertionError("Full allocation");
  var schedule=LayerScheduler.schedule(f,full.assignments());
  var expectedOrder=List.of("1:NOMAD","1:CROSSBOWMAN","2:CROSSBOWMAN","2:BOWMAN","3:CROSSBOWMAN","3:BOWMAN","4:NOMAD","4:RECRUIT","5:RECRUIT","6:HORSEMAN","6:SHIELDMAN","7:SHIELDMAN");
  if(!schedule.stream().map(g->g.layer()+":"+g.type()).toList().equals(expectedOrder)||schedule.stream().mapToInt(g->g.assignments().size()).sum()!=430)throw new AssertionError("Mixed layer scheduling");
  if(schedule.stream().anyMatch(g->g.assignments().stream().anyMatch(a->a.slot().type()!=g.type()||f.deploymentPhase(a.slot())!=g.layer())))throw new AssertionError("Mixed movement group");
  var vajra=new VajraFormation();
  var vajraPlan=SlotAllocator.allocate(groups,vajra.slots());
  if(LayerScheduler.schedule(vajra,vajraPlan.assignments()).size()!=7)throw new AssertionError("Vajra phases");
  // Exact comparison against the approved local coordinate file included in the source.
  try{
   var csv=java.nio.file.Files.readAllLines(java.nio.file.Path.of("blueprints/Achala_430_slots.csv"));
   if(csv.size()!=431)throw new AssertionError("CSV count");
   for(int i=1;i<csv.size();i++){
    String[] a=csv.get(i).split(",");var b=f.slots().get(i-1);
    if(Integer.parseInt(a[0])!=f.deploymentPhase(b)||!a[1].equalsIgnoreCase(b.type().name())||Double.parseDouble(a[2])!=b.lateral()||Double.parseDouble(a[3])!=b.depth())throw new AssertionError("CSV mismatch line "+(i+1));
   }
  }catch(java.io.IOException ex){throw new AssertionError(ex);}

  var stage=RegimentAssembler.plan(groups,f.footprint());
  if(stage.size()!=430||stage.stream().anyMatch(a->Math.max(Math.abs(a.slot().lateral()),Math.abs(a.slot().depth()))<48))throw new AssertionError("Staging clearance");
  groups.put(TroopType.NOMAD,List.of(900,901));var partial=SlotAllocator.allocate(groups,sorted);
  if(partial.assignments().stream().filter(a->a.slot().type()==TroopType.NOMAD).anyMatch(a->f.deploymentPhase(a.slot())!=1))throw new AssertionError("Partial priority");
  System.out.println("PASS: Achala 430 slots, seven mixed layers, symmetry, spacing, full/partial allocation and staging clearance.");
 }
}
