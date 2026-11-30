package dev.vyuha.warfare.engine.deployment;
import dev.vyuha.warfare.engine.*;
import java.util.*;
/** Pure local-coordinate staging planner. Two columns, three rows; mounted units occupy the front row, dynamic regiment sizes. */
public final class RegimentAssembler {
    public static List<TroopType> order(){return List.of(TroopType.NOMAD,TroopType.HORSEMAN,TroopType.SHIELDMAN,TroopType.RECRUIT,TroopType.BOWMAN,TroopType.CROSSBOWMAN);}
    private static final TroopType[] ORDER=order().toArray(TroopType[]::new);
    public static boolean mounted(TroopType t){return t==TroopType.NOMAD||t==TroopType.HORSEMAN;}
    public static <T> List<SlotAllocator.Assignment<T>> plan(Map<TroopType,List<T>> groups,int footprint){
        double[] widths=new double[2], heights=new double[3];
        int[] cols=new int[6]; double[] spacing=new double[6];
        for(int i=0;i<6;i++){
            int n=groups.getOrDefault(ORDER[i],List.of()).size();
            cols[i]=Math.max(1,(int)Math.ceil(Math.sqrt(n))); spacing[i]=mounted(ORDER[i])?4:3;
            int rows=(n+cols[i]-1)/cols[i];
            widths[i%2]=Math.max(widths[i%2],cols[i]*spacing[i]);
            heights[i/2]=Math.max(heights[i/2],rows*spacing[i]);
        }
        double left=-(widths[0]+widths[1]+8)/2;
        List<SlotAllocator.Assignment<T>> result=new ArrayList<>();
        for(int i=0;i<6;i++){
            int col=i%2,row=i/2; double x=left;
            for(int j=0;j<col;j++)x+=widths[j]+8;
            x+=widths[col]/2;
            double depth=footprint/2.0+(footprint==0?3:8)+spacing[i]/2;
            for(int j=0;j<row;j++)depth+=heights[j]+8;
            List<T> group=groups.getOrDefault(ORDER[i],List.of());
            for(int j=0;j<group.size();j++){
                int rowCount=Math.min(cols[i],group.size()-(j/cols[i])*cols[i]);
                result.add(new SlotAllocator.Assignment<>(group.get(j),new FormationSlot(ORDER[i],x+(j%cols[i]-(rowCount-1)/2.0)*spacing[i],depth+(j/cols[i])*spacing[i])));
            }
        }
        return result;
    }
}
