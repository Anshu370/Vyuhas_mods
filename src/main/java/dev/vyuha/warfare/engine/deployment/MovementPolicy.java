package dev.vyuha.warfare.engine.deployment;
import dev.vyuha.warfare.engine.*;
import java.util.List;
public final class MovementPolicy {
 public static double tolerance(TroopType type,boolean assembly,boolean waypoint){
  boolean mounted=RegimentAssembler.mounted(type);
  return waypoint?(mounted?2.5:1.5):assembly?(mounted?2:1.5):(mounted?2:1);
 }
 public static double horizontalDistance(double dx,double dz){return Math.hypot(dx,dz);}
 public static boolean arrived(double dx,double dy,double dz,double tolerance){return horizontalDistance(dx,dz)<=tolerance && Math.abs(dy)<=2;}
 public static double forwardShift(int footprint,List<FormationSlot> reserve){
  double depth=footprint/2.0;
  for(var slot:reserve)depth=Math.max(depth,slot.depth());
  return depth+8;
 }
}
