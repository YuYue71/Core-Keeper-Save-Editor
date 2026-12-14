import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class EditorTest {
    private static int checks;
    private static void check(boolean condition,String message) { checks++; if(!condition) throw new AssertionError(message); }
    private static void rejects(Runnable task,String message) { boolean rejected=false;try { task.run(); } catch(IllegalArgumentException e) { rejected=true; }check(rejected,message); }
    @SuppressWarnings("unchecked") private static Map<String,Object> map(Object v) { return (Map<String,Object>)v; }
    private static long revision(Object view) { return ((Number)map(view).get("revision")).longValue(); }
    private static List<Json.Node> edits(String path,String raw) { return Json.parse(Json.stringify(List.of(Map.of("path",path,"raw",raw)))).array(); }
    public static void main(String[] args) throws Exception {
        String original="\uFEFF{ \"name\":\"測試\\u540d\",\"mode\":2,\"unknown\":900719925474099312345,\"arr\":[1.2300, -0, Infinity, -Infinity, NaN],\"version\":1 }\r\n";
        Json.Node parsed=Json.parse(original);
        check(parsed.get("name").string().equals("測試名"),"unicode decoding");
        check(Json.parse(Json.quote("測試😀")).string().equals("測試😀"),"surrogate encoding roundtrip");
        rejects(()->Json.parse("{\"x\":1,\"x\":2}"),"duplicate keys");
        rejects(()->Json.parse("[1,]"),"trailing comma");rejects(()->Json.parse("01"),"invalid number");rejects(()->Json.parse("\"a\nb\""),"control chars");
        Path fixture=Files.createTempDirectory("core-keeper-editor-test-");
        Path root=fixture.resolve("account");Files.createDirectories(root.resolve("saves"));Files.createDirectories(root.resolve("worldinfos"));
        Path world=root.resolve("worldinfos/0.worldinfo");Files.writeString(world,original,StandardCharsets.UTF_8);
        String character="{\"version\":18,\"characterCustomization\":{\"name\":\"舊名\"},\"characterCustomizationNew\":{\"name\":\"舊名\"},\"health\":50,\"maxHealth\":100,\"coinAmount\":10,\"inventory\":[{\"objectID\":6,\"amount\":182,\"variation\":0},{\"objectID\":0,\"amount\":0}],\"skills\":[{\"skillID\":10,\"value\":12}],\"privateUnknown\":12345678901234567890}";
        Files.writeString(root.resolve("saves/0.json"),character,StandardCharsets.UTF_8);
        SaveService svc=new SaveService(fixture.resolve("app"),root);
        Object view=svc.open("worldinfos/0.worldinfo");
        check(Arrays.equals(svc.output(),original.getBytes(StandardCharsets.UTF_8)),"no-change byte roundtrip including BOM and huge numbers");
        long rev=revision(view);view=svc.edit(rev,edits("/mode","0"));
        check(new String(svc.output(),StandardCharsets.UTF_8).equals(original.replace("\"mode\":2","\"mode\":0")),"only selected token changes");
        rejects(()->svc.edit(rev,edits("/mode","1")),"stale revision rejected");
        long current=revision(view);rejects(()->svc.edit(current,edits("/mode","3")),"invalid mode rejected");
        rejects(()->svc.edit(current,edits("/unknown","1")),"unknown field readonly");
        rejects(()->svc.edit(current,edits("/name","\"\\uD800\"")),"invalid surrogate rejected");
        var exported=map(svc.save(current,false));check(Files.readString(world).equals(original),"export leaves source unchanged");check(Files.isRegularFile(Path.of(exported.get("path").toString())),"export exists");
        Files.writeString(world,original+" ");
        try { svc.save(current,true);throw new AssertionError("external overwrite was accepted"); } catch(IllegalArgumentException e) { check(true,"external overwrite rejected"); }
        Files.writeString(world,original);
        if(!SaveService.gameRunning()) {
            var result=map(svc.save(current,true));check(Json.parse(Files.readString(world)).get("mode").value.toString().equals("0"),"apply writes mode");
            var backups=(List<?>)map(svc.backups()).get("backups");check(backups.size()==1,"backup created");
            String backup=map(backups.get(0)).get("key").toString();
            try { svc.restore(backup,"wrong");throw new AssertionError("stale restore accepted"); } catch(IllegalArgumentException e) { check(true,"restore hash checked"); }
            svc.restore(backup,map(map(result.get("document"))).get("sourceHash").toString());
            check(Arrays.equals(Files.readAllBytes(world),original.getBytes(StandardCharsets.UTF_8)),"restore exact original bytes");
            check(((List<?>)map(svc.backups()).get("backups")).size()==2,"pre-restore backup created");
        } else System.out.println("SKIP apply/restore: Core Keeper is running");
        svc.reset(revision(svc.view()),"");view=svc.open("saves/0.json");
        view=svc.edit(revision(view),edits("/@name",Json.quote("新名字😀")));
        Json.Node renamed=Json.parse(new String(svc.output(),StandardCharsets.UTF_8));
        check(renamed.get("characterCustomization").get("name").string().equals("新名字😀"),"old name synchronized");
        check(renamed.get("characterCustomizationNew").get("name").string().equals("新名字😀"),"new name synchronized");
        long editRev=revision(view);
        rejects(()->svc.edit(editRev,edits("/coinAmount","2147483648")),"integer overflow rejected");
        rejects(()->svc.edit(editRev,edits("/inventory/0/objectID","999")),"item ID readonly");
        rejects(()->svc.edit(editRev,edits("/characterCustomization/name",Json.quote("bypass"))),"raw name field readonly");
        rejects(()->svc.edit(editRev,edits("/inventory/1/amount","3")),"empty slot readonly");
        rejects(()->svc.edit(editRev,edits("/inventory/0/amount","0")),"zero item quantity rejected");
        rejects(()->svc.edit(editRev,edits("/coinAmount","\"20\"")),"type mismatch rejected");
        var batch=Json.parse("[{\"path\":\"/coinAmount\",\"raw\":\"25\"},{\"path\":\"/inventory/0/objectID\",\"raw\":\"1\"}]").array();
        rejects(()->svc.edit(editRev,batch),"invalid batch rejected");check(Json.parse(new String(svc.output(),StandardCharsets.UTF_8)).get("coinAmount").value.toString().equals("10"),"batch leaves no partial change");
        view=svc.edit(editRev,edits("/health","101"));rejects(()->svc.output(),"health constraint validated before export");
        long healthRevision=revision(view);rejects(()->svc.edit(healthRevision,edits("/maxHealth","101")),"derived max health snapshot is read-only");view=svc.edit(healthRevision,edits("/health","100"));check(svc.output().length>0,"current health within saved cap is valid");
        if(args.length>0) {
            Path real=Path.of(args[0]);SaveService realSvc=new SaveService(fixture.resolve("readonly-app"),real);
            for(Object entry:(List<?>)map(realSvc.catalog()).get("files")) {
                var file=map(entry);check(!file.containsKey("error"),"real save parses: "+file.get("id")+" / "+file.get("error"));realSvc.open(file.get("id").toString());
                check(Arrays.equals(realSvc.output(),Files.readAllBytes(real.resolve(file.get("id").toString()))),"real save unchanged roundtrip: "+file.get("id"));
                if(file.get("kind").equals("character")) {
                    Object originalView=realSvc.view();
                    Object renamedView=realSvc.edit(revision(originalView),edits("/@name",Json.quote("測試A😀")));
                    check(map(renamedView).get("changeCount") instanceof Number,"real fixed UTF-8 name can be edited");
                    check(new String(realSvc.output(),StandardCharsets.UTF_8).contains("utf8LengthInBytes"),"fixed name structure preserved");
                    long nameRevision=revision(renamedView);
                    rejects(()->realSvc.edit(nameRevision,edits("/@name",Json.quote("測試名稱超過三十個位元組會拒絕"))),"fixed name byte capacity checked");
                    String changedNamePath=((List<?>)map(renamedView).get("rows")).stream().map(EditorTest::map).filter(r->r.get("changed").equals(true)&&r.get("path").toString().startsWith("/characterCustomization")).findFirst().orElseThrow().get("path").toString();
                    realSvc.reset(nameRevision,changedNamePath);
                    check(Arrays.equals(realSvc.output(),Files.readAllBytes(real.resolve(file.get("id").toString()))),"real name reset exact roundtrip");
                }
            }
        }
        System.out.println("PASS "+checks+" checks. Isolated fixture: "+fixture);
    }
}
