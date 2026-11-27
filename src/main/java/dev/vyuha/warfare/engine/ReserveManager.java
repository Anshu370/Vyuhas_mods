package dev.vyuha.warfare.engine;
import java.util.*;
public final class ReserveManager {
    public static List<FormationSlot> slots(int count,int footprint){
        List<FormationSlot> out=new ArrayList<>();
        int width=Math.max(1,(int)Math.ceil(Math.sqrt(count)));
        for(int i=0;i<count;i++) out.add(new FormationSlot(null,(i%width-(width-1)/2.0)*2.5,footprint/2.0+6+(i/width)*2.5));
        return out;
    }
}
