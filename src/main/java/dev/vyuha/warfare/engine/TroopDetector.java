package dev.vyuha.warfare.engine;
import dev.vyuha.warfare.compatibility.RecruitsAdapter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import java.util.*;
public final class TroopDetector {
    public static List<Mob> detect(ServerPlayer p,int radius){
        List<Mob> out=new ArrayList<>(p.serverLevel().getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(radius),m->m.isAlive()&&RecruitsAdapter.isRecruit(m)&&RecruitsAdapter.canCommand(m,p)));
        out.sort(Comparator.comparingDouble((Mob m)->m.distanceToSqr(p)).thenComparing(Mob::getUUID));return out;
    }
    public static Map<TroopType,List<Mob>> group(List<Mob> units){
        Map<TroopType,List<Mob>> out=new EnumMap<>(TroopType.class);for(TroopType t:TroopType.values())out.put(t,new ArrayList<>());
        for(Mob m:units)out.get(RecruitsAdapter.classify(m)).add(m);return out;
    }
}
