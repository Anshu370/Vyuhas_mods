package dev.vyuha.warfare.commands;
import dev.vyuha.warfare.VyuhaWarfare;
import dev.vyuha.warfare.engine.*;
import dev.vyuha.warfare.engine.deployment.DeploymentManager;
import dev.vyuha.warfare.formations.*;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
@Mod.EventBusSubscriber(modid=VyuhaWarfare.MOD_ID,bus=Mod.EventBusSubscriber.Bus.FORGE)
public final class FormationCommands {
    @SubscribeEvent public static void register(RegisterCommandsEvent event){
        var root=Commands.literal("vyuha");
        root.then(Commands.literal("list").executes(c->{c.getSource().sendSuccess(()->Component.literal("line, "+String.join(", ",FormationRegistry.all().stream().map(Formation::id).toList())),false);return 1;}));
        root.then(Commands.literal("count").then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->{var groups=TroopDetector.group(TroopDetector.detect(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius")));int total=groups.values().stream().mapToInt(java.util.List::size).sum();c.getSource().sendSuccess(()->Component.literal("Total "+total+": "+String.join(", ",groups.entrySet().stream().map(e->e.getKey()+" "+e.getValue().size()).toList())),false);return total;})));
        var info=Commands.literal("info");var preview=Commands.literal("preview");var form=Commands.literal("form");var instant=Commands.literal("instant");
        preview.then(Commands.literal("line").then(Commands.argument("count",IntegerArgumentType.integer(2,40)).executes(c->FormationEngine.previewLine(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"count"),c.getSource()))));
        form.then(Commands.literal("line").then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->FormationEngine.deploy(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius"),null,false,c.getSource()))));
        for(Formation f:FormationRegistry.all()){
            info.then(Commands.literal(f.id()).executes(c->{c.getSource().sendSuccess(()->Component.literal(f.displayName()+" "+f.footprint()+"x"+f.footprint()+"; "+f.slots().size()+" slots; "+f.requirements()),false);return 1;}));
            preview.then(Commands.literal(f.id()).executes(c->FormationEngine.preview(c.getSource().getPlayerOrException(),f,c.getSource())));
            var node=Commands.literal(f.id());
            var direct=Commands.literal(f.id());
            for(String mode:new String[]{"full","partial"})direct.then(Commands.literal(mode).then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->FormationEngine.deploy(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius"),f,mode.equals("full"),c.getSource()))));
            instant.then(direct);
            node.then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->FormationEngine.sequential(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius"),f,false,c.getSource())));
            for(String mode:new String[]{"full","partial"})node.then(Commands.literal(mode).then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->FormationEngine.sequential(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius"),f,mode.equals("full"),c.getSource()))));
            form.then(node);
        }
        form.then(instant);
        root.then(Commands.literal("assemble").then(Commands.argument("radius",IntegerArgumentType.integer(4,128)).executes(c->FormationEngine.sequential(c.getSource().getPlayerOrException(),IntegerArgumentType.getInteger(c,"radius"),null,false,c.getSource()))));
        root.then(Commands.literal("status").executes(c->{var p=c.getSource().getPlayerOrException();c.getSource().sendSuccess(()->Component.literal(DeploymentManager.status(p)),false);return 1;}));
        root.then(Commands.literal("cancel").executes(c->DeploymentManager.cancel(c.getSource().getPlayerOrException())));
        root.then(info).then(preview).then(form).then(Commands.literal("release").executes(c->FormationEngine.release(c.getSource().getPlayerOrException(),c.getSource())));event.getDispatcher().register(root);
    }
}
