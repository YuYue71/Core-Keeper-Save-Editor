import java.nio.file.*;
import java.util.*;

/** Reads the installed game's own definitions without modifying the game. */
final class GameRules {
    static Path gameRoot(){
        String explicit=System.getProperty("ck.gameRoot");if(explicit!=null)return Path.of(explicit).toAbsolutePath().normalize();
        Set<Path> libraries=new LinkedHashSet<>();
        for(String env:List.of("ProgramFiles(x86)","ProgramFiles")){String value=System.getenv(env);if(value!=null)libraries.add(Path.of(value,"Steam"));}
        for(Path steam:new ArrayList<>(libraries))try{
            String vdf=Files.readString(steam.resolve("steamapps/libraryfolders.vdf"));
            libraries.addAll(libraries(vdf));
        }catch(Exception ignored){}
        for(Path library:libraries){Path game=library.resolve("steamapps/common/Core Keeper");if(Files.isDirectory(game.resolve("CoreKeeper_Data/StreamingAssets/Conf/Talents")))return game;}
        return null;
    }
    static List<Path> libraries(String vdf){
        List<Path> result=new ArrayList<>();var matcher=java.util.regex.Pattern.compile("\"path\"\\s*\"([^\"]+)\"").matcher(vdf);
        while(matcher.find())result.add(Path.of(matcher.group(1).replace("\\\\","\\")));return result;
    }
    static List<Object> talents(){
        Path game=gameRoot();if(game==null)return List.of();
        Path dir=game.resolve("CoreKeeper_Data/StreamingAssets/Conf/Talents");List<Object> out=new ArrayList<>();if(!Files.isDirectory(dir))return out;
        try(var files=Files.list(dir)){for(Path p:files.sorted().toList())if(p.getFileName().toString().endsWith(".json"))try{Json.Node n=Json.parse(SaveService.read(p));int id=ReferenceLibrary.intOf(n.get("skill"));List<String> names=new ArrayList<>();for(Json.Node talent:n.get("talents").array())names.add(talent.get("name").string());out.add(Map.of("id",id,"name",p.getFileName().toString().replace(".json",""),"nodes",names,"source","遊戲 Conf/Talents"));}catch(Exception ignored){}}catch(Exception ignored){}return out;
    }
    static int nodeCount(int id){for(Object entry:talents())if(((Number)EditOperations.obj(entry).get("id")).intValue()==id)return ((List<?>)EditOperations.obj(entry).get("nodes")).size();return 0;}
    static int level(int id,int xp){
        float[] factors={1.039572f,1.0494f,1.02983f,1.04943f,1.03706f,1.02983f,1.033f,1.0193f,1.03706f,1.02983f,1.0464f,1.0128f};int[] bases={50,200,30,2000,30,30,8,5,5,30,30,10};
        if(id<0||id>=factors.length)return 0;float f=factors[id];float numerator=(float)Math.log(1f-(float)Math.max(0,xp)*(1f-f)/bases[id]);return Math.min(100,Math.max(0,(int)(numerator/(float)Math.log(f))));
    }
    static List<Object> balances(Json.Node document){
        List<Object> out=new ArrayList<>();if(document.get("skillTalentTreeDatas")==null)return out;
        for(Json.Node tree:document.get("skillTalentTreeDatas").array()){int id=ReferenceLibrary.intOf(tree.get("skillTreeID")),xp=0,spent=0;if(document.get("skills")!=null)for(Json.Node skill:document.get("skills").array())if(ReferenceLibrary.intOf(skill.get("skillID"))==id)xp=ReferenceLibrary.intOf(skill.get("value"));for(Json.Node point:tree.get("points").array())spent+=ReferenceLibrary.intOf(point);int level=level(id,xp),budget=level/5+(level>=100?5:0);out.add(Map.of("id",id,"level",level,"budget",budget,"spent",spent,"remaining",budget-spent));}return out;
    }
}
