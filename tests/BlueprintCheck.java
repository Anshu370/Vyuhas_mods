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
            if(Math.abs(s.lateral())>f.footprint()/2.0||Math.abs(s.depth())>f.footprint()/2.0)throw new AssertionError("Bounds");
            String key=String.format(Locale.ROOT,"%.6f,%.6f",s.lateral()+0.0,s.depth()+0.0);
            if(!points.add(key))throw new AssertionError("Duplicate "+key);
        }
        if(f.footprint()!=72) throw new AssertionError("Footprint");
        double minimum=Double.POSITIVE_INFINITY;
        int corners=0;
        for(var h:f.slots()) if(h.type()==TroopType.HORSEMAN){
            if(Math.abs(Math.abs(h.lateral())+Math.abs(h.depth())-35)>1e-8)throw new AssertionError("Cavalry radius");
            if(Math.abs(h.lateral())<1e-8||Math.abs(h.depth())<1e-8) corners++;
            for(var s:f.slots()) if(s.type()==TroopType.SHIELDMAN){
                if(Math.abs(Math.abs(s.lateral())+Math.abs(s.depth())-28)>1e-8)throw new AssertionError("Shield radius");
                minimum=Math.min(minimum,Math.hypot(h.lateral()-s.lateral(),h.depth()-s.depth()));
            }
        }
        if(corners!=4||minimum-Math.sqrt(2)<2)throw new AssertionError("Spacing/corners");
        System.out.printf(Locale.ROOT,"Minimum cavalry-shield distance %.3f; guaranteed snapped target distance >= %.3f blocks%n",minimum,minimum-Math.sqrt(2));
        int outerNomads=0,innerNomads=0,outerCorners=0,innerCorners=0;
        double nomadGap=Double.POSITIVE_INFINITY;
        for(var n:f.slots()) if(n.type()==TroopType.NOMAD){
            double r=Math.abs(n.lateral())+Math.abs(n.depth());
            boolean corner=Math.abs(n.lateral())<1e-8||Math.abs(n.depth())<1e-8;
            if(Math.abs(r-18.2)<1e-8){
                outerNomads++; if(corner)outerCorners++;
                for(var s:f.slots()) if(s.type()==TroopType.RECRUIT||s.type()==TroopType.BOWMAN)
                    nomadGap=Math.min(nomadGap,Math.hypot(n.lateral()-s.lateral(),n.depth()-s.depth()));
            } else if(Math.abs(r-5.6)<1e-8){innerNomads++; if(corner)innerCorners++;}
            else throw new AssertionError("Unexpected Nomad radius");
        }
        if(outerNomads!=12||innerNomads!=12||outerCorners!=4||innerCorners!=4||nomadGap<2.9)throw new AssertionError("Nomad rings");
        System.out.printf(Locale.ROOT,"Minimum outer Nomad to adjacent infantry target distance %.3f blocks before snapping%n",nomadGap);
        Map<TroopType,List<Integer>> groups=new EnumMap<>(TroopType.class);
        groups.put(TroopType.HORSEMAN,java.util.stream.IntStream.range(0,50).boxed().toList());
        groups.put(TroopType.NOMAD,List.of(100,101));
        var p=SlotAllocator.allocate(groups,f.slots());
        if(p.assignments().size()!=46||p.surplus().size()!=6||p.assignments().stream().filter(a->a.slot().type()==TroopType.NOMAD).count()!=2)throw new AssertionError("Allocation");
        var reserve=ReserveManager.slots(6,f.footprint());
        if(reserve.size()!=6||reserve.stream().anyMatch(s->s.depth()<=f.footprint()/2.0))throw new AssertionError("Reserve");
        System.out.println("PASS: 284 unique blueprint positions, bounds, category counts, partial allocation, surplus reserve.");
    }
}
