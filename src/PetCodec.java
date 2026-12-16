import java.util.*;

/** Edits only recognized embedded JSON; unknown component strings stay intact. */
final class PetCodec {
    static final int MAX_TALENTS=4096;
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
    static final class TalentEditor {
        private final String auxRaw,outerRaw;
        private final Embedded outer;
        private final Map<String,Json.Node> nodes;
        private final Map<String,List<String>> groups=new LinkedHashMap<>();
        private final Map<String,Talent> cache=new HashMap<>();
        private final Set<String> changed=new LinkedHashSet<>();
        record Talent(String id,int points,Embedded inner) {}
        TalentEditor(String raw){
            auxRaw=raw;Json.Node aux=Json.parse(raw);
            if(aux.get("data")==null||(outer=decode(aux.get("data").string()))==null)throw new IllegalArgumentException("無法解碼寵物附加資料");
            outerRaw=Json.saveStringify(outer.value);nodes=Json.nodes(Json.parse(outerRaw));
        }
        private Talent talent(String raw){
            return cache.computeIfAbsent(raw,s->{Embedded inner=decode(s);if(inner==null)throw new IllegalArgumentException("寵物內層資料格式不支援");Json.Node n=Json.parse(Json.saveStringify(inner.value));if(n.get("petTalentID")==null||n.get("Points")==null)throw new IllegalArgumentException("找不到寵物詞條清單");return new Talent(talentId(Json.saveStringify(Json.value(n.get("petTalentID")))),ReferenceLibrary.intOf(n.get("Points")),inner);});
        }
        private List<String> entries(String key){
            return groups.computeIfAbsent(key,k->{Json.Node n=nodes.get(k);if(!k.endsWith("/data")||n==null||!(n.value instanceof List)||n.array().isEmpty())throw new IllegalArgumentException("找不到寵物詞條清單");List<String> values=new ArrayList<>();for(Json.Node node:n.array()){if(!(node.value instanceof String))throw new IllegalArgumentException("找不到寵物詞條清單");String raw=node.string();talent(raw);values.add(raw);}return values;});
        }
        private String encoded(String raw,String id,int points){
            Talent t=talent(raw);if(t.id.equals(id)&&t.points==points)return raw;
            String value=Json.saveStringify(t.inner.value);value=Json.replace(value,"/petTalentID",id);value=Json.replace(value,"/Points",Integer.toString(points));return encode(Json.value(Json.parse(value)),t.inner.escaped);
        }
        void patch(String key,String mode,int index,String id,int points){
            List<String> values=entries(key);if(points<0||points>1)throw new IllegalArgumentException("詞條啟用值必須為 0 或 1");
            if(mode.equals("remove")){if(index<9||index>=values.size())throw new IllegalArgumentException("只能移除第 10 筆起的額外詞條");values.remove(index);changed.add(key);return;}
            if(!mode.equals("add")&&!mode.equals("edit"))throw new IllegalArgumentException("不支援的詞條操作");
            if(mode.equals("add")&&values.size()>=MAX_TALENTS)throw new IllegalArgumentException("本工具每隻寵物最多編輯 4096 筆詞條");
            if(mode.equals("edit")&&(index<0||index>=values.size()))throw new IllegalArgumentException("詞條位置錯誤");
            String raw=values.get(mode.equals("add")?0:index),next=encoded(raw,talentId(id),points);
            if(mode.equals("add")){values.add(next);changed.add(key);}else if(!raw.equals(next)){values.set(index,next);changed.add(key);}
        }
        void remove(String key,List<Integer> indices,boolean clear){
            List<String> values=entries(key);Set<Integer> selected=new TreeSet<>(Comparator.reverseOrder());
            if(clear){for(int i=9;i<values.size();i++)selected.add(i);}else{
                if(indices.isEmpty()||indices.size()>MAX_TALENTS)throw new IllegalArgumentException("請選擇 1 至 4096 筆額外詞條");
                for(int index:indices){if(index<9||index>=values.size())throw new IllegalArgumentException("只能移除第 10 筆起的額外詞條");if(!selected.add(index))throw new IllegalArgumentException("刪除清單不可包含重複格號");}
            }
            for(int index:selected)values.remove(index);if(!selected.isEmpty())changed.add(key);
        }
        void counts(String key,List<Object> requests,Set<String> known){
            List<String> values=entries(key);if(requests.isEmpty()||requests.size()>MAX_TALENTS)throw new IllegalArgumentException("分組筆數需提供 1 至 4096 個種類");
            Map<String,int[]> desired=new LinkedHashMap<>();Map<String,Integer> current=new HashMap<>();
            for(int i=9;i<values.size();i++)current.merge(talent(values.get(i)).id,1,Integer::sum);
            long finalSize=values.size();
            for(Object item:requests){
                if(!(item instanceof Map))throw new IllegalArgumentException("分組筆數格式錯誤");Map<String,Object> r=EditOperations.obj(item);String id=talentId(EditOperations.str(r,"id"));int total=EditOperations.num(r,"total"),active=EditOperations.num(r,"activeCount");
                if(total<0||total>MAX_TALENTS||active<0||active>total)throw new IllegalArgumentException("啟用筆數需介於 0 與額外筆數之間");
                if(desired.putIfAbsent(id,new int[]{total,active})!=null)throw new IllegalArgumentException("分組清單不可包含重複種類");
                int old=current.getOrDefault(id,0);if(total>old&&!known.contains(id))throw new IllegalArgumentException("請選擇已知的寵物增益種類");
                if(total>0&&values.size()<9)throw new IllegalArgumentException("需有完整前 9 格才可新增額外詞條");finalSize+=(long)total-old;
            }
            if(finalSize>MAX_TALENTS)throw new IllegalArgumentException("本工具每隻寵物最多編輯 4096 筆詞條");
            // Shrink before growing so a full pet can redistribute counts atomically.
            for(boolean shrinking:new boolean[]{true,false})for(var r:desired.entrySet())if((r.getValue()[0]<current.getOrDefault(r.getKey(),0))==shrinking)adjust(key,r.getKey(),r.getValue()[0],r.getValue()[1]);
        }
        private void adjust(String key,String id,int total,int activeGoal){
            List<String> values=entries(key);List<Integer> matches=new ArrayList<>();for(int i=9;i<values.size();i++)if(talent(values.get(i)).id.equals(id))matches.add(i);
            String template=matches.isEmpty()?values.get(0):values.get(matches.get(0));Set<Integer> removed=new HashSet<>();int remove=matches.size()-total;
            if(remove>0){for(boolean inactive:new boolean[]{true,false})for(int j=matches.size()-1;j>=0&&remove>0;j--){int index=matches.get(j);if((talent(values.get(index)).points<=0)==inactive){removed.add(index);remove--;}}}
            if(!removed.isEmpty()){List<String> kept=new ArrayList<>();for(int i=0;i<values.size();i++)if(!removed.contains(i))kept.add(values.get(i));values.clear();values.addAll(kept);changed.add(key);}
            matches.clear();int active=0;for(int i=9;i<values.size();i++)if(talent(values.get(i)).id.equals(id)){matches.add(i);if(talent(values.get(i)).points>0)active++;}
            int target=Math.min(activeGoal,matches.size());
            if(active>target){for(int j=matches.size()-1;j>=0&&active>target;j--){int i=matches.get(j);if(talent(values.get(i)).points>0){values.set(i,encoded(values.get(i),id,0));active--;changed.add(key);}}}
            else if(active<target){for(int i:matches){if(active>=target)break;if(talent(values.get(i)).points<=0){values.set(i,encoded(values.get(i),id,1));active++;changed.add(key);}}}
            for(int i=matches.size();i<total;i++){int points=active<activeGoal?1:0;values.add(encoded(template,id,points));active+=points;changed.add(key);}
        }
        String finish(){
            if(changed.isEmpty())return auxRaw;String text=outerRaw;for(String key:changed)text=Json.replace(text,key,Json.saveStringify(groups.get(key)));return Json.replace(auxRaw,"/data",Json.quote(encode(Json.value(Json.parse(text)),outer.escaped)));
        }
    }
    static String removeTalents(String raw,String key,List<Integer> indices,boolean clear){TalentEditor editor=new TalentEditor(raw);editor.remove(key,indices,clear);return editor.finish();}
    static String patchTalent(String raw,String key,String mode,int index,String id,int points){TalentEditor editor=new TalentEditor(raw);editor.patch(key,mode,index,id,points);return editor.finish();}

}
