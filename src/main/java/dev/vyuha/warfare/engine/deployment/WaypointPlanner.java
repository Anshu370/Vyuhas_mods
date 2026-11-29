package dev.vyuha.warfare.engine.deployment;
import java.util.*;
/** Local horizontal routing around occupied staging rectangles. */
public final class WaypointPlanner {
 public record Point(double x,double z) {double distance(Point p){return Math.hypot(x-p.x,z-p.z);}}
 public record Zone(double minX,double minZ,double maxX,double maxZ){
  boolean contains(Point p){return p.x>minX&&p.x<maxX&&p.z>minZ&&p.z<maxZ;}
  List<Point> corners(){return List.of(new Point(minX,minZ),new Point(minX,maxZ),new Point(maxX,minZ),new Point(maxX,maxZ));}
 }
 static boolean crosses(Point a,Point b,Zone z){
  // Clip against the open interior; boundary travel is allowed.
  double lo=0,hi=1; double[] x={a.x,a.z},d={b.x-a.x,b.z-a.z},mn={z.minX+1e-6,z.minZ+1e-6},mx={z.maxX-1e-6,z.maxZ-1e-6};
  for(int i=0;i<2;i++){if(Math.abs(d[i])<1e-9){if(x[i]<mn[i]||x[i]>mx[i])return false;}else{double t=(mn[i]-x[i])/d[i],u=(mx[i]-x[i])/d[i];lo=Math.max(lo,Math.min(t,u));hi=Math.min(hi,Math.max(t,u));if(lo>hi)return false;}}return true;
 }
 public static List<Point> route(Point start,Point end,List<Zone> zones){
  // If a recruit starts inside an occupied zone, permit its first exit only.
  if(zones.stream().anyMatch(z->z.contains(end)))throw new IllegalArgumentException("destination inside occupied staging zone");
  List<Point> nodes=new ArrayList<>(List.of(start,end));for(Zone z:zones)for(Point p:z.corners())if(zones.stream().noneMatch(q->q.contains(p)))nodes.add(p);
  int n=nodes.size();double[] dist=new double[n];Arrays.fill(dist,Double.POSITIVE_INFINITY);dist[0]=0;int[] prev=new int[n];Arrays.fill(prev,-1);boolean[] done=new boolean[n];
  for(int k=0;k<n;k++){int i=-1;for(int j=0;j<n;j++)if(!done[j]&&(i<0||dist[j]<dist[i]))i=j;if(i<0||!Double.isFinite(dist[i]))break;if(i==1)break;done[i]=true;
   for(int j=1;j<n;j++){if(done[j]||j==i)continue;Point a=nodes.get(i),b=nodes.get(j);boolean blocked=false;for(Zone z:zones)if(crosses(a,b,z)&&!(i==0&&z.contains(a)&&!z.contains(b))){blocked=true;break;}if(blocked)continue;double cost=dist[i]+a.distance(b);if(cost<dist[j]){dist[j]=cost;prev[j]=i;}}
  }
  if(prev[1]<0)throw new IllegalArgumentException("no clear staging route");List<Point> path=new ArrayList<>();for(int i=1;i!=0;i=prev[i])path.add(nodes.get(i));Collections.reverse(path);return path;
 }
}
