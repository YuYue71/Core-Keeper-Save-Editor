import java.nio.file.*;
import java.util.*;

final class Preferences {
    static synchronized Map<String,Object> read(Path home){
        try{return new LinkedHashMap<>(EditOperations.obj(Json.value(Json.parse(SaveService.read(home.resolve("data/preferences.json"))))));}catch(Exception e){return new LinkedHashMap<>();}
    }
    static synchronized Map<String,Object> set(Path home,String key,String value)throws java.io.IOException{
        if(key.equals("language")&&!Set.of("zh-TW","en").contains(value))throw new IllegalArgumentException("不支援的語言");
        if(!Set.of("root","language").contains(key))throw new IllegalArgumentException("不支援的偏好設定");
        Map<String,Object> settings=read(home);settings.put(key,value);Files.createDirectories(home.resolve("data"));SaveService.atomicWrite(home.resolve("data/preferences.json"),Json.stringify(settings).getBytes(java.nio.charset.StandardCharsets.UTF_8));return settings;
    }
    private Preferences(){}
}
