package dev.vyuha.warfare.engine.deployment;
import dev.vyuha.warfare.VyuhaWarfare;
import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.compatibility.RecruitsAdapter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid=VyuhaWarfare.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class DeploymentManager {
    public record Order(UUID id,TroopType type,Vec3 target,int index) {}
    public record Phase(String name,List<Order> orders) {}
    private static final Map<UUID,Session> SESSIONS=new HashMap<>();
    private static final int INTERVAL=10, TIMEOUT=2400, STUCK=100, RETRIES=3;
    private static final class Moving {
        final Order order; double best=Double.POSITIVE_INFINITY; int lastProgress,retries,stable;
        Moving(Order order,int tick){this.order=order;lastProgress=tick;}
    }
    private static final class Session {
        final ServerLevel level; final List<Phase> phases; final Set<UUID> ids;
        final List<Moving> moving=new ArrayList<>(); int phase,cursor,tick,phaseStart;
        Session(ServerLevel level,List<Phase> phases,Set<UUID> ids){this.level=level;this.phases=phases;this.ids=ids;}
    }
    public static boolean active(ServerPlayer p){return SESSIONS.containsKey(p.getUUID());}
    public static void start(ServerPlayer p,List<Phase> phases,Set<UUID> ids){
        SESSIONS.put(p.getUUID(),new Session(p.serverLevel(),List.copyOf(phases),Set.copyOf(ids)));
        message(p,"Starting "+phases.get(0).name()+" ("+phases.get(0).orders().size()+" troops)");
    }
    private static void message(ServerPlayer p,String text){p.sendSystemMessage(Component.literal("[Vyuha] "+text));}
    public static String status(ServerPlayer p){Session s=SESSIONS.get(p.getUUID());if(s==null)return "No active deployment."; Phase ph=s.phases.get(s.phase);return ph.name()+" | phase "+(s.phase+1)+"/"+s.phases.size()+" | orders issued "+s.cursor+"/"+ph.orders().size()+" | settled "+(s.cursor-s.moving.size());}
    public static int cancel(ServerPlayer p){Session s=SESSIONS.remove(p.getUUID());if(s==null)return 0;freeze(s,p);message(p,"Deployment cancelled. Use /vyuha release to clear tracked troops.");return 1;}
    private static void freeze(Session s,ServerPlayer p){for(UUID id:s.ids){if(s.level.getEntity(id) instanceof Mob m && m.isAlive() && RecruitsAdapter.canCommand(m,p)){RecruitsAdapter.assign(m,p,m.position(),0);}}}
    private static void fail(Session s,ServerPlayer p,String reason){SESSIONS.remove(p.getUUID());freeze(s,p);message(p,"Stopped: "+reason+". Use /vyuha release or redeploy.");}
    @SubscribeEvent public static void tick(TickEvent.ServerTickEvent event){
        if(event.phase!=TickEvent.Phase.END)return;
        MinecraftServer server=event.getServer();
        for(UUID id:new ArrayList<>(SESSIONS.keySet())){
            Session s=SESSIONS.get(id); if(s==null||s.level.getServer()!=server)continue;
            ServerPlayer p=server.getPlayerList().getPlayer(id);
            if(p==null){SESSIONS.remove(id);continue;}
            if(p.serverLevel()!=s.level){fail(s,p,"player changed dimension");continue;}
            if(++s.tick%INTERVAL!=0)continue;
            advance(s,p);
        }
    }
    private static void advance(Session s,ServerPlayer p){
        Phase ph=s.phases.get(s.phase);
        if(s.tick-s.phaseStart>=TIMEOUT){fail(s,p,"phase timeout: "+ph.name()+"; "+(ph.orders().size()-s.cursor+s.moving.size())+" unsettled");return;}
        for(Iterator<Moving> it=s.moving.iterator();it.hasNext();){
            Moving m=it.next();
            if(!(s.level.getEntity(m.order.id()) instanceof Mob unit)||!unit.isAlive()||!RecruitsAdapter.canCommand(unit,p)){fail(s,p,"recruit unavailable or no longer commandable: "+m.order.id());return;}
            double distance=unit.position().distanceTo(m.order.target());
            if(distance<=1){if(++m.stable>=2){it.remove();continue;}}else m.stable=0;
            if(distance<m.best-.25){m.best=distance;m.lastProgress=s.tick;}
            if(s.tick-m.lastProgress>=STUCK){
                if(m.retries>=RETRIES){fail(s,p,"recruit stuck in "+ph.name()+": "+m.order.id());return;}
                if(!RecruitsAdapter.assign(unit,p,m.order.target(),m.order.index())){fail(s,p,"native retry failed");return;}
                m.retries++;m.lastProgress=s.tick;m.best=distance;
            }
        }
        int infantry=0,mounted=0;
        while(s.cursor<ph.orders().size()){
            Order o=ph.orders().get(s.cursor); boolean horse=RegimentAssembler.mounted(o.type());
            if(horse?mounted>=4:infantry>=8)break;
            if(!(s.level.getEntity(o.id()) instanceof Mob unit)||!unit.isAlive()||!RecruitsAdapter.assign(unit,p,o.target(),o.index())){fail(s,p,"native assignment failed or recruit unavailable: "+o.id());return;}
            if(horse)mounted++;else infantry++;
            s.moving.add(new Moving(o,s.tick));s.cursor++;
        }
        if(s.cursor==ph.orders().size()&&s.moving.isEmpty()){
            message(p,ph.name()+" complete ("+ph.orders().size()+" troops settled)");
            if(++s.phase==s.phases.size()){SESSIONS.remove(p.getUUID());message(p,"Deployment complete.");return;}
            s.cursor=0;s.phaseStart=s.tick;message(p,"Starting "+s.phases.get(s.phase).name());
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){if(event.getEntity() instanceof ServerPlayer p)cancel(p);}
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){SESSIONS.clear();FormationEngine.clearTracking();}
}
