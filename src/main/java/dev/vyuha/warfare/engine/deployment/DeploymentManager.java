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
    public record AssemblySnapshot(ServerLevel level,Vec3 anchor,Vec3 forward,Vec3 right,List<Phase> phases,Set<UUID> ids) {}
    private static final Map<UUID,AssemblySnapshot> ASSEMBLED=new HashMap<>();
    public static void forget(ServerPlayer p){ASSEMBLED.remove(p.getUUID());}
    public static AssemblySnapshot reusable(ServerPlayer p,Set<UUID> ids){
        var a=ASSEMBLED.get(p.getUUID());
        if(a==null||a.level()!=p.serverLevel()||!a.ids().equals(ids))return null;
        for(Phase ph:a.phases())for(Order o:ph.orders()){
            if(!(a.level().getEntity(o.id()) instanceof Mob m)||!m.isAlive()||!RecruitsAdapter.canCommand(m,p)||RecruitsAdapter.classify(m)!=o.type()||!arrived(m,o.target(),tolerance(o.type(),true,false)))return null;
        }
        return a;
    }
    private static double tolerance(TroopType t,boolean assembly,boolean waypoint){return MovementPolicy.tolerance(t,assembly,waypoint);}

    private static Vec3 ground(Mob m){return m.getVehicle()!=null?m.getVehicle().position():m.position();}
    private static boolean arrived(Mob m,Vec3 target,double tol){Vec3 d=ground(m).subtract(target);return MovementPolicy.arrived(d.x,d.y,d.z,tol);}
    private static final int INTERVAL=10, TIMEOUT=6000, STUCK=300, RETRIES=5;
    private static final class Moving {
        final Order order; List<Vec3> route; final int phase,started; final boolean assembly; int waypoint; double best=Double.POSITIVE_INFINITY; int lastProgress,retries,stable;
        Moving(Order order,int tick,List<Vec3> route,int phase,boolean assembly){this.order=order;this.route=route;this.phase=phase;this.started=tick;this.assembly=assembly;lastProgress=tick;}
        Vec3 target(){return route.get(waypoint);}
    }
    private static final class Session {
        final ServerLevel level; final Vec3 anchor,forward,right; final List<Phase> phases; final Set<UUID> ids;
        final Set<UUID> failed=new HashSet<>(); final boolean full;
        final List<Moving> moving=new ArrayList<>(); int phase,cursor,tick,phaseStart;
        Session(ServerLevel level,List<Phase> phases,Set<UUID> ids,Vec3 anchor,Vec3 forward,Vec3 right,boolean full){this.full=full;this.level=level;this.phases=phases;this.ids=ids;this.anchor=anchor;this.forward=forward;this.right=right;}
    }
    public static boolean active(ServerPlayer p){return SESSIONS.containsKey(p.getUUID());}
    public static void start(ServerPlayer p,List<Phase> phases,Set<UUID> ids,Vec3 anchor,Vec3 forward,Vec3 right,int firstPhase,boolean full){
        Session session=new Session(p.serverLevel(),List.copyOf(phases),Set.copyOf(ids),anchor,forward,right,full);
        forget(p);
        session.phase=firstPhase;
        if(firstPhase==0)freeze(session,p);
        SESSIONS.put(p.getUUID(),session);
        message(p,"Starting "+phases.get(firstPhase).name()+" ("+phases.get(firstPhase).orders().size()+" troops)");
    }
    private static void message(ServerPlayer p,String text){p.sendSystemMessage(Component.literal("[Vyuha] "+text));}
    public static String status(ServerPlayer p){Session s=SESSIONS.get(p.getUUID());if(s==null)return ASSEMBLED.containsKey(p.getUUID())?"Assembly complete; saved regiments will be revalidated on formation command.":"No active deployment."; Phase ph=s.phases.get(s.phase);long current=s.moving.stream().filter(m->m.phase==s.phase).count();return ph.name()+" | phase "+(s.phase+1)+"/"+s.phases.size()+" | orders issued "+s.cursor+"/"+ph.orders().size()+" | settled "+(s.cursor-current-ph.orders().stream().filter(o->s.failed.contains(o.id())).count())+" | failed "+s.failed.size()+" | earlier travellers "+(s.moving.size()-current);}
    public static int cancel(ServerPlayer p){forget(p);Session s=SESSIONS.remove(p.getUUID());if(s==null)return 0;freeze(s,p);message(p,"Deployment cancelled. Use /vyuha release to clear tracked troops.");return 1;}
    private static void freeze(Session s,ServerPlayer p){for(UUID id:s.ids){if(s.level.getEntity(id) instanceof Mob m && m.isAlive() && RecruitsAdapter.canCommand(m,p)){RecruitsAdapter.assign(m,p,ground(m),0);}}}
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
            if(s.tick-m.started>=TIMEOUT){fail(s,p,"travel timeout: "+m.order.id());return;}
            Vec3 delta=ground(unit).subtract(m.target());
            double distance=Math.hypot(delta.x,delta.z);
            double tolerance=tolerance(m.order.type(),m.assembly,m.waypoint<m.route.size()-1);
            if(arrived(unit,m.target(),tolerance)){if(++m.stable>=2){
                if(m.waypoint+1==m.route.size()){it.remove();continue;}
                m.waypoint++;m.stable=0;m.best=Double.POSITIVE_INFINITY;m.lastProgress=s.tick;m.retries=0;
                if(!RecruitsAdapter.assign(unit,p,m.target(),m.order.index())){fail(s,p,"waypoint assignment failed");return;}continue;
            }}else m.stable=0;
            if(distance<m.best-.25){m.best=distance;m.lastProgress=s.tick;}
            if(s.tick-m.lastProgress>=STUCK){
                if(m.retries>=RETRIES){if(!s.full&&!m.assembly&&s.phases.get(m.phase).name().startsWith("Layer")){s.failed.add(m.order.id());RecruitsAdapter.assign(unit,p,ground(unit),m.order.index());message(p,"Unsettled "+m.order.type()+" "+m.order.id()+"; slot left incomplete");it.remove();continue;}fail(s,p,"recruit stuck in "+s.phases.get(m.phase).name()+": "+m.order.type()+" "+m.order.id()+"; waypoint "+(m.waypoint+1)+"/"+m.route.size()+"; distance "+String.format(Locale.ROOT,"%.1f",distance)+"; vertical difference "+String.format(Locale.ROOT,"%.1f",delta.y)+"; target "+m.target());return;}
                try{m.route=route(s,unit,m.order,m.phase);m.waypoint=0;m.stable=0;}catch(IllegalArgumentException ex){fail(s,p,"retry route: "+ex.getMessage());return;}
                if(!RecruitsAdapter.assign(unit,p,m.target(),m.order.index())){fail(s,p,"native retry failed");return;}
                m.retries++;m.lastProgress=s.tick;m.best=Double.POSITIVE_INFINITY;
            }
        }
        boolean assembly=ph.name().startsWith("Assembling");
        // Plan all routes before issuing any orders. A previous regiment may still have
        // stragglers, but only launch a new regiment if its planned routes are clear.
        if(s.cursor==0){
            if(!assembly&&!s.moving.isEmpty())return;
            List<Moving> planned=new ArrayList<>();
            for(Order o:ph.orders()){
                if(!(s.level.getEntity(o.id()) instanceof Mob unit)||!unit.isAlive()||!RecruitsAdapter.canCommand(unit,p)){fail(s,p,"recruit unavailable: "+o.id());return;}
                List<Vec3> path;
                try{path=route(s,unit,o,s.phase);}catch(IllegalArgumentException ex){fail(s,p,ex.getMessage());return;}
                Moving next=new Moving(o,s.tick,path,s.phase,assembly);
                if(assembly&&conflicts(s,ground(unit),path))return;
                planned.add(next);
            }
            for(Moving m:planned){
                Mob unit=(Mob)s.level.getEntity(m.order.id());
                if(!RecruitsAdapter.assign(unit,p,m.target(),m.order.index())){fail(s,p,"native assignment failed: "+m.order.id());return;}
                s.moving.add(m);s.cursor++;
            }
        }
        long current=s.moving.stream().filter(m->m.phase==s.phase).count();
        int settled=ph.orders().size()-(int)current-(int)ph.orders().stream().filter(o->s.failed.contains(o.id())).count();
        boolean nextAssembly=s.phase+1<s.phases.size()&&s.phases.get(s.phase+1).name().startsWith("Assembling");
        // Only assembly phases can overlap. The final assembly and all layers
        // require actual arrival of every outstanding traveller.
        boolean advance=assembly&&nextAssembly?AssemblyPolicy.ready(settled,ph.orders().size()):s.moving.isEmpty();
        if(advance){
            message(p,ph.name()+": "+settled+"/"+ph.orders().size()+" settled; "+s.moving.size()+" total still travelling");
            if(++s.phase==s.phases.size()){SESSIONS.remove(p.getUUID());
                if(s.phases.stream().allMatch(q->q.name().startsWith("Assembling")))ASSEMBLED.put(p.getUUID(),new AssemblySnapshot(s.level,s.anchor,s.forward,s.right,s.phases,s.ids));
                message(p,s.failed.isEmpty()?"Deployment complete.":"Deployment incomplete: "+s.failed.size()+" troops did not reach their assigned slots.");return;}
            s.cursor=0;s.phaseStart=s.tick;message(p,"Starting "+s.phases.get(s.phase).name());
        }
    }
    private static boolean conflicts(Session s,Vec3 start,List<Vec3> path){
        for(Moving m:s.moving){
            if(!(s.level.getEntity(m.order.id()) instanceof Mob unit))return true;
            var a=local(s,start);var b=local(s,ground(unit));
            List<WaypointPlanner.Point> next=path.stream().map(v->local(s,v)).toList();
            List<WaypointPlanner.Point> remaining=m.route.subList(m.waypoint,m.route.size()).stream().map(v->local(s,v)).toList();
            if(AssemblyPolicy.routesConflict(a,next,b,remaining,4.0))return true;
        }
        return false;
    }
    private static WaypointPlanner.Point local(Session s,Vec3 v){Vec3 d=v.subtract(s.anchor);return new WaypointPlanner.Point(d.dot(s.right),-d.dot(s.forward));}
    private static List<Vec3> route(Session s,Mob unit,Order order,int orderPhase){
        List<WaypointPlanner.Zone> zones=new ArrayList<>();
        // Only staging rectangles with troops still waiting there are obstacles.
        Set<UUID> departed=new HashSet<>();
        for(int i=0;i<=s.phase;i++)if(!s.phases.get(i).name().startsWith("Assembling"))for(Order o:s.phases.get(i).orders())departed.add(o.id());
        for(int i=0;i<s.phase;i++){
            Phase phase=s.phases.get(i);if(!phase.name().startsWith("Assembling")||phase.orders().isEmpty()||(s.phases.get(orderPhase).name().startsWith("Assembling")&&phase.orders().get(0).type()==order.type()))continue;
            double minX=Double.POSITIVE_INFINITY,minZ=minX,maxX=Double.NEGATIVE_INFINITY,maxZ=maxX;
            for(Order o:phase.orders())if(!departed.contains(o.id())){var q=local(s,o.target());minX=Math.min(minX,q.x());maxX=Math.max(maxX,q.x());minZ=Math.min(minZ,q.z());maxZ=Math.max(maxZ,q.z());}
            double padding=s.phases.get(orderPhase).name().startsWith("Assembling")?2:(RegimentAssembler.mounted(order.type())?3.5:2.5);
            if(Double.isFinite(minX))zones.add(new WaypointPlanner.Zone(minX-padding,minZ-padding,maxX+padding,maxZ+padding));
        }
        var path=WaypointPlanner.route(local(s,ground(unit)),local(s,order.target()),zones);List<Vec3> result=new ArrayList<>();
        for(int i=0;i<path.size()-1;i++){
            var q=path.get(i);Vec3 v=s.anchor.add(s.right.scale(q.x())).subtract(s.forward.scale(q.z()));
            int x=(int)Math.floor(v.x),z=(int)Math.floor(v.z);var b=new net.minecraft.core.BlockPos(x,s.level.getMinBuildHeight(),z);
            if(!s.level.hasChunkAt(b))throw new IllegalArgumentException("unloaded corridor waypoint");
            int y=s.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);b=new net.minecraft.core.BlockPos(x,y,z);
            if(y<s.level.getMinBuildHeight()||y>=s.level.getMaxBuildHeight()-2||!s.level.getBlockState(b).getCollisionShape(s.level,b).isEmpty()||!s.level.getBlockState(b.above()).getCollisionShape(s.level,b.above()).isEmpty()||!s.level.getBlockState(b.below()).blocksMotion())throw new IllegalArgumentException("unsafe corridor waypoint");
            result.add(new Vec3(v.x,y,v.z));
        }
        result.add(order.target());return result;
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){if(event.getEntity() instanceof ServerPlayer p)cancel(p);}
    @SubscribeEvent public static void stopped(ServerStoppedEvent event){SESSIONS.clear();ASSEMBLED.clear();FormationEngine.clearTracking();}
}
