import java.math.BigDecimal;
import java.util.*;

final class EditOperations {
    static final Set<String> CHARACTER_ROOTS=Set.of("lastActiveSession","coinAmount","health","maxHealth","inventory","inventoryObjectNames","inventoryAuxData","lockedObjects","skills","skillTalentTreeDatas","collectedSouls","disabledSoulPowers","hasUnlockedSouls","hasPlayedOutro","completedTutorials","discoveredBiomes","discoveredObjects2","characterType","conditionsList");
    static final Set<String> WORLD_ROOTS=Set.of("name","mode","iconIndex","creationDate","seed","seedString","activatedCrystals","bossesKilled","worldGenerationSettings","worldGenerationType","viewedContentBundles","nextNewContentBundle","activatedContentBundleAddresses","activatedContentBundles");
    @SuppressWarnings("unchecked") static Map<String,Object> obj(Object x){return (Map<String,Object>)x;}
    @SuppressWarnings("unchecked") static List<Object> arr(Object x){return (List<Object>)x;}
    static int integer(Object x){try{return x instanceof Number n?new BigDecimal(n.toString()).intValueExact():Integer.parseInt(x.toString());}catch(Exception e){throw new IllegalArgumentException("需要 32 位元整數");}}
    static Object copy(Object x){return Json.value(Json.parse(Json.saveStringify(x)));}
    static void require(boolean test,String message){if(!test)throw new IllegalArgumentException(message);}
    static String str(Map<String,Object> request,String key){Object x=request.get(key);if(!(x instanceof String))throw new IllegalArgumentException("缺少文字參數: "+key);return (String)x;}
    static boolean flag(Map<String,Object> request,String key){return Boolean.TRUE.equals(request.get(key));}
    static int num(Map<String,Object> request,String key){return integer(request.get(key));}
    static List<Object> list(Map<String,Object> root,String key){Object x=root.get(key);require(x instanceof List,"存檔不支援欄位: "+key);return arr(x);}
    static boolean same(Object a,Object b){return Json.saveStringify(a).equals(Json.saveStringify(b));}
    static void experimental(Map<String,Object> r){require(flag(r,"experimental"),"此操作需先開啟進階實驗選項");}
    static Map<String,String> run(String text,Map<String,Object> request,ReferenceLibrary library,boolean character){
        Map<String,Object> root=obj(Json.value(Json.parse(text)));Map<String,Object> before=obj(copy(root));
        int version=root.containsKey("version")?integer(root.get("version")):0;String action=str(request,"action");
        if(action.equals("multi")){
            Object operations=request.get("operations");require(operations instanceof List,"批量操作需提供清單");List<Object> items=arr(operations);boolean petOnly=items.stream().allMatch(item->item instanceof Map&&"pet-talent".equals(obj(item).get("action")));int limit=petOnly?PetCodec.MAX_TALENTS:128;require(!items.isEmpty()&&items.size()<=limit,petOnly?"寵物批量操作只接受 1 至 4096 筆":"批量操作只接受 1 至 128 筆");String working=text;
            if(petOnly){
                require(character,"請選擇角色");Map<Integer,PetCodec.TalentEditor> editors=new LinkedHashMap<>();Set<String> known=petIds(library,version);
                for(Object item:items){Map<String,Object> child=new LinkedHashMap<>(obj(item));if(!child.containsKey("experimental"))child.put("experimental",flag(request,"experimental"));petOperation(root,child,known,editors);}
                finishPets(root,editors);Map<String,String> patches=new LinkedHashMap<>();for(String key:before.keySet())if(!same(before.get(key),root.get(key)))patches.put("/"+Json.escapePath(key),Json.saveStringify(root.get(key)));return patches;
            }
            for(Object item:items){Map<String,Object> child=new LinkedHashMap<>(obj(item));require(!str(child,"action").equals("multi"),"批量操作不可巢狀");if(!child.containsKey("experimental"))child.put("experimental",flag(request,"experimental"));for(var patch:run(working,child,library,character).entrySet())working=Json.replace(working,patch.getKey(),patch.getValue());}
            Map<String,Object> after=obj(Json.value(Json.parse(working)));Map<String,String> patches=new LinkedHashMap<>();for(String key:before.keySet())if(!same(before.get(key),after.get(key)))patches.put("/"+Json.escapePath(key),Json.saveStringify(after.get(key)));return patches;
        }
        switch(action){
            case "item-id" -> {
                require(character,"請選擇角色");experimental(request);
                List<Object> inv=list(root,"inventory"),names=list(root,"inventoryObjectNames"),aux=list(root,"inventoryAuxData");
                int slot=num(request,"slot"),id=num(request,"objectID"),amount=num(request,"amount");
                require(slot>=0&&slot<inv.size()&&slot<names.size()&&slot<aux.size(),"格號超出範圍");
                Map<String,Object> item=obj(inv.get(slot));int previous=integer(item.get("objectID"));
                require(previous>0,"空格不可建立物品或修改數量");require(id>0,"物品 ID 需為正整數");require(amount>0,"數量需為正整數");
                if(id!=previous){
                    // Item-specific payloads must not be carried across an identity change.
                    Map<String,Object> extra=obj(aux.get(slot));require(extra.get("data") instanceof String,"物品附加資料格式錯誤");
                    if(integer(item.get("variation"))!=0){int count=integer(item.getOrDefault("variationUpdateCount",BigDecimal.ZERO));require(count<Integer.MAX_VALUE,"變體更新序號已達上限");item.put("variationUpdateCount",BigDecimal.valueOf(count+1L));}
                    item.put("objectID",BigDecimal.valueOf(id));item.put("variation",BigDecimal.ZERO);names.set(slot,"");extra.put("data","");
                }
                item.put("amount",BigDecimal.valueOf(amount));
            }
            case "item-properties" -> {
                require(character,"請選擇角色");List<Object> inv=list(root,"inventory");int slot=num(request,"slot");require(slot>=0&&slot<inv.size(),"格號超出範圍");Map<String,Object> item=obj(inv.get(slot));require(integer(item.get("objectID"))>0,"空格不可建立物品或修改數量");
                if(request.containsKey("amount")){int amount=num(request,"amount");require(amount>0,"數量需為正整數");item.put("amount",BigDecimal.valueOf(amount));}
                if(request.containsKey("variation")){int variation=num(request,"variation");int old=integer(item.get("variation"));if(old!=variation){experimental(request);int count=integer(item.getOrDefault("variationUpdateCount",BigDecimal.ZERO));require(count<Integer.MAX_VALUE,"變體更新序號已達上限");item.put("variation",BigDecimal.valueOf(variation));item.put("variationUpdateCount",BigDecimal.valueOf(count+1L));}}
                if(request.containsKey("locked")){require(request.get("locked") instanceof Boolean,"鎖定狀態需為布林值");list(root,"lockedObjects").set(slot,request.get("locked"));}
            }
            case "skill" -> {
                require(character,"請選擇角色");int id=num(request,"id"),xp=num(request,"value");require(xp>=0,"經驗不可為負數");
                ReferenceLibrary.Sample sample=library.samples.values().stream().filter(s->s.kind().equals("skill")&&s.version()==version&&integer(obj(Json.value(Json.parse(s.raw()))).get("skillID"))==id).findFirst().orElseThrow(()->new IllegalArgumentException("此版本沒有該技能的來源樣本"));
                List<Object> skills=list(root,"skills");Map<String,Object> entry=skills.stream().map(EditOperations::obj).filter(x->integer(x.get("skillID"))==id).findFirst().orElse(null);if(entry==null){entry=obj(Json.value(Json.parse(sample.raw())));skills.add(entry);}entry.put("value",BigDecimal.valueOf(xp));
            }
            case "skill-all" -> {
                require(character,"請選擇角色");int xp=num(request,"value");require(xp>=0,"經驗不可為負數");List<Object> skills=list(root,"skills");Set<Integer> selected=null;
                if(request.containsKey("ids")){
                    require(request.get("ids") instanceof List,"技能選取需提供 ID 陣列");List<Object> ids=arr(request.get("ids"));require(!ids.isEmpty()&&ids.size()<=128,"批量操作只接受 1 至 128 筆");selected=new HashSet<>();Set<Integer> existing=new HashSet<>();for(Object skill:skills)existing.add(integer(obj(skill).get("skillID")));
                    for(Object id:ids){int value=integer(id);require(existing.contains(value),"只能選取目前角色既有的技能 ID");require(selected.add(value),"技能選取不可包含重複 ID");}
                }
                for(Object skill:skills)if(selected==null||selected.contains(integer(obj(skill).get("skillID"))))obj(skill).put("value",BigDecimal.valueOf(xp));
            }
            case "talent" -> {
                require(character,"請選擇角色");int id=num(request,"id");List<Object> points=arr(Json.value(Json.parse(str(request,"raw"))));
                int max=GameRules.nodeCount(id);
                if(max==0)max=library.samples.values().stream().filter(s->s.kind().equals("talent")&&s.version()==version&&integer(obj(Json.value(Json.parse(s.raw()))).get("skillTreeID"))==id).mapToInt(s->arr(obj(Json.value(Json.parse(s.raw()))).get("points")).size()).max().orElse(0);
                require(max>0&&points.size()<=max,"天賦節點超出目前遊戲定義範圍");for(Object x:points)require(integer(x)>=0&&integer(x)<=5,"天賦點僅接受 0 至 5");
                // Preserve user allocation; the UI warns about the game's overspend reset.
                List<Object> talents=list(root,"skillTalentTreeDatas");Map<String,Object> entry=talents.stream().map(EditOperations::obj).filter(x->integer(x.get("skillTreeID"))==id).findFirst().orElse(null);if(entry==null){entry=new LinkedHashMap<>(Map.of("skillTreeID",BigDecimal.valueOf(id)));talents.add(entry);}entry.put("points",points);
            }
            case "soul" -> {
                require(character,"請選擇角色");int id=num(request,"id");require(library.observed("collectedSouls",version).contains(id),"此版本沒有該靈魂的來源樣本");
                List<Object> owned=list(root,"collectedSouls"),disabled=list(root,"disabledSoulPowers");owned.removeIf(x->integer(x)==id);disabled.removeIf(x->integer(x)==id);
                if(flag(request,"owned")){owned.add(BigDecimal.valueOf(id));if(!flag(request,"enabled"))disabled.add(BigDecimal.valueOf(id));}
                root.put("hasUnlockedSouls",!owned.isEmpty());
            }
            case "record" -> {
                require(character,"請選擇角色");String field=str(request,"field");require(Set.of("completedTutorials","discoveredBiomes").contains(field),"不支援的紀錄欄位");List<Object> values=arr(Json.value(Json.parse(str(request,"raw"))));Set<Integer> observed=library.observed(field,version);for(Object x:values)require(observed.contains(integer(x)),"紀錄 ID 尚無同版本依據");root.put(field,values);
            }
            case "condition" -> {
                require(character,"請選擇角色");experimental(request);List<Object> conditions=list(root,"conditionsList");String mode=str(request,"mode");require(Set.of("add","edit","remove","clear").contains(mode),"不支援的狀態效果操作");
                if(mode.equals("add"))conditions.add(ConditionCatalog.create(version,num(request,"id"),str(request,"Value"),str(request,"Duration")));
                else if(mode.equals("clear"))conditions.clear();
                else {int index=num(request,"index");require(index>=0&&index<conditions.size(),"狀態效果序號錯誤");if(mode.equals("remove"))conditions.remove(index);else {
                    Map<String,Object> entry=obj(conditions.get(index));for(String k:List.of("Value","Duration","Timer"))if(request.containsKey(k)){Object value=Json.value(Json.parse(str(request,k)));if(k.equals("Duration")&&value instanceof Json.NonFinite f)require(f.token().equals("Infinity"),"Duration 只接受正 Infinity");else{require(value instanceof BigDecimal,"狀態數值必須是有限數字");require(((BigDecimal)value).abs().compareTo(new BigDecimal("1e12"))<=0,"狀態數值過大");if(k.equals("Duration"))require(((BigDecimal)value).signum()>=0,"持續時間不可為負數");}entry.put(k,value);}
                }}
            }
            case "pet-talent" -> {
                require(character,"請選擇角色");Map<Integer,PetCodec.TalentEditor> editors=new LinkedHashMap<>();petOperation(root,request,petIds(library,version),editors);finishPets(root,editors);
            }
            case "pet" -> {
                require(character,"請選擇角色");experimental(request);int slot=num(request,"slot");List<Object> aux=list(root,"inventoryAuxData"),inv=list(root,"inventory");require(slot>=0&&slot<aux.size(),"寵物格號錯誤");
                String auxRaw=Json.saveStringify(aux.get(slot)),key=str(request,"key"),raw=str(request,"raw");
                Map<String,Object> field=PetCodec.fields(auxRaw).stream().map(EditOperations::obj).filter(f->f.get("key").equals(key)).findFirst().orElseThrow(()->new IllegalArgumentException("不支援的寵物欄位"));
                if(field.get("type").equals("skin")){
                    int objectId=integer(obj(inv.get(slot)).get("objectID"));boolean known=false;
                    for(ReferenceLibrary.Sample s:library.samples.values())if(s.kind().equals("item")&&s.version()==version&&integer(obj(Json.value(Json.parse(s.raw()))).get("objectID"))==objectId)for(Object f:PetCodec.fields(s.aux()))if(obj(f).get("type").equals("skin")&&same(Json.value(Json.parse(raw)),Json.value(Json.parse(str(obj(f),"raw")))))known=true;
                    require(known,"只能使用同類寵物的已見皮膚模板");
                } else {int points=integer(Json.value(Json.parse(raw)));require(points>=0&&points<=(key.endsWith("/Points")?1:2147483647),"寵物數值超出範圍");}
                aux.set(slot,Json.value(Json.parse(PetCodec.patch(auxRaw,key,raw))));
            }
            case "advanced-root" -> {
                experimental(request);String field=str(request,"field");
                Set<String> allowed=character?Set.of("completedTutorials","discoveredBiomes","discoveredObjects2"):WORLD_ROOTS;
                require(allowed.contains(field)&&root.containsKey(field),"此欄位不開放結構編輯");root.put(field,Json.value(Json.parse(str(request,"raw"))));
            }
            default -> throw new IllegalArgumentException("未知修改操作");
        }
        Map<String,String> patches=new LinkedHashMap<>();for(String k:root.keySet())if(!same(root.get(k),before.get(k)))patches.put("/"+Json.escapePath(k),Json.saveStringify(root.get(k)));return patches;
    }
    static Set<String> petIds(ReferenceLibrary library,int version){Set<String> ids=new HashSet<>();for(Object option:PetTalents.options(library,version))ids.add((String)obj(option).get("id"));return ids;}
    static void petOperation(Map<String,Object> root,Map<String,Object> request,Set<String> known,Map<Integer,PetCodec.TalentEditor> editors){
        experimental(request);int slot=num(request,"slot");List<Object> aux=list(root,"inventoryAuxData"),inv=list(root,"inventory");require(slot>=0&&slot<aux.size()&&slot<inv.size(),"寵物格號錯誤");require(integer(obj(inv.get(slot)).get("objectID"))>0,"空格無寵物可修改");
        PetCodec.TalentEditor editor=editors.computeIfAbsent(slot,i->new PetCodec.TalentEditor(Json.saveStringify(aux.get(i))));String key=str(request,"key"),mode=str(request,"mode");
        if(mode.equals("set-counts")){require(request.get("counts") instanceof List,"分組筆數需提供清單");editor.counts(key,arr(request.get("counts")),known);return;}
        if(mode.equals("clear")||mode.equals("remove-many")){List<Integer> indices=new ArrayList<>();if(mode.equals("remove-many")){require(request.get("indices") instanceof List,"刪除清單需提供格號陣列");for(Object index:arr(request.get("indices")))indices.add(integer(index));}editor.remove(key,indices,mode.equals("clear"));return;}
        String id=mode.equals("remove")?"":PetCodec.talentId(str(request,"id"));if(!mode.equals("remove"))require(known.contains(id),"請選擇已知的寵物增益種類");editor.patch(key,mode,mode.equals("add")?0:num(request,"index"),id,mode.equals("remove")?0:num(request,"points"));
    }
    static void finishPets(Map<String,Object> root,Map<Integer,PetCodec.TalentEditor> editors){List<Object> aux=list(root,"inventoryAuxData");for(var e:editors.entrySet())aux.set(e.getKey(),Json.value(Json.parse(e.getValue().finish())));}
    static void validate(Json.Node original,Json.Node next,Set<String> touched,String kind){
        Map<String,Json.Node> old=original.object(),now=next.object();require(old.keySet().equals(now.keySet()),"不可新增或刪除未定義的根欄位");
        boolean character=kind.equals("character");
        for(String field:touched){
            require(character?CHARACTER_ROOTS.contains(field)||field.matches("characterCustomization(New)?"):kind.equals("generation")||WORLD_ROOTS.contains(field),"不支援的修改類別: "+field);
            Object a=Json.value(old.get(field)),b=Json.value(now.get(field));require((a instanceof Map)==(b instanceof Map)&&(a instanceof List)==(b instanceof List),"欄位容器型別不可變更: "+field);
            if(!(a instanceof List||a instanceof Map))require(old.get(field).type().equals(now.get(field).type()),"欄位型別不可變更: "+field);
        }
        if(character){
            if(touched.contains("lastActiveSession")){
                require(InventorySession.required(touched),"背包載入狀態只能隨背包修改同步更新");
                require(same(Json.value(now.get("lastActiveSession")),Json.value(Json.parse(InventorySession.cleared(old.get("lastActiveSession"))))),"背包載入狀態只能清除");
            }
            if(touched.contains("skills"))uniqueIds(now.get("skills"),"skillID",false);
            if(touched.contains("skillTalentTreeDatas")){uniqueIds(now.get("skillTalentTreeDatas"),"skillTreeID",false);for(Json.Node tree:now.get("skillTalentTreeDatas").array())for(Json.Node point:tree.get("points").array())require(ReferenceLibrary.intOf(point)>=0&&ReferenceLibrary.intOf(point)<=5,"天賦點錯誤");}
            for(String field:List.of("collectedSouls","disabledSoulPowers","completedTutorials","discoveredBiomes"))if(touched.contains(field))uniqueIds(now.get(field),"",true);
            if(touched.contains("collectedSouls")||touched.contains("disabledSoulPowers")){Set<Integer> owned=new HashSet<>();for(Json.Node n:now.get("collectedSouls").array())owned.add(ReferenceLibrary.intOf(n));for(Json.Node n:now.get("disabledSoulPowers").array())require(owned.contains(ReferenceLibrary.intOf(n)),"停用清單包含尚未擁有的靈魂");}
            if(touched.stream().anyMatch(Set.of("inventory","inventoryObjectNames","inventoryAuxData","lockedObjects")::contains)){
                int size=now.get("inventory").array().size();for(String f:List.of("inventoryObjectNames","inventoryAuxData","lockedObjects"))require(now.get(f)!=null&&now.get(f).array().size()==size,"背包關聯陣列長度不符");
                require(size==old.get("inventory").array().size(),"本版不擴張物品總格數");
                for(int i=0;i<size;i++){Json.Node item=now.get("inventory").array().get(i);int id=ReferenceLibrary.intOf(item.get("objectID")),amount=ReferenceLibrary.intOf(item.get("amount"));Json.Node previous=old.get("inventory").array().get(i);int previousId=ReferenceLibrary.intOf(previous.get("objectID"));require(id==previousId||(previousId>0&&id>0),"不可在空格新增物品或清空物品格");Object name=now.get("inventoryObjectNames").array().get(i).value;require(name.equals(old.get("inventoryObjectNames").array().get(i).value)||(previousId>0&&name.equals("")),"不可更換物品名稱");if(id!=previousId)require(now.get("inventoryAuxData").array().get(i).get("data").string().isEmpty(),"更換物品 ID 需清除舊附加資料");if(id==0)require(same(Json.value(item),Json.value(previous)),"空格不可新增物品或屬性");if(!same(Json.value(item),Json.value(old.get("inventory").array().get(i))))require(id>=0&&amount>=0&&(id==0||amount>0),"物品 ID 或數量錯誤");require(now.get("inventoryObjectNames").array().get(i).value instanceof String,"物品名稱型別錯誤");require(now.get("lockedObjects").array().get(i).value instanceof Boolean,"鎖定欄位型別錯誤");Json.Node aux=now.get("inventoryAuxData").array().get(i);require(ReferenceLibrary.intOf(aux.get("index"))>=0&&aux.get("data").value instanceof String,"物品附加資料格式錯誤");}
            }
            if(touched.contains("characterType"))require(Set.of(0,1,2).contains(ReferenceLibrary.intOf(now.get("characterType"))),"角色模式只接受 0 一般, 1 硬核, 2 休閒");
            if(touched.contains("conditionsList"))for(Json.Node entry:now.get("conditionsList").array()){require(entry.value instanceof Map,"狀態效果格式錯誤");ReferenceLibrary.intOf(entry.get("Id"));for(String k:List.of("Value","Duration","Timer"))require(entry.get(k)!=null&&(entry.get(k).value instanceof BigDecimal||entry.get(k).value instanceof Json.NonFinite),"狀態效果缺少數值欄位");}
        }else if(kind.equals("world")){
            if(touched.contains("mode"))require(Set.of(0,1,2,4).contains(ReferenceLibrary.intOf(now.get("mode"))),"世界模式錯誤");
            for(String f:List.of("iconIndex","bossesKilled","nextNewContentBundle","worldGenerationType"))if(touched.contains(f))require(ReferenceLibrary.intOf(now.get(f))>=0,"欄位需為非負整數: "+f);
            for(String f:List.of("activatedCrystals","activatedContentBundles"))if(touched.contains(f))uniqueIds(now.get(f),"",true);
            if(touched.contains("creationDate"))for(String k:List.of("year","month","day")){int v=ReferenceLibrary.intOf(now.get("creationDate").get(k));require(v>=0&&v<=9999,"日期欄位超出範圍");}
            if(touched.contains("worldGenerationSettings"))for(Json.Node n:now.get("worldGenerationSettings").array()){require(ReferenceLibrary.intOf(n.get("type"))>=0,"生成類型錯誤");int level=ReferenceLibrary.intOf(n.get("level"));require(level>=0&&level<=4,"生成等級只接受已見 0 至 4");}
            for(String f:List.of("viewedContentBundles","activatedContentBundleAddresses"))if(touched.contains(f))for(Json.Node n:now.get(f).array())for(String k:List.of("m_low","m_high"))try{((BigDecimal)n.get(k).value).longValueExact();}catch(Exception e){throw new IllegalArgumentException("內容包識別碼必須為 64 位元整數");}
        }
    }
    static void uniqueIds(Json.Node node,String key,boolean scalar){Set<Integer> ids=new HashSet<>();for(Json.Node entry:node.array()){int id=ReferenceLibrary.intOf(scalar?entry:entry.get(key));require(id>=0&&ids.add(id),"清單 ID 重複或無效");}}
}
