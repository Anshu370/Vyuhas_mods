package dev.vyuha.warfare.engine;
import dev.vyuha.warfare.formations.Formation;
import java.util.*;
/** Preserve inner-to-outer layer order; mixed layers dispatch one category at a time. */
public final class LayerScheduler {
    private LayerScheduler(){}
    private static final List<TroopType> ORDER=List.of(TroopType.NOMAD,TroopType.HORSEMAN,TroopType.CROSSBOWMAN,TroopType.BOWMAN,TroopType.RECRUIT,TroopType.SHIELDMAN);
    public record Group<T>(int layer,TroopType type,List<SlotAllocator.Assignment<T>> assignments){}
    public static <T> List<Group<T>> schedule(Formation formation,List<SlotAllocator.Assignment<T>> assignments){
        var layers=new TreeMap<Integer,Map<TroopType,List<SlotAllocator.Assignment<T>>>>();
        for(var a:assignments){
            int layer=formation.deploymentPhase(a.slot());
            layers.computeIfAbsent(layer,k->new EnumMap<>(TroopType.class)).computeIfAbsent(a.slot().type(),k->new ArrayList<>()).add(a);
        }
        var result=new ArrayList<Group<T>>();
        for(var layer:layers.entrySet())for(var type:ORDER){
            var entries=layer.getValue().get(type);
            if(entries!=null&&!entries.isEmpty())result.add(new Group<>(layer.getKey(),type,List.copyOf(entries)));
        }
        return List.copyOf(result);
    }
}
