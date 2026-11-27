import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.formations.*;
import java.util.*;
public class BlueprintCheck {
    public static void main(String[] args){
        Formation f=FormationRegistry.get("vajra");
        var expected=Map.of(TroopType.NOMAD,24,TroopType.HORSEMAN,44,TroopType.SHIELDMAN,80,TroopType.RECRUIT,64,TroopType.BOWMAN,40,TroopType.CROSSBOWMAN,32);
        if(!f.requirements().equals(expected)||f.slots().size()!=284)throw new AssertionError(f.requirements());
        Set<String> points=new HashSet<>();
        for(var s:f.slots()){
            if(Math.abs(s.lateral())>32||Math.abs(s.depth())>32)throw new AssertionError("Bounds");
            String key=String.format(Locale.ROOT,"%.6f,%.6f",s.lateral()+0.0,s.depth()+0.0);
            if(!points.add(key))throw new AssertionError("Duplicate "+key);
        }
        Map<TroopType,List<Integer>> groups=new EnumMap<>(TroopType.class);
        groups.put(TroopType.HORSEMAN,java.util.stream.IntStream.range(0,50).boxed().toList());
        groups.put(TroopType.NOMAD,List.of(100,101));
        var p=SlotAllocator.allocate(groups,f.slots());
        if(p.assignments().size()!=46||p.surplus().size()!=6||p.assignments().stream().filter(a->a.slot().type()==TroopType.NOMAD).count()!=2)throw new AssertionError("Allocation");
        var reserve=ReserveManager.slots(6,64);
        if(reserve.size()!=6||reserve.stream().anyMatch(s->s.depth()<=32))throw new AssertionError("Reserve");
        System.out.println("PASS: 284 unique blueprint positions, bounds, category counts, partial allocation, surplus reserve.");
    }
}
