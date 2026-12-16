import java.util.*;

/** Edits only recognized embedded JSON; unknown component strings stay intact. */
final class PetCodec {
    static final int MAX_TALENTS=1024;
    record Embedded(Object value,int escaped) {}
    static Embedded decode(String raw){for(int i=0;i<4;i++){try{return new Embedded(Json.value(Json.parse(raw)),i);}catch(IllegalArgumentException e){String next=raw.replace("\\\"","\"");if(next.equals(raw))return null;raw=next;}}return null;}
    static String encode(Object value,int escaped){String raw=Json.saveStringify(value);for(int i=0;i<escaped;i++)raw=raw.replace("\"","\\\"");return raw;}
    static List<Object> fields(String auxRaw){
        List<Object> result=new ArrayList<>();Json.Node aux=Json.parse(auxRaw);if(aux.get("data")==null||aux.get("data").string().isEmpty())return result;
        Embedded outer=decode(aux.get("data").string());if(outer==null)return result;
        Json.Node parsed=Json.parse(Json.saveStringify(outer.value));
        for(var entry:Json.flatten(parsed).entrySet()){
            if(!(entry.getValue().value instanceof String text))continue;Embedded inner=decode(text);if(inner==null)continue;
            for(var leaf:Json.flatten(Json.parse(Json.saveStringify(inner.value))).entrySet()) {
                String p=leaf.getKey();boolean point=p.endsWith("/Points");boolean experience=p.matches(".*/(?i:experience|xp|level)");
                if(point||experience)result.add(Map.of("key",entry.getKey()+"|"+p,"raw",Json.saveStringify(leaf.getValue().value),"type","number","label",point?"寵物天賦點":"寵物經驗/等級 (實驗)","hint",point?"已見數值 0/1. 修改需遊戲內驗證":"原始欄位, 尚未確認遊戲規則"));
                if(p.endsWith("/skinID/m_low")){String parent=p.substring(0,p.lastIndexOf('/'));Json.Node skin=Json.nodes(Json.parse(Json.saveStringify(inner.value))).get(parent);result.add(Map.of("key",entry.getKey()+"|"+parent,"raw",Json.saveStringify(Json.value(skin)),"type","skin","label","寵物皮膚資產","hint","只能選同物品 ID 的已見皮膚"));}
            }
        }
        return result;
    }
    static String patch(String auxRaw,String key,String raw){
        String[] paths=key.split("\\|",-1);if(paths.length!=2)throw new IllegalArgumentException("寵物欄位識別碼錯誤");
        Json.Node aux=Json.parse(auxRaw);Embedded outer=decode(aux.get("data").string());if(outer==null)throw new IllegalArgumentException("無法解碼寵物附加資料");
        String outerRaw=Json.saveStringify(outer.value);Json.Node entry=Json.nodes(Json.parse(outerRaw)).get(paths[0]);if(entry==null)throw new IllegalArgumentException("找不到寵物欄位");Embedded inner=decode(entry.string());if(inner==null)throw new IllegalArgumentException("寵物內層資料格式不支援");
        String innerRaw=Json.replace(Json.saveStringify(inner.value),paths[1],raw);
        outerRaw=Json.replace(outerRaw,paths[0],Json.quote(encode(Json.value(Json.parse(innerRaw)),inner.escaped)));
        return Json.replace(auxRaw,"/data",Json.quote(encode(Json.value(Json.parse(outerRaw)),outer.escaped)));
    }
    static List<Object> talents(String auxRaw){
        List<Object> result=new ArrayList<>();Json.Node aux=Json.parse(auxRaw);if(aux.get("data")==null)return result;Embedded outer=decode(aux.get("data").string());if(outer==null)return result;
        for(var entry:Json.nodes(Json.parse(Json.saveStringify(outer.value))).entrySet()){
            Json.Node node=entry.getValue();if(!(node.value instanceof List)||!entry.getKey().endsWith("/data")||node.array().isEmpty())continue;
            List<Object> entries=new ArrayList<>();boolean recognized=true;
            for(int i=0;i<node.array().size();i++){
                Json.Node text=node.array().get(i);if(!(text.value instanceof String)){recognized=false;break;}Embedded inner=decode(text.string());if(inner==null){recognized=false;break;}
                Json.Node n=Json.parse(Json.saveStringify(inner.value));if(n.get("petTalentID")==null||n.get("Points")==null){recognized=false;break;}
                try{String id=talentId(Json.saveStringify(Json.value(n.get("petTalentID"))));int points=ReferenceLibrary.intOf(n.get("Points"));entries.add(Map.of("index",i,"id",id,"points",points));}catch(Exception e){recognized=false;break;}
            }
            if(recognized)result.add(Map.of("key",entry.getKey(),"entries",entries));
        }return result;
    }
    static String talentId(String raw){
        Json.Node n=Json.parse(raw);if(!(n.value instanceof Map)||n.object().size()!=2)throw new IllegalArgumentException("詞條識別碼格式錯誤");
        for(String key:List.of("m_low","m_high")){Json.Node value=n.get(key);if(value==null||!(value.value instanceof java.math.BigDecimal number))throw new IllegalArgumentException("詞條識別碼格式錯誤");try{number.longValueExact();}catch(ArithmeticException e){throw new IllegalArgumentException("詞條識別碼必須為 64 位元整數");}}
        Map<String,Object> id=new LinkedHashMap<>();id.put("m_low",n.get("m_low").value);id.put("m_high",n.get("m_high").value);return Json.saveStringify(id);
    }
    static String removeTalents(String auxRaw,String key,List<Integer> indices,boolean clear){
        Map<String,Object> group=talents(auxRaw).stream().map(EditOperations::obj).filter(g->g.get("key").equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("找不到寵物詞條清單"));
        int size=((List<?>)group.get("entries")).size();Set<Integer> selected=new TreeSet<>(Comparator.reverseOrder());
        if(clear){for(int i=9;i<size;i++)selected.add(i);}
        else{
            if(indices.isEmpty()||indices.size()>MAX_TALENTS)throw new IllegalArgumentException("請選擇 1 至 1024 筆額外詞條");
            for(int index:indices){if(index<9||index>=size)throw new IllegalArgumentException("只能移除第 10 筆起的額外詞條");if(!selected.add(index))throw new IllegalArgumentException("刪除清單不可包含重複格號");}
        }
        Embedded outer=decode(Json.parse(auxRaw).get("data").string());String text=Json.saveStringify(outer.value);Json.Node array=Json.nodes(Json.parse(text)).get(key);
        List<Object> entries=new ArrayList<>(array.array().stream().map(Json::value).toList());
        // Validate all original indices before removing from highest to lowest.
        for(int index:selected)entries.remove(index);
        text=Json.replace(text,key,Json.saveStringify(entries));return Json.replace(auxRaw,"/data",Json.quote(encode(Json.value(Json.parse(text)),outer.escaped)));
    }
    static String patchTalent(String auxRaw,String key,String mode,int index,String id,int points){
        Map<String,Object> group=talents(auxRaw).stream().map(EditOperations::obj).filter(g->g.get("key").equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("找不到寵物詞條清單"));
        int size=((List<?>)group.get("entries")).size();if(points<0||points>1)throw new IllegalArgumentException("詞條啟用值必須為 0 或 1");
        Embedded outer=decode(Json.parse(auxRaw).get("data").string());String text=Json.saveStringify(outer.value);Json.Node array=Json.nodes(Json.parse(text)).get(key);List<Object> entries=new ArrayList<>(array.array().stream().map(Json::value).toList());
        if(mode.equals("remove")){if(index<9||index>=size)throw new IllegalArgumentException("只能移除第 10 筆起的額外詞條");entries.remove(index);}
        else{
            if(!mode.equals("add")&&!mode.equals("edit"))throw new IllegalArgumentException("不支援的詞條操作");
            if(mode.equals("add")&&size>=MAX_TALENTS)throw new IllegalArgumentException("本工具每隻寵物最多編輯 1024 筆詞條");
            if(mode.equals("edit")&&(index<0||index>=size))throw new IllegalArgumentException("詞條位置錯誤");
            Embedded inner=decode(array.array().get(mode.equals("add")?0:index).string());String value=Json.saveStringify(inner.value);
            value=Json.replace(value,"/petTalentID",talentId(id));value=Json.replace(value,"/Points",Integer.toString(points));String encoded=encode(Json.value(Json.parse(value)),inner.escaped);
            if(mode.equals("add"))entries.add(encoded);else entries.set(index,encoded);
        }
        text=Json.replace(text,key,Json.saveStringify(entries));return Json.replace(auxRaw,"/data",Json.quote(encode(Json.value(Json.parse(text)),outer.escaped)));
    }
}
