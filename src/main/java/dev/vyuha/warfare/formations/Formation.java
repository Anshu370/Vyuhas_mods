package dev.vyuha.warfare.formations;
import dev.vyuha.warfare.engine.*;
import java.util.*;
public interface Formation {
    String id();
    String displayName();
    int footprint();
    default int width(){return footprint();}
    default int length(){return footprint();}
    List<FormationSlot> slots();
    default int deploymentPhase(FormationSlot slot) { return 1; }
    default Map<TroopType,Integer> requirements() {
        Map<TroopType,Integer> counts = new EnumMap<>(TroopType.class);
        for (TroopType t: TroopType.values()) counts.put(t,0);
        for (FormationSlot s: slots()) counts.merge(s.type(),1,Integer::sum);
        return Collections.unmodifiableMap(counts);
    }
}
