package dev.vyuha.warfare.engine.deployment;
import java.util.List;
/** Pure scheduling policy: majority arrival permits only a conflict-free overlap. */
public final class AssemblyPolicy {
    private AssemblyPolicy(){}
    public static boolean ready(int settled,int total){return total>=0&&settled>=0&&settled<=total&&10L*settled>=9L*total;}
    public static boolean routesConflict(WaypointPlanner.Point a,List<WaypointPlanner.Point> routeA,WaypointPlanner.Point b,List<WaypointPlanner.Point> routeB,double gap){
        for(var endA:routeA){var startB=b;for(var endB:routeB){if(near(a,endA,startB,endB,gap))return true;startB=endB;}a=endA;}return false;
    }
    private static boolean near(WaypointPlanner.Point a,WaypointPlanner.Point b,WaypointPlanner.Point c,WaypointPlanner.Point d,double gap){
        // Conservative bounding-box overlap with clearance; false positives only delay launch.
        return Math.min(a.x(),b.x())<=Math.max(c.x(),d.x())+gap && Math.max(a.x(),b.x())+gap>=Math.min(c.x(),d.x()) && Math.min(a.z(),b.z())<=Math.max(c.z(),d.z())+gap && Math.max(a.z(),b.z())+gap>=Math.min(c.z(),d.z());
    }
}
