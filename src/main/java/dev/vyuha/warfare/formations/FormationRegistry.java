package dev.vyuha.warfare.formations;
import java.util.*;
public final class FormationRegistry {
    private static final Map<String,Formation> FORMATIONS = new LinkedHashMap<>();
    static { register(new VajraFormation()); register(new AchalaFormation()); }
    private static void register(Formation f){ if(FORMATIONS.putIfAbsent(f.id(),f)!=null) throw new IllegalArgumentException(f.id()); }
    public static Collection<Formation> all(){return Collections.unmodifiableCollection(FORMATIONS.values());}
    public static Formation get(String id){return FORMATIONS.get(id);}
}
