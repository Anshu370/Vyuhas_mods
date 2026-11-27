package dev.vyuha.warfare.engine;
import java.util.*;
public final class SlotAllocator {
    public record Assignment<T>(T unit, FormationSlot slot) {}
    public record Plan<T>(List<Assignment<T>> assignments,List<T> surplus) {}
    public static <T> Plan<T> allocate(Map<TroopType,List<T>> groups,List<FormationSlot> slots){
        List<Assignment<T>> assigned=new ArrayList<>(); List<T> surplus=new ArrayList<>();
        for(TroopType t:TroopType.values()){
            List<T> units=groups.getOrDefault(t,List.of());
            List<FormationSlot> own=slots.stream().filter(s->s.type()==t).toList();
            int count=Math.min(units.size(),own.size());
            for(int i=0;i<count;i++) assigned.add(new Assignment<>(units.get(i),own.get(i)));
            surplus.addAll(units.subList(count,units.size()));
        }
        return new Plan<>(List.copyOf(assigned),List.copyOf(surplus));
    }
}
