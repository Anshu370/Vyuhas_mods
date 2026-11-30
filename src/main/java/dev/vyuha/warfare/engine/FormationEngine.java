package dev.vyuha.warfare.engine;
import dev.vyuha.warfare.compatibility.RecruitsAdapter;
import dev.vyuha.warfare.formations.Formation;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import dev.vyuha.warfare.engine.deployment.*;
public final class FormationEngine {
    private record State(String dimension,List<UUID> ids){}
    private static final Map<UUID,State> ACTIVE=new HashMap<>();
    private record Frame(Vec3 anchor,Vec3 forward,Vec3 right){Vec3 world(FormationSlot s){return anchor.add(right.scale(s.lateral())).subtract(forward.scale(s.depth()));}}
    private static Frame frame(ServerPlayer p,boolean linePreview){
        Vec3 look=p.getLookAngle(), f=new Vec3(look.x,0,look.z);if(f.lengthSqr()<0.0001)f=new Vec3(0,0,1);else f=f.normalize();
        return new Frame(linePreview?p.position().add(0,1,0):p.position().add(f.scale(5)),f,new Vec3(f.z,0,-f.x));
    }
    private static Vec3 safe(ServerLevel l,Vec3 pos){
        int x=(int)Math.floor(pos.x),z=(int)Math.floor(pos.z);
        if(!l.hasChunkAt(new BlockPos(x,l.getMinBuildHeight(),z)))return null;
        int y=l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
        if(y<l.getMinBuildHeight()||y>=l.getMaxBuildHeight()-2)return null;
        BlockPos b=new BlockPos(x,y,z);
        if(!l.getBlockState(b).getCollisionShape(l,b).isEmpty()||!l.getBlockState(b.above()).getCollisionShape(l,b.above()).isEmpty()||!l.getBlockState(b.below()).blocksMotion())return null;
        return new Vec3(x+.5,y,z+.5);
    }
    private static List<FormationSlot> lineSlots(int n){List<FormationSlot> s=new ArrayList<>();for(int i=0;i<n;i++)s.add(new FormationSlot(null,(i-(n-1)/2.0)*1.75,0));return s;}
    public static int previewLine(ServerPlayer p,int n,CommandSourceStack src){Frame f=frame(p,true);for(FormationSlot s:lineSlots(n)){Vec3 v=f.world(s);p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y,v.z,1,.08,.08,.08,0);}src.sendSuccess(()->Component.literal("Line preview: "+n+" slots"),false);return n;}
    public static int preview(ServerPlayer p,Formation form,CommandSourceStack src){Frame f=frame(p,false);int valid=0;for(FormationSlot s:form.slots()){Vec3 v=safe(p.serverLevel(),f.world(s));if(v==null)continue;valid++;p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,v.x,v.y+.7,v.z,2,.08,.08,.08,0);}final int n=valid;src.sendSuccess(()->Component.literal(form.displayName()+" preview: "+n+"/"+form.slots().size()+" safe slots"),false);return n;}
    public static int deploy(ServerPlayer p,int radius,Formation form,boolean full,CommandSourceStack src){
        if(DeploymentManager.active(p)){src.sendFailure(Component.literal("Deployment active; cancel first."));return 0;}
        List<Mob> units=TroopDetector.detect(p,radius);if(units.isEmpty()){src.sendFailure(Component.literal("No commandable recruits within "+radius+" blocks."));return 0;}
        Frame f=frame(p,false);List<SlotAllocator.Assignment<Mob>> assignments=new ArrayList<>();int reserveStart;
        if(form==null){List<FormationSlot> slots=lineSlots(units.size());for(int i=0;i<units.size();i++)assignments.add(new SlotAllocator.Assignment<>(units.get(i),slots.get(i)));reserveStart=assignments.size();}
        else{
            Map<TroopType,List<Mob>> groups=TroopDetector.group(units);
            if(full){List<String> missing=new ArrayList<>();for(var e:form.requirements().entrySet()){int n=groups.get(e.getKey()).size();if(n<e.getValue())missing.add(e.getKey()+" "+n+"/"+e.getValue());}if(!missing.isEmpty()){src.sendFailure(Component.literal("Missing: "+String.join(", ",missing)));return 0;}
                for(FormationSlot s:form.slots())if(safe(p.serverLevel(),f.world(s))==null){src.sendFailure(Component.literal("Unsafe formation ground; deployment cancelled."));return 0;}}
            var plan=SlotAllocator.allocate(groups,form.slots());assignments.addAll(plan.assignments());reserveStart=assignments.size();List<FormationSlot> reserve=ReserveManager.slots(plan.surplus().size(),form.footprint());for(int i=0;i<reserve.size();i++)assignments.add(new SlotAllocator.Assignment<>(plan.surplus().get(i),reserve.get(i)));
        }
        List<UUID> ids=new ArrayList<>();int reserves=0;for(int i=0;i<assignments.size();i++){var a=assignments.get(i);Vec3 target=safe(p.serverLevel(),f.world(a.slot()));if(target!=null&&RecruitsAdapter.assign(a.unit(),p,target,i)){ids.add(a.unit().getUUID());if(i>=reserveStart)reserves++;p.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER,target.x,target.y+.7,target.z,1,.05,.05,.05,0);}}
        DeploymentManager.forget(p);
        ACTIVE.put(p.getUUID(),new State(p.serverLevel().dimension().location().toString(),ids));final int r=reserves;src.sendSuccess(()->Component.literal((form==null?"Battle line":form.displayName())+": assigned "+ids.size()+"/"+units.size()+"; reserve "+r+"; skipped "+(units.size()-ids.size())),false);return ids.size();
    }
    public static int sequential(ServerPlayer p,int radius,Formation form,boolean full,CommandSourceStack src){
        if(DeploymentManager.active(p)){src.sendFailure(Component.literal("Deployment active; cancel first."));return 0;}
        List<Mob> units=TroopDetector.detect(p,radius);
        if(units.isEmpty()){src.sendFailure(Component.literal("No commandable recruits."));return 0;}
        var groups=TroopDetector.group(units);
        Set<UUID> ids=new LinkedHashSet<>();for(Mob m:units)ids.add(m.getUUID());
        var reuse=form==null?null:DeploymentManager.reusable(p,ids);
        final Frame f=reuse==null?new Frame(p.position(),frame(p,false).forward(),frame(p,false).right().scale(-1)):new Frame(reuse.anchor(),reuse.forward(),reuse.right());
        final Frame battlefield=form==null?f:new Frame(f.anchor().add(f.forward().scale(form.footprint()/2.0+8)),f.forward(),f.right());
        int footprint=form==null?0:form.footprint();
        if(form!=null&&full){
            List<String> missing=new ArrayList<>();
            for(var e:form.requirements().entrySet())if(groups.get(e.getKey()).size()<e.getValue())missing.add(e.getKey()+" "+groups.get(e.getKey()).size()+"/"+e.getValue());
            if(!missing.isEmpty()){src.sendFailure(Component.literal("Missing: "+String.join(", ",missing)));return 0;}
        }
        List<DeploymentManager.Phase> phases=new ArrayList<>();
        int firstPhase=0;
        try {
            // Validate all staging and final targets before sending any orders.
            var staging=RegimentAssembler.plan(groups,footprint);
            Set<Vec3> used=new HashSet<>(); List<DeploymentManager.Order> assembly=new ArrayList<>();
            {
            for(var a:staging)assembly.add(order(p,battlefield,a,assembly.size(),used));
            for(TroopType type:RegimentAssembler.order()){
                List<DeploymentManager.Order> regiment=assembly.stream().filter(o->o.type()==type)
                    .sorted(Comparator.comparingDouble((DeploymentManager.Order o)->o.target().subtract(f.anchor()).dot(f.forward())).reversed()).toList();
                // Farthest rear rows first (depth increases opposite forward).
                List<DeploymentManager.Order> ordered=new ArrayList<>(regiment); Collections.reverse(ordered);
                if(!ordered.isEmpty())phases.add(new DeploymentManager.Phase("Assembling "+type,ordered));
            }
            }
            if(form!=null){
                var plan=SlotAllocator.allocate(groups,form.slots().stream().sorted(Comparator.comparingInt(form::deploymentPhase)).toList());
                var reserve=ReserveManager.slots(plan.surplus().size(),footprint);
                double rear=staging.stream().mapToDouble(a->-a.slot().depth()).max().orElse(footprint/2.0);
                double reserveShift=Math.max(0,rear+8-(footprint/2.0+6));
                reserve=reserve.stream().map(a->new FormationSlot(a.type(),a.lateral(),-a.depth()-reserveShift)).toList();
                if(full)for(var slot:form.slots())if(safe(p.serverLevel(),battlefield.world(slot))==null)throw new IllegalArgumentException("unsafe full formation slot");
                used.clear(); int i=0;
                for(var group:LayerScheduler.schedule(form,plan.assignments())){
                    List<DeploymentManager.Order> layerOrders=new ArrayList<>();
                    for(var a:group.assignments())layerOrders.add(order(p,battlefield,a,i++,used));
                    phases.add(new DeploymentManager.Phase("Layer "+group.layer()+" ("+group.type()+")",List.copyOf(layerOrders)));
                }
                List<DeploymentManager.Order> extra=new ArrayList<>();
                for(int j=0;j<reserve.size();j++)extra.add(order(p,battlefield,new SlotAllocator.Assignment<>(plan.surplus().get(j),reserve.get(j)),i++,used));
                if(!extra.isEmpty())phases.add(new DeploymentManager.Phase("Rear reserve",extra));
            }
        }catch(IllegalArgumentException e){src.sendFailure(Component.literal("Deployment cancelled before movement: "+e.getMessage()));return 0;}
        if(reuse!=null)src.sendSuccess(()->Component.literal("Reusing assembly anchor; repositioning roster into three-sided staging."),false);
        ACTIVE.put(p.getUUID(),new State(p.serverLevel().dimension().location().toString(),new ArrayList<>(ids)));
        DeploymentManager.start(p,phases,ids,f.anchor(),f.forward(),f.right(),firstPhase,full);return units.size();
    }
    private static DeploymentManager.Order order(ServerPlayer p,Frame f,SlotAllocator.Assignment<Mob> a,int index,Set<Vec3> used){
        Vec3 target=safe(p.serverLevel(),f.world(a.slot()));
        if(target==null)throw new IllegalArgumentException("unsafe or unloaded target near "+f.world(a.slot()));
        if(!used.add(target))throw new IllegalArgumentException("duplicate snapped target "+target+"; try a different facing");
        return new DeploymentManager.Order(a.unit().getUUID(),RecruitsAdapter.classify(a.unit()),target,index);
    }
    public static void clearTracking(){ACTIVE.clear();}
    public static int release(ServerPlayer p,CommandSourceStack src){DeploymentManager.cancel(p);State state=ACTIVE.get(p.getUUID());if(state==null||!state.dimension.equals(p.serverLevel().dimension().location().toString())){src.sendFailure(Component.literal("No tracked formation in this dimension."));return 0;}int n=0;List<UUID> remaining=new ArrayList<>();for(UUID id:state.ids){Entity e=p.serverLevel().getEntity(id);if(e instanceof Mob m&&RecruitsAdapter.isRecruit(m)&&RecruitsAdapter.release(m,p))n++;else remaining.add(id);}if(remaining.isEmpty())ACTIVE.remove(p.getUUID());else ACTIVE.put(p.getUUID(),new State(state.dimension,remaining));final int count=n;src.sendSuccess(()->Component.literal("Released "+count+" recruits; unresolved "+remaining.size()),false);return n;}
}
