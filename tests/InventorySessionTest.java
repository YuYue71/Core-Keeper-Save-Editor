import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class InventorySessionTest {
    static int checks;
    static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    interface Work{void run()throws Exception;}
    static void reject(Work work,String label)throws Exception{boolean failed=false;try{work.run();}catch(IllegalArgumentException e){failed=true;}check(failed,label);}
    static Map<String,Object> obj(Object o){return EditOperations.obj(o);}
    static long rev(SaveService s){return ((Number)obj(s.view()).get("revision")).longValue();}
    static Json.Node current(SaveService s){return Json.parse(new String(s.output(),StandardCharsets.UTF_8));}
    static List<Json.Node> edit(String path,String raw){return Json.parse(Json.stringify(List.of(Map.of("path",path,"raw",raw)))).array();}
    static String session(){return "{\"Value\":{\"x\":1,\"y\":2,\"z\":4294967295,\"w\":4}}";}
    static boolean zero(Json.Node n){return n.get("Value").object().values().stream().allMatch(v->((java.math.BigDecimal)v.value).signum()==0);}
    public static void main(String[] args)throws Exception{
        String aux=PetTest.fixture(0,1);
        String source="{\"version\":18,\"characterGuid\":\"unchanged-guid\",\"characterCustomization\":{\"name\":\"Session fixture\"},\"coinAmount\":7,\"inventory\":[{\"objectID\":100,\"amount\":50,\"variation\":0}],\"inventoryObjectNames\":[\"Pet\"],\"inventoryAuxData\":["+aux+"],\"lockedObjects\":[false],\"lastActiveSession\":"+session()+"}";
        Path temp=Files.createTempDirectory("ck-inventory-session-");Path root=temp.resolve("account");Files.createDirectories(root.resolve("saves"));Files.createDirectories(root.resolve("worldinfos"));Path file=root.resolve("saves/0.json");Files.writeString(file,source);SaveService s=new SaveService(temp.resolve("app"),root);s.open("saves/0.json");
        s.edit(rev(s),edit("/coinAmount","8"));check(!zero(current(s).get("lastActiveSession")),"unrelated character edit leaves session intact");check(!obj(s.view()).get("inventoryReload").equals(true),"no reload for unrelated edit");s.reset(rev(s),"");
        s.edit(rev(s),edit("/inventory/0/amount","50"));check(!zero(current(s).get("lastActiveSession")),"no reload for identical inventory value");
        s.edit(rev(s),edit("/inventory/0/amount","51"));check(zero(current(s).get("lastActiveSession")),"inventory change clears matching marker");check(obj(s.view()).get("inventoryReload").equals(true),"reload surfaced to confirmation");check(current(s).get("characterGuid").string().equals("unchanged-guid"),"character identity preserved");check(Files.readString(file).equals(source),"original source untouched");
        s.reset(rev(s),"/lastActiveSession/Value/x");check(new String(s.output(),StandardCharsets.UTF_8).equals(source),"session reset restores whole inventory transaction");
        String key=obj(PetCodec.talents(aux).get(0)).get("key").toString();Map<String,Object> operation=Map.of("action","pet-talent","slot",0,"key",key,"mode","add","id",PetTalents.ENTRIES.get(1).id(),"points",1,"experimental",true);s.operate(rev(s),operation);
        check(zero(current(s).get("lastActiveSession")),"pet talent addition schedules inventory import");check(((List<?>)obj(s.options()).get("pets")).size()==1,"pet options survive import marker change");
        s.reset(rev(s),"/inventoryAuxData");check(new String(s.output(),StandardCharsets.UTF_8).equals(source),"pet reset restores marker and data");
        s.operate(rev(s),operation);s.edit(rev(s),edit("/coinAmount","9"));check(zero(current(s).get("lastActiveSession")),"unrelated edit retains pending inventory import");s.reset(rev(s),"/inventory");check(!zero(current(s).get("lastActiveSession"))&&current(s).get("coinAmount").value.toString().equals("9"),"inventory reset retains unrelated draft");s.reset(rev(s),"");
        s.edit(rev(s),edit("/inventory/0/amount","52"));s.edit(rev(s),edit("/inventory/0/amount","50"));check(new String(s.output(),StandardCharsets.UTF_8).equals(source),"reverting inventory scalar restores original marker");
        reject(()->s.edit(rev(s),edit("/lastActiveSession/Value/x","1")),"manual session edits not exposed");
        Json.Node original=Json.parse(source);Json.Node cleared=Json.parse(Json.replace(source,"/lastActiveSession",InventorySession.cleared(original.get("lastActiveSession"))));
        reject(()->EditOperations.validate(original,cleared,Set.of("lastActiveSession"),"character"),"standalone marker clear rejected");
        Json.Node altered=Json.parse(Json.replace(source,"/lastActiveSession/Value/x","1"));reject(()->EditOperations.validate(original,altered,Set.of("inventory","lastActiveSession"),"character"),"nonzero replacement marker rejected");
        reject(()->InventorySession.cleared(Json.parse("{\"Value\":{\"x\":4294967296,\"y\":0,\"z\":0,\"w\":0}}")),"uint32 overflow rejected");
        reject(()->InventorySession.cleared(Json.parse("{\"Value\":{\"x\":0.5,\"y\":0,\"z\":0,\"w\":0}}")),"fractional marker rejected");
        reject(()->InventorySession.cleared(Json.parse("{\"Value\":{\"x\":1}}")),"unknown marker shape rejected");
        s.edit(rev(s),edit("/inventory/0/amount","60"));s.save(rev(s),true);check(zero(Json.parse(Files.readString(file)).get("lastActiveSession")),"applied output contains zero marker");check(((List<?>)obj(s.backups()).get("backups")).size()==1,"apply creates original backup");
        s.edit(rev(s),edit("/inventory/0/amount","61"));check(obj(s.view()).get("inventoryReload").equals(false),"already invalid marker needs no extra change");
        System.out.println("PASS "+checks+" inventory session checks. Only isolated synthetic saves were written.");
    }
}
