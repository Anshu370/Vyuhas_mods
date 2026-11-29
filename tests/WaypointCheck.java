import dev.vyuha.warfare.engine.deployment.WaypointPlanner;
import java.util.*;
public class WaypointCheck {
 public static void main(String[] args){
 var a=new WaypointPlanner.Point(-10,0);var b=new WaypointPlanner.Point(10,0);var z=new WaypointPlanner.Zone(-3,-3,3,3);
 var r=WaypointPlanner.route(a,b,List.of(z));if(r.size()!=3||!r.get(r.size()-1).equals(b))throw new AssertionError(r);
 if(!WaypointPlanner.route(a,b,List.of()).equals(List.of(b)))throw new AssertionError();
 try{WaypointPlanner.route(a,new WaypointPlanner.Point(0,0),List.of(z));throw new AssertionError();}catch(IllegalArgumentException expected){}
 System.out.println("PASS: rectangle detour, direct path, occupied destination rejection");
 }
}
