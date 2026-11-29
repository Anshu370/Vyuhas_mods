package dev.vyuha.warfare.formations;
import dev.vyuha.warfare.engine.*;
import java.util.*;
public final class VajraFormation implements Formation {
    private final List<FormationSlot> blueprint;
    public VajraFormation() {
        List<FormationSlot> out = new ArrayList<>();
        infantry(out,TroopType.SHIELDMAN,20);
        cavalry(out,25); // 35-block radius; inner infantry stays unchanged
        infantry(out,TroopType.RECRUIT,16);
        infantry(out,TroopType.BOWMAN,10);
        infantry(out,TroopType.CROSSBOWMAN,8);
        // Midpoint between Recruit (16) and Bowman (10) rings.
        nomads(out,13); nomads(out,4);
        blueprint=List.copyOf(out);
    }
    public String id(){return "vajra";}
    public String displayName(){return "Vajravyūha";}
    public int footprint(){return 72;}
    public List<FormationSlot> slots(){return blueprint;}
    public int deploymentPhase(FormationSlot slot) {
        return switch(slot.type()) {
            case NOMAD -> Math.abs(slot.lateral())+Math.abs(slot.depth()) < 10 ? 1 : 4;
            case CROSSBOWMAN -> 2; case BOWMAN -> 3; case RECRUIT -> 5;
            case SHIELDMAN -> 6; case HORSEMAN -> 7;
        };
    }
    private static void point(List<FormationSlot> out,TroopType type,double row,double col){
        out.add(new FormationSlot(type,col*1.4,row*1.4));
    }
    private static void infantry(List<FormationSlot> out,TroopType type,int r){
        for(int s=0;s<r;s++){
            point(out,type,-r+s,s); point(out,type,s,r-s);
            point(out,type,r-s,-s); point(out,type,-s,-r+s);
        }
    }
    private static double[][] vertices(double r){return new double[][]{{-r,0},{0,r},{r,0},{0,-r}};}
    private static void cavalry(List<FormationSlot> out,int r){
        double[][] v=vertices(r);
        for(int e=0;e<4;e++) for(int i=1;i<=10;i++) edge(out,TroopType.HORSEMAN,v,e,i/11.0);
        for(double[] p:v) point(out,TroopType.HORSEMAN,p[0],p[1]);
    }
    private static void nomads(List<FormationSlot> out,int r){
        double[][] v=vertices(r);
        for(double[] p:v) point(out,TroopType.NOMAD,p[0],p[1]);
        for(int e=0;e<4;e++) for(int i=1;i<=2;i++) edge(out,TroopType.NOMAD,v,e,i/3.0);
    }
    private static void edge(List<FormationSlot> out,TroopType t,double[][] v,int e,double f){
        double[] a=v[e],b=v[(e+1)%4]; point(out,t,a[0]+(b[0]-a[0])*f,a[1]+(b[1]-a[1])*f);
    }
}
