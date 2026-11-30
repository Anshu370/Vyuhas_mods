package dev.vyuha.warfare.engine.deployment;
import dev.vyuha.warfare.engine.*;
import java.util.*;
/** Commander-relative compact assembly and battlefield-relative three-sided staging. */
public final class RegimentAssembler {
    public static final double GAP=8;
    public static List<TroopType> order(){return List.of(TroopType.NOMAD,TroopType.HORSEMAN,TroopType.SHIELDMAN,TroopType.RECRUIT,TroopType.BOWMAN,TroopType.CROSSBOWMAN);}
    public static boolean mounted(TroopType t){return t==TroopType.NOMAD||t==TroopType.HORSEMAN;}
    private record Size(int cols,int rows,double spacing){double width(){return Math.max(0,cols-1)*spacing;}double height(){return Math.max(0,rows-1)*spacing;}}
    private static Size size(TroopType t,int n){int c=Math.max(1,(int)Math.ceil(Math.sqrt(n)));return new Size(c,(n+c-1)/c,mounted(t)?4:3);}
    public static <T> List<SlotAllocator.Assignment<T>> plan(Map<TroopType,List<T>> groups,int footprint){
        var sizes=new EnumMap<TroopType,Size>(TroopType.class);
        for(var t:TroopType.values())sizes.put(t,size(t,groups.getOrDefault(t,List.of()).size()));
        var out=new ArrayList<SlotAllocator.Assignment<T>>();
        if(footprint==0){
            TroopType[][] rows={{TroopType.NOMAD,TroopType.SHIELDMAN,TroopType.HORSEMAN},{TroopType.RECRUIT,TroopType.CROSSBOWMAN,TroopType.BOWMAN}};
            double[] widths=new double[3];double[] heights=new double[2];
            for(int r=0;r<2;r++)for(int c=0;c<3;c++){Size s=sizes.get(rows[r][c]);widths[c]=Math.max(widths[c],s.width());heights[r]=Math.max(heights[r],s.height());}
            double x=-(widths[0]+widths[1]+widths[2]+2*GAP)/2;
            for(int c=0;c<3;c++){for(int r=0;r<2;r++){double z=-5-heights[r]/2-(r==0?0:heights[0]+GAP);add(out,groups,sizes,rows[r][c],x+widths[c]/2,z);}x+=widths[c]+GAP;}
        }else{
            double h=footprint/2.0;
            flank(out,groups,sizes,TroopType.RECRUIT,TroopType.CROSSBOWMAN,-1,h);
            flank(out,groups,sizes,TroopType.SHIELDMAN,TroopType.BOWMAN,1,h);
            Size n=sizes.get(TroopType.NOMAD),c=sizes.get(TroopType.HORSEMAN);
            double total=n.width()+GAP+c.width();
            // Rear pair stays beyond the battlefield and beyond any long flank.
            double flankRear=out.stream().mapToDouble(a->-a.slot().depth()).max().orElse(h);
            double rear=Math.max(h,flankRear)+GAP;
            add(out,groups,sizes,TroopType.NOMAD,-total/2+n.width()/2,-rear-n.height()/2);
            add(out,groups,sizes,TroopType.HORSEMAN,total/2-c.width()/2,-rear-c.height()/2);
        }
        return out;
    }
    private static <T> void flank(List<SlotAllocator.Assignment<T>> out,Map<TroopType,List<T>> groups,Map<TroopType,Size> sizes,TroopType near,TroopType far,int sign,double h){
        Size a=sizes.get(near),b=sizes.get(far);double span=a.height()+GAP+b.height();
        double start=-span/2;
        add(out,groups,sizes,near,sign*(h+GAP+a.width()/2),-start-a.height()/2);
        add(out,groups,sizes,far,sign*(h+GAP+b.width()/2),-start-a.height()-GAP-b.height()/2);
    }
    private static <T> void add(List<SlotAllocator.Assignment<T>> out,Map<TroopType,List<T>> groups,Map<TroopType,Size> sizes,TroopType t,double x,double z){
        Size s=sizes.get(t);var g=groups.getOrDefault(t,List.of());
        for(int j=0;j<g.size();j++){int rowCount=Math.min(s.cols(),g.size()-(j/s.cols())*s.cols());out.add(new SlotAllocator.Assignment<>(g.get(j),new FormationSlot(t,x+(j%s.cols()-(rowCount-1)/2.0)*s.spacing(),z+(j/s.cols()-(s.rows()-1)/2.0)*s.spacing())));}
    }
}
