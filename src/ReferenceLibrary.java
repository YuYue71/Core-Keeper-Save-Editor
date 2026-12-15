import java.nio.file.*;
import java.util.*;

/** Samples are read on demand for versioned skill/effect metadata. No cross-character writes are exposed. */
final class ReferenceLibrary {
    record Sample(String key,String kind,int version,String source,int index,String name,String raw,String aux,String locked) {}
    final Map<String,Sample> samples=new LinkedHashMap<>();
    final Map<String,Json.Node> characters=new LinkedHashMap<>();
    ReferenceLibrary(Path root) throws java.io.IOException {
        try(var paths=Files.list(root.resolve("saves"))){
            for(Path p:paths.sorted().toList()) {
                if(!p.getFileName().toString().matches("[0-9]+\\.json") || Files.isSymbolicLink(p)||!p.toRealPath().startsWith(root)||Files.size(p)>16*1024*1024)continue;
                try {
                    String text=SaveService.read(p);Json.Node n=Json.parse(text);int version=intOf(n.get("version"));String source="saves/"+p.getFileName();characters.put(source,n);
                    Json.Node inv=n.get("inventory"), names=n.get("inventoryObjectNames"),aux=n.get("inventoryAuxData"),locks=n.get("lockedObjects");
                    if(inv!=null)for(int i=0;i<inv.array().size();i++){
                        Json.Node item=inv.array().get(i);if(intOf(item.get("objectID"))<=0)continue;
                        String name=names!=null&&i<names.array().size()?names.array().get(i).string():"ID "+intOf(item.get("objectID"));
                        String itemRaw=raw(text,item),auxRaw=aux!=null&&i<aux.array().size()?raw(text,aux.array().get(i)):"{\"index\":0,\"data\":\"\"}";
                        String key="item-"+version+"-"+SaveService.hash((itemRaw+name+auxRaw).getBytes(java.nio.charset.StandardCharsets.UTF_8)).substring(0,20);
                        samples.putIfAbsent(key,new Sample(key,"item",version,source,i,name,itemRaw,auxRaw,locks!=null&&i<locks.array().size()?raw(text,locks.array().get(i)):"false"));
                    }
                    for(var pair:Map.of("skills","skill","skillTalentTreeDatas","talent","conditionsList","condition").entrySet()){
                        Json.Node list=n.get(pair.getKey());if(list==null)continue;
                        for(int i=0;i<list.array().size();i++){
                            Json.Node entry=list.array().get(i);String kind=pair.getValue(), idField=kind.equals("skill")?"skillID":kind.equals("talent")?"skillTreeID":"Id";
                            int id=intOf(entry.get(idField));String key=kind+":"+source+":"+i;
                            samples.put(key,new Sample(key,kind,version,source,i,kind+" ID "+id,raw(text,entry),"",""));
                        }
                    }
                }catch(Exception ignored){ /* Invalid sample files are shown by the main catalog, not used as templates. */ }
            }
        }
    }
    static int intOf(Json.Node n){if(n==null)throw new IllegalArgumentException("缺少整數欄位");return ((java.math.BigDecimal)n.value).intValueExact();}
    static String raw(String text,Json.Node n){return text.substring(n.start,n.end);}
    Sample sample(String key,String kind,int version){Sample s=samples.get(key);if(s==null||!s.kind.equals(kind))throw new IllegalArgumentException("找不到來源模板, 請重新整理");if(s.version!=version)throw new IllegalArgumentException("模板與目標存檔版本不同, 請選同版本來源");return s;}
    Set<Integer> observed(String field,int version){Set<Integer> ids=new TreeSet<>();characters.values().stream().filter(n->intOf(n.get("version"))==version).forEach(n->{Json.Node a=n.get(field);if(a!=null)for(Json.Node x:a.array())ids.add(intOf(x));});return ids;}
    List<Object> publicSamples(){
        List<Object> out=new ArrayList<>();
        for(Sample s:samples.values())if(!s.kind.equals("item")){
            Map<String,Object> row=new LinkedHashMap<>(Map.of("key",s.key,"kind",s.kind,"version",s.version,"source",s.source,"slot",s.index,"name",s.name,"raw",s.raw,"hasAux",!s.aux.isEmpty()&&!Json.parse(s.aux).get("data").string().isEmpty()));
            if(s.kind.equals("condition")){
                Json.Node condition=Json.parse(s.raw);row.put("conditionId",intOf(condition.get("Id")));
                Map<String,String> values=new LinkedHashMap<>();
                // Non-finite save scalars must remain strings in the strict JSON API.
                for(String key:List.of("Value","Duration","Timer"))if(condition.get(key)!=null)values.put(key,raw(s.raw,condition.get(key)));
                row.put("conditionValues",values);
            }
            out.add(row);
        }
        return out;
    }
}
