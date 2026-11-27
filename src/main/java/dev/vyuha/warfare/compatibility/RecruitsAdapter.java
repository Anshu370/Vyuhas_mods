package dev.vyuha.warfare.compatibility;
import dev.vyuha.warfare.engine.TroopType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.ShieldItem;
import java.lang.reflect.*;
import java.util.*;
import com.mojang.logging.LogUtils;
public final class RecruitsAdapter {
    public static boolean isRecruit(Mob m){return "recruits".equals(BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace());}
    public static TroopType classify(Mob m){
        String id=BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath().toLowerCase(Locale.ROOT);
        String eq=(m.getMainHandItem().getItem()+" "+m.getOffhandItem().getItem()).toLowerCase(Locale.ROOT);
        if(id.contains("nomad")) return TroopType.NOMAD;
        if(id.contains("horseman")||id.contains("cavalry")||id.contains("mounted")) return TroopType.HORSEMAN;
        if(id.contains("crossbow")||eq.contains("crossbow")) return TroopType.CROSSBOWMAN;
        if(id.contains("bowman")||id.contains("archer")||eq.contains("bow")) return TroopType.BOWMAN;
        if(id.contains("shieldman")||id.contains("shield")||m.getOffhandItem().getItem() instanceof ShieldItem) return TroopType.SHIELDMAN;
        return TroopType.RECRUIT;
    }
    public static boolean canCommand(Mob m,ServerPlayer p){
        try {
            Method eligible=find(m,"isEffectedByCommand",UUID.class);
            if(eligible!=null) return Boolean.TRUE.equals(eligible.invoke(m,p.getUUID()));
            Method owner=find(m,"getOwnerUUID"),owned=find(m,"isOwned"),listen=find(m,"getListen");
            return owner!=null&&owned!=null&&Boolean.TRUE.equals(owned.invoke(m))&&p.getUUID().equals(owner.invoke(m))&&(listen==null||Boolean.TRUE.equals(listen.invoke(m)));
        } catch(ReflectiveOperationException e){return false;}
    }
    public static boolean assign(Mob m,ServerPlayer p,Vec3 target,int index){
        try {
            if(!canCommand(m,p)) return false;
            Method rest=find(m,"setShouldRest",boolean.class); if(rest!=null) try{rest.invoke(m,false);}catch(ReflectiveOperationException ignored){}
            required(m,"setHoldPos",Vec3.class,target); required(m,"setFollowState",int.class,3);
            field(m,"formationPos",index);field(m,"isInFormation",true);field(m,"holdFormation",true);field(m,"ownerRot",p.getYRot());
            m.getNavigation().stop(); return true;
        }catch(ReflectiveOperationException e){LogUtils.getLogger().warn("Formation assignment failed: {}",e.toString());return false;}
    }
    public static boolean release(Mob m,ServerPlayer p){
        try{if(!canCommand(m,p))return false;required(m,"setFollowState",int.class,2);field(m,"isInFormation",false);field(m,"holdFormation",false);return true;}
        catch(ReflectiveOperationException e){return false;}
    }
    private static Method find(Mob m,String n,Class<?>...types){try{return m.getClass().getMethod(n,types);}catch(NoSuchMethodException e){return null;}}
    private static void required(Mob m,String n,Class<?> type,Object value)throws ReflectiveOperationException{Method method=find(m,n,type);if(method==null)throw new NoSuchMethodException(n);method.invoke(m,value);}
    private static void field(Mob m,String n,Object v){try{m.getClass().getField(n).set(m,v);}catch(ReflectiveOperationException|IllegalArgumentException ignored){}}
}
