package dev.vyuha.warfare.engine.deployment;
import dev.vyuha.warfare.engine.*;
import java.util.*;
/** Pure local-coordinate staging planner. Three columns, two rows, dynamic regiment sizes. */
public final class RegimentAssembler {
    public static List<TroopType> order(){return List.of(TroopType.HORSEMAN,TroopType.SHIELDMAN,TroopType.RECRUIT,TroopType.BOWMAN,TroopType.CROSSBOWMAN,TroopType.NOMAD);}
    private static final TroopType[] ORDER=order().toArray(TroopType[]::new);
    public static boolean mounted(TroopType t){return t==TroopType.NOMAD||t==TroopType.HORSEMAN;}
    public static <T> List<SlotAllocator.Assignment<T>> plan(Map<TroopType,List<T>> groups,int footprint){
        double[] widths=new double[3], heights=new double[2];
        int[] cols=new int[6]; double[] spacing=new double[6];
        for(int i=0;i<6;i++){
            int n=groups.getOrDefault(ORDER[i],List.of()).size();
            cols[i]=Math.max(1,(int)Math.ceil(Math.sqrt(n))); spacing[i]=mounted(ORDER[i])?4:3;
            int rows=(n+cols[i]-1)/cols[i];
            widths[i%3]=Math.max(widths[i%3],cols[i]*spacing[i]);
            heights[i/3]=Math.max(heights[i/3],rows*spacing[i]);
        }
        double left=-(widths[0]+widths[1]+widths[2]+16)/2;
        List<SlotAllocator.Assignment<T>> result=new ArrayList<>();
        for(int i=0;i<6;i++){
            int col=i%3,row=i/3; double x=left;
            for(int j=0;j<col;j++)x+=widths[j]+8;
            x+=widths[col]/2;
            double depth=footprint/2.0+(footprint==0?3:8)+spacing[i]/2+(row==0?0:heights[0]+8);
            List<T> group=groups.getOrDefault(ORDER[i],List.of());
            for(int j=0;j<group.size();j++){
                int rowCount=Math.min(cols[i],group.size()-(j/cols[i])*cols[i]);
                result.add(new SlotAllocator.Assignment<>(group.get(j),new FormationSlot(ORDER[i],x+(j%cols[i]-(rowCount-1)/2.0)*spacing[i],depth+(j/cols[i])*spacing[i])));
            }
        }
        return result;
    }
}
