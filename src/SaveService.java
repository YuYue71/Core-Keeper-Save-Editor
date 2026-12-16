import java.io.*;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.util.*;
import static java.nio.file.StandardCopyOption.*;
import static java.nio.file.StandardOpenOption.*;

final class SaveService {
    private static final long MAX_FILE=16*1024*1024;
    private final Path home;
    private Path root;
    private final Map<String,Path> files=new LinkedHashMap<>();
    private String activeId, source, sourceHash;
    private Json.Node document;
    private Map<String,Json.Node> leaves;
    private List<NameCodec.Field> nameFields=List.of();
    private final Map<String,String> changes=new LinkedHashMap<>();
    private long revision;
    private ReferenceLibrary library;
    private Map<String,Json.Node> viewingLeaves;
    SaveService(Path home,Path root) throws IOException { this.home=home.toAbsolutePath().normalize(); Files.createDirectories(this.home.resolve("data/backups")); if(root!=null)setRoot(root); }
    synchronized Object setRoot(Path path) throws IOException {
        Path candidate=path.toRealPath();
        if(candidate.getFileName().toString().equals("saves")) candidate=candidate.getParent();
        if(!Files.isDirectory(candidate.resolve("saves")) || !Files.isDirectory(candidate.resolve("worldinfos"))) throw new IllegalArgumentException("請選擇包含 saves 與 worldinfos 的帳號資料夾");
        if(!changes.isEmpty()) throw new IllegalArgumentException("請先匯出, 套用或還原目前修改");
        root=candidate; activeId=null; revision++; library=new ReferenceLibrary(root); return catalog();
    }
    synchronized Object catalog() throws IOException {
        files.clear(); List<Object> list=new ArrayList<>();
        if(root==null)return Map.of("root","","files",list,"candidates",SaveLocations.accounts().stream().map(Path::toString).toList(),"message","請選擇帳號存檔資料夾. 若有多個帳號, 請選擇要編輯的帳號.");
        for(String folder:List.of("saves","worldinfos","worldgenparams")) {
            if(!Files.isDirectory(root.resolve(folder)))continue;
            try(var paths=Files.list(root.resolve(folder))) {
                for(Path p:paths.sorted(Comparator.comparing(x->x.getFileName().toString())).toList()) {
                    String name=p.getFileName().toString();
                    if(!name.matches(!folder.equals("worldinfos")?"[0-9]+\\.json":"[0-9]+\\.worldinfo")) continue;
                    String id=folder+"/"+name; Map<String,Object> row=new LinkedHashMap<>();
                    row.put("id",id); row.put("file",name); row.put("kind",folder.equals("saves")?"character":folder.equals("worldinfos")?"world":"generation");
                    try {
                        checked(p); Json.Node n=Json.parse(read(p));
                        if(!(n.value instanceof Map)) throw new IllegalArgumentException("根節點必須是物件");
                        String display=name;
                        Json.Node custom=n.get("characterCustomizationNew");
                        if(custom==null) custom=n.get("characterCustomization");
                        if(folder.equals("saves") && custom!=null && custom.get("name")!=null) display=NameCodec.inspect(n.get("characterCustomizationNew")!=null?"/characterCustomizationNew/name":"/characterCustomization/name",custom.get("name"),Json.flatten(n)).text();
                        if(folder.equals("worldinfos") && n.get("name")!=null) display=n.get("name").string();
                        row.put("name",display); row.put("version",n.get("version")==null?null:n.get("version").value);
                        row.put("mode",n.get("mode")==null?null:n.get("mode").value);
                        row.put("modified",Files.getLastModifiedTime(p).toInstant().toString()); files.put(id,p);
                    } catch(Exception e) { row.put("name",name); row.put("error",e.getMessage()); }
                    list.add(row);
                }
            }
        }
        return Map.of("root",root.toString(),"files",list,"candidates",SaveLocations.accounts().stream().map(Path::toString).toList());
    }
    private Path checked(Path p) throws IOException {
        Path real=p.toRealPath();
        if(!real.startsWith(root) || Files.isSymbolicLink(p) || !Files.isRegularFile(real)) throw new IllegalArgumentException("拒絕帳號資料夾外的檔案或符號連結");
        if(Files.size(real)>MAX_FILE) throw new IllegalArgumentException("檔案超過 16 MB 限制");
        return real;
    }
    static String read(Path p) throws IOException {
        try { return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(Files.readAllBytes(p))).toString(); }
        catch(CharacterCodingException e) { throw new IllegalArgumentException("檔案不是有效的 UTF-8"); }
    }
    static String hash(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    synchronized Object open(String id) throws IOException {
        if(!changes.isEmpty()) throw new IllegalArgumentException("請先匯出, 套用或還原目前修改");
        Path p=files.get(id); if(p==null) throw new IllegalArgumentException("找不到存檔, 請重新掃描");
        checked(p); String text=read(p); Json.Node n=Json.parse(text);
        source=text; document=n; leaves=Json.flatten(n); sourceHash=hash(text.getBytes(StandardCharsets.UTF_8)); activeId=id; revision++;
        List<NameCodec.Field> names=new ArrayList<>();
        if(character())for(String key:List.of("characterCustomization","characterCustomizationNew")) { Json.Node custom=n.get(key);if(custom!=null && custom.get("name")!=null)names.add(NameCodec.inspect("/"+key+"/name",custom.get("name"),leaves)); }
        nameFields=names;
        library=new ReferenceLibrary(root);
        return view();
    }
    private String kind(){return activeId.startsWith("saves/")?"character":activeId.startsWith("worldinfos/")?"world":"generation";}
    private boolean character() { return activeId.startsWith("saves/"); }
    private boolean editable(String path) {
        Json.Node leaf=currentLeaves().get(path);
        if(leaf==null && !path.equals("/@name"))return false;
        if(leaf!=null && leaf.value instanceof Json.NonFinite)return false;
        if(kind().equals("generation"))return leaf!=null&&leaf.value instanceof BigDecimal;
        if(!character())return path.equals("/name")||path.equals("/mode")||path.matches("/(iconIndex|bossesKilled|nextNewContentBundle|worldGenerationType|seed|seedString)")||path.matches("/creationDate/(year|month|day)")||path.matches("/worldGenerationSettings/[0-9]+/level");
        return path.equals("/@name")||Set.of("/coinAmount","/health","/characterType","/hasPlayedOutro").contains(path)||path.matches("/lockedObjects/[0-9]+")||path.matches("/skills/[0-9]+/value")||path.matches("/skillTalentTreeDatas/[0-9]+/points/[0-9]+")||path.matches("/inventory/[0-9]+/amount")&&nonemptySlot(path);
    }
    private Map<String,Json.Node> currentLeaves(){return viewingLeaves!=null?viewingLeaves:Json.flatten(Json.parse(patchedSource()));}
    private boolean nonemptySlot(String path) {Json.Node n=currentLeaves().get(path.substring(0,path.lastIndexOf('/'))+"/objectID");return n!=null&&n.value instanceof BigDecimal id&&id.signum()>0;}
    private String hint(String path) {
        if(path.equals("/maxHealth"))return "上次保存的最大生命值, 遊戲會重新計算. 若要改變上限, 請在進階實驗的狀態效果調整已知生命加成";
        if(path.equals("/mode"))return "0 一般 / 1 困難 / 2 創造 / 4 休閒. 切換創造模式需遊戲內驗證";
        if(path.equals("/characterType"))return "0 一般 / 1 硬核 / 2 休閒. 角色死亡規則, 與世界模式分開. 舊版僅提供 0/1";
        if(path.equals("/@name"))return "同步新舊名稱, 依 UTF-8 位元組容量驗證";
        Map<String,Json.Node> current=currentLeaves();
        if(path.matches("/inventory/[0-9]+/amount")){String index=path.split("/")[2];Json.Node name=current.get("/inventoryObjectNames/"+index);return "物品格 "+index+(name==null?"":" / "+name.value)+". 包含背包與裝備位置, 位置用途尚未逐格確認";}
        if(path.matches("/skills/[0-9]+/value")){Json.Node id=current.get(path.replace("/value","/skillID"));return "技能 ID "+(id==null?"?":id.value)+", 原始經驗, 不是顯示等級";}
        if(path.startsWith("/skillTalentTreeDatas/"))return "已觀察點數 0 至 5. 節點條件與總點數需進遊戲驗證";
        if(kind().equals("generation"))return "實驗: 生成參數不會重建既有地形, 不代表一定影響未探索區域";
        if(!character()&&!path.equals("/name"))return "世界資訊/進度欄位. 修改旗標不會同步修改 world.gzip, 需遊戲內驗證";
        return editable(path)?"型別與數值範圍由後端驗證":"唯讀: 此欄位請使用對應的結構操作, 或尚未開放";
    }
    synchronized Object view() {
        requireOpen();String text=patchedSource();Json.Node current=Json.parse(text);Map<String,Json.Node> now=Json.flatten(current);viewingLeaves=now;List<Object> rows=new ArrayList<>();Set<String> paths=new LinkedHashSet<>(leaves.keySet());paths.addAll(now.keySet());
        for(String path:paths){Json.Node old=leaves.get(path),n=now.get(path);String original=old==null?"":source.substring(old.start,old.end),raw=n==null?"":text.substring(n.start,n.end);rows.add(Map.of("path",path,"type",n==null?old.type():n.type(),"raw",raw,"original",original,"editable",n!=null&&editable(path),"hint",hint(path),"changed",!raw.equals(original),"removed",n==null));}
        if(character()&&!nameFields.isEmpty()){
            NameCodec.Field field=nameFields.get(nameFields.size()-1);String name=NameCodec.inspect(field.prefix(),current.get(field.prefix().split("/")[1]).get("name"),now).text();
            rows.add(0,Map.of("path","/@name","type","string","raw",Json.quote(name),"original",Json.quote(field.text()),"editable",true,"hint",hint("/@name"),"changed",!name.equals(field.text())));
        }
        List<Object> groups=new ArrayList<>();for(var e:changes.entrySet())groups.add(Map.of("path",e.getKey(),"raw",e.getValue(),"original",ReferenceLibrary.raw(source,document.get(e.getKey().substring(1)))));
        Map<String,Object> result=new LinkedHashMap<>();result.put("id",activeId);result.put("kind",kind());result.put("version",current.get("version")==null?0:current.get("version").value);result.put("revision",revision);result.put("rows",rows);result.put("groups",groups);result.put("changeCount",changes.size());result.put("sourceHash",sourceHash);result.put("inventoryReload",changes.containsKey("/lastActiveSession"));result.put("talentBalances",GameRules.balances(current));viewingLeaves=null;return result;
    }
    private void requireOpen(){if(activeId==null)throw new IllegalArgumentException("請先選擇存檔");}
    private void requireRevision(long expected){requireOpen();if(revision!=expected)throw new IllegalArgumentException("工作階段已更新, 請重新載入畫面");}
    private void stage(Map<String,String> next,String path,String raw){
        String text=render(next);String updated=Json.replace(text,path,raw);Json.Node parsed=Json.parse(updated);
        next.clear();for(var entry:document.object().entrySet()){String key=entry.getKey();String old=ReferenceLibrary.raw(source,entry.getValue()),value=ReferenceLibrary.raw(updated,parsed.get(key));if(!old.equals(value))next.put("/"+key,value);}
    }
    synchronized Object edit(long expected,List<Json.Node> edits){
        return edit(expected,edits,false);
    }
    synchronized Object edit(long expected,List<Json.Node> edits,boolean experimental){
        requireRevision(expected);Map<String,String> next=new LinkedHashMap<>(changes);
        for(Json.Node item:edits){String path=item.get("path").string(),raw=item.get("raw").string();
            if(path.equals("/@name")&&character()&&!nameFields.isEmpty()){String name=validateName(raw);for(NameCodec.Field field:nameFields)for(var e:NameCodec.encode(field,name).entrySet())stage(next,e.getKey(),e.getValue());continue;}
            if(!editable(path))throw new IllegalArgumentException("欄位不可編輯: "+path);
            if((kind().equals("generation")||path.equals("/characterType")||kind().equals("world")&&!Set.of("/name","/mode").contains(path))&&!experimental)throw new IllegalArgumentException("此欄位需先開啟進階實驗選項");
            validate(path,raw);stage(next,path,raw);
        }
        prepareInventorySession(next);validateStructure(next);changes.clear();changes.putAll(next);revision++;return view();
    }
    synchronized Object operate(long expected,Map<String,Object> request)throws IOException{
        requireRevision(expected);ReferenceLibrary fresh=new ReferenceLibrary(root);Map<String,String> next=new LinkedHashMap<>(changes);
        if(!character())EditOperations.experimental(request);
        for(var e:EditOperations.run(patchedSource(),request,fresh,character()).entrySet())stage(next,e.getKey(),e.getValue());
        prepareInventorySession(next);validateStructure(next);changes.clear();changes.putAll(next);library=fresh;revision++;return view();
    }
    private void validate(String path,String raw){
        Json.Node original=Json.flatten(Json.parse(patchedSource())).get(path),value=Json.parse(raw);
        if(original==null||!original.type().equals(value.type())||!value.scalar())throw new IllegalArgumentException("欄位型別不符");
        if(value.value instanceof String)validateName(raw);
        if(value.value instanceof BigDecimal n){
            if(kind().equals("generation")){if(n.abs().compareTo(new BigDecimal("1e12"))>0)throw new IllegalArgumentException("參數超出範圍");if(path.equals("/globalSeed")||path.endsWith("/ResourceCount"))try{int count=n.intValueExact();if(path.endsWith("/ResourceCount")&&count<0)throw new ArithmeticException();}catch(ArithmeticException e){throw new IllegalArgumentException("種子/資源數量必須是有效的 32 位元整數");}return;}
            int v;try{v=n.intValueExact();}catch(ArithmeticException e){throw new IllegalArgumentException("數值必須是 32 位元整數");}
            if(path.equals("/mode")){if(!Set.of(0,1,2,4).contains(v))throw new IllegalArgumentException("世界模式只接受 0,1,2,4");}
            else if(path.equals("/characterType")){if(!Set.of(0,1,2).contains(v)||v==2&&ReferenceLibrary.intOf(document.get("version"))<18)throw new IllegalArgumentException("此版本不支援選定角色模式");}
            else if(path.startsWith("/skillTalentTreeDatas/")){if(v<0||v>5)throw new IllegalArgumentException("天賦點只接受 0 至 5");}
            else if(!path.equals("/seed")&&(v<0||path.equals("/maxHealth")&&v<1||path.startsWith("/inventory/")&&v<1))throw new IllegalArgumentException("數值不在允許範圍");
        }
    }
    private String validateName(String raw) {
        Json.Node value=Json.parse(raw);if(!(value.value instanceof String s)||s.isBlank()||s.codePointCount(0,s.length())>80||s.chars().anyMatch(c->c<32)||hasInvalidSurrogate(s))throw new IllegalArgumentException("名稱需為 1 至 80 字元, 且不可含控制字元或無效 Unicode");
        return (String)value.value;
    }
    private static boolean hasInvalidSurrogate(String s) {
        for(int i=0;i<s.length();i++) { char c=s.charAt(i); if(Character.isHighSurrogate(c)) { if(i+1>=s.length() || !Character.isLowSurrogate(s.charAt(++i))) return true; } else if(Character.isLowSurrogate(c)) return true; } return false;
    }
    synchronized Object reset(long expected,String path){
        requireRevision(expected);if(path.isEmpty())changes.clear();else if(path.equals("/@name")||path.startsWith("/characterCustomization")){changes.remove("/characterCustomization");changes.remove("/characterCustomizationNew");}else{
            String group=path.split("/")[1];Set<String> inventory=Set.of("inventory","inventoryObjectNames","inventoryAuxData","lockedObjects","lastActiveSession"),souls=Set.of("collectedSouls","disabledSoulPowers","hasUnlockedSouls");
            if(inventory.contains(group))inventory.forEach(k->changes.remove("/"+k));else if(souls.contains(group))souls.forEach(k->changes.remove("/"+k));else changes.remove("/"+group);
        }revision++;return view();
    }
    private void prepareInventorySession(Map<String,String> next){
        if(!character()||document.get("lastActiveSession")==null)return;
        next.remove("/lastActiveSession");
        if(next.keySet().stream().anyMatch(p->InventorySession.ROOTS.contains(p.substring(1)))){
            String cleared=InventorySession.cleared(document.get("lastActiveSession"));
            if(!EditOperations.same(Json.value(document.get("lastActiveSession")),Json.value(Json.parse(cleared))))next.put("/lastActiveSession",cleared);
        }
    }
    private String render(Map<String,String> replacements){StringBuilder b=new StringBuilder(source);replacements.entrySet().stream().sorted(Comparator.comparingInt((Map.Entry<String,String> e)->document.get(e.getKey().substring(1)).start).reversed()).forEach(e->{Json.Node n=document.get(e.getKey().substring(1));b.replace(n.start,n.end,e.getValue());});return b.toString();}
    private String patchedSource(){return render(changes);}
    private void validateStructure(Map<String,String> next){Set<String> touched=new LinkedHashSet<>();next.keySet().forEach(p->touched.add(p.substring(1)));EditOperations.validate(document,Json.parse(render(next)),touched,kind());}
    synchronized byte[] output(){
        requireOpen();validateStructure(changes);String result=patchedSource();Json.Node parsed=Json.parse(result);
        for(var e:document.object().entrySet())if(!changes.containsKey("/"+e.getKey())&&!ReferenceLibrary.raw(source,e.getValue()).equals(ReferenceLibrary.raw(result,parsed.get(e.getKey()))))throw new IllegalStateException("未修改欄位的原始內容比對失敗");
        if(character()&&(changes.containsKey("/health")||changes.containsKey("/maxHealth"))){Json.Node h=parsed.get("health"),m=parsed.get("maxHealth");if(h!=null&&m!=null&&((BigDecimal)h.value).compareTo((BigDecimal)m.value)>0)throw new IllegalArgumentException("目前生命不可超過最大生命");}
        return result.getBytes(StandardCharsets.UTF_8);
    }
    synchronized Object options()throws IOException{
        requireOpen();library=new ReferenceLibrary(root);int version=document.get("version")==null?0:ReferenceLibrary.intOf(document.get("version"));Map<String,Object> out=new LinkedHashMap<>();out.put("samples",library.publicSamples());out.put("conditionCatalogIds",character()?ConditionCatalog.ids(version):List.of());out.put("souls",library.observed("collectedSouls",version));out.put("talents",GameRules.talents());out.put("talentBalances",GameRules.balances(Json.parse(patchedSource())));out.put("tutorials",library.observed("completedTutorials",version));out.put("biomes",library.observed("discoveredBiomes",version));
        Json.Node n=Json.parse(patchedSource());List<Object> roots=new ArrayList<>();for(var entry:n.object().entrySet())roots.add(Map.of("field",entry.getKey(),"raw",ReferenceLibrary.raw(patchedSource(),entry.getValue())));out.put("roots",roots);
        List<Object> pets=new ArrayList<>();if(character()&&n.get("inventoryAuxData")!=null)for(int i=0;i<n.get("inventoryAuxData").array().size();i++){String aux=Json.saveStringify(Json.value(n.get("inventoryAuxData").array().get(i)));List<Object> fields=PetCodec.fields(aux);if(!fields.isEmpty())pets.add(Map.of("slot",i,"fields",fields,"talents",PetCodec.talents(aux)));}out.put("pets",pets);out.put("petTalentOptions",PetTalents.options(library,version));out.put("petTalentLimit",PetCodec.MAX_TALENTS);
        List<Object> skins=new ArrayList<>();for(ReferenceLibrary.Sample sample:library.samples.values())if(sample.kind().equals("item"))for(Object field:PetCodec.fields(sample.aux()))if(EditOperations.obj(field).get("type").equals("skin"))skins.add(Map.of("itemId",ReferenceLibrary.intOf(Json.parse(sample.raw()).get("objectID")),"version",sample.version(),"raw",EditOperations.obj(field).get("raw"),"source",sample.source()));out.put("skins",skins);return out;
    }
    static boolean gameRunning() {
        return ProcessHandle.allProcesses().anyMatch(p->p.info().command().map(c->{ String n=Path.of(c).getFileName().toString().toLowerCase(Locale.ROOT); return n.equals("corekeeper.exe") || n.equals("corekeeperserver.exe") || n.equals("corekeeper") || n.equals("corekeeperserver"); }).orElse(false));
    }
    private void writableState(Path path) throws IOException {
        if(gameRunning()) throw new IllegalArgumentException("偵測到 Core Keeper 正在執行, 請先關閉遊戲與伺服器");
        checked(path);
    }
    synchronized Object save(long expected,boolean apply) throws IOException {
        requireRevision(expected); byte[] bytes=output(); Path target=files.get(activeId);
        if(apply) {
            if(changes.isEmpty()) throw new IllegalArgumentException("目前沒有修改");
            writableState(target);
            if(!hash(Files.readAllBytes(target)).equals(sourceHash)) throw new IllegalArgumentException("原始存檔已被其他程式改寫. 請先匯出草稿, 再重新載入");
            String backup=backup(activeId,Files.readAllBytes(target));
            // Recheck after backup creation, before committing the replacement.
            if(!hash(Files.readAllBytes(target)).equals(sourceHash)) throw new IllegalArgumentException("備份期間來源已變更, 已取消寫入");
            atomicWrite(target,bytes); changes.clear(); open(activeId);
            return Map.of("message","已套用並建立備份", "backup",backup,"path",target.toString(),"document",view());
        }
        Path dir=home.resolve("exports"); Files.createDirectories(dir);
        Path exported=dir.resolve(UUID.randomUUID()+"-"+target.getFileName()); atomicWrite(exported,bytes);
        return Map.of("message","已匯出副本, 原始存檔未變更. 草稿仍保留", "path",exported.toString());
    }
    private String backup(String id,byte[] bytes) throws IOException {
        String key=UUID.randomUUID().toString(); Path dir=home.resolve("data/backups").resolve(key); Files.createDirectory(dir);
        atomicWrite(dir.resolve("original.bin"),bytes);
        atomicWrite(dir.resolve("meta.json"),Json.stringify(Map.of("id",id,"root",root.toString(),"time",Instant.now().toString(),"hash",hash(bytes))).getBytes(StandardCharsets.UTF_8));
        return key;
    }
    synchronized Object backups() throws IOException {
        List<Object> result=new ArrayList<>();
        try(var dirs=Files.list(home.resolve("data/backups"))) {
            for(Path dir:dirs.toList()) {
                if(!dir.getFileName().toString().matches("[a-f0-9-]{36}")) continue;
                try {
                    Json.Node meta=Json.parse(read(dir.resolve("meta.json")));
                    if(root==null||!meta.get("root").string().equals(root.toString())) continue;
                    result.add(Map.of("key",dir.getFileName().toString(),"id",meta.get("id").string(),"time",meta.get("time").string()));
                } catch(Exception ignored) { /* Incomplete backups are never offered for restore. */ }
            }
        }
        result.sort(Comparator.comparing(o->((Map<?,?>)o).get("time").toString()).reversed());
        return Map.of("backups",result);
    }
    synchronized Object restore(String key,String expectedHash) throws IOException {
        if(!changes.isEmpty()) throw new IllegalArgumentException("請先匯出或還原目前草稿");
        if(!key.matches("[a-f0-9-]{36}")) throw new IllegalArgumentException("備份識別碼無效");
        Path dir=home.resolve("data/backups").resolve(key); Json.Node meta=Json.parse(read(dir.resolve("meta.json")));
        if(!meta.get("root").string().equals(root.toString())) throw new IllegalArgumentException("備份屬於其他帳號資料夾");
        String id=meta.get("id").string(); Path target=files.get(id);
        if(target==null) throw new IllegalArgumentException("找不到對應的原始檔案");
        writableState(target); byte[] current=Files.readAllBytes(target);
        if(!hash(current).equals(expectedHash)) throw new IllegalArgumentException("來源已變更, 請重新開啟存檔後再還原");
        byte[] bytes=Files.readAllBytes(dir.resolve("original.bin"));
        if(!hash(bytes).equals(meta.get("hash").string())) throw new IllegalArgumentException("備份校驗失敗");
        Json.parse(new String(bytes,StandardCharsets.UTF_8)); backup(id,current);
        if(!hash(Files.readAllBytes(target)).equals(expectedHash)) throw new IllegalArgumentException("備份期間來源已變更, 已取消還原");
        atomicWrite(target,bytes); open(id); return Map.of("message","已還原備份, 還原前的版本也已備份","document",view());
    }
    static void atomicWrite(Path target,byte[] bytes) throws IOException {
        Path tmp=Files.createTempFile(target.getParent(),".ck-editor-",".tmp");
        try {
            try(FileChannel channel=FileChannel.open(tmp,WRITE,TRUNCATE_EXISTING)) { ByteBuffer buffer=ByteBuffer.wrap(bytes); while(buffer.hasRemaining()) channel.write(buffer); channel.force(true); }
            Files.move(tmp,target,ATOMIC_MOVE,REPLACE_EXISTING);
        } finally { Files.deleteIfExists(tmp); }
    }
}
