import java.nio.file.*;
import java.util.*;

final class SaveLocations {
    static boolean valid(Path path){return path!=null&&Files.isDirectory(path.resolve("saves"))&&Files.isDirectory(path.resolve("worldinfos"));}
    static List<Path> accounts(Path steam){
        if(!Files.isDirectory(steam))return List.of();
        try(var paths=Files.list(steam)){return paths.filter(SaveLocations::valid).sorted().toList();}catch(Exception ignored){return List.of();}
    }
    static List<Path> accounts(){return accounts(Path.of(System.getProperty("user.home"),"AppData","LocalLow","Pugstorm","Core Keeper","Steam"));}
    static Path initial(Path home,String explicit){
        if(explicit!=null)return Path.of(explicit);
        try{Path saved=Path.of(Json.parse(SaveService.read(home.resolve("data/preferences.json"))).get("root").string());if(valid(saved))return saved;}catch(Exception ignored){}
        List<Path> found=accounts();return found.size()==1?found.get(0):null;
    }
    private SaveLocations(){}
}
