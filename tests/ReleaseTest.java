import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public final class ReleaseTest {
    static int checks;
    static void check(boolean value,String label){checks++;if(!value)throw new AssertionError(label);}
    interface Work{void run()throws Exception;}
    static void reject(Work work,String label)throws Exception{boolean rejected=false;try{work.run();}catch(IllegalArgumentException e){rejected=true;}check(rejected,label);}
    static Map<String,Object> obj(Object o){return EditOperations.obj(o);}
    static long rev(SaveService s){return ((Number)obj(s.view()).get("revision")).longValue();}
    static String output(SaveService s){return new String(s.output(),StandardCharsets.UTF_8);}
    public static void main(String[] args)throws Exception{
        Path temp=Files.createTempDirectory("ck-release-");Path root=temp.resolve("account");Files.createDirectories(root.resolve("saves"));Files.createDirectories(root.resolve("worldinfos"));
        String aux=PetTest.fixture(0,1),key=obj(PetCodec.talents(aux).get(0)).get("key").toString(),id=PetTalents.ENTRIES.get(0).id();
        String source="{\"version\":18,\"characterGuid\":\"bulk-fixture\",\"characterCustomization\":{\"name\":\"User data 名稱\"},\"coinAmount\":10,\"health\":100,\"maxHealth\":100,\"skills\":[{\"skillID\":0,\"value\":100}],\"skillTalentTreeDatas\":[],\"conditionsList\":[{\"Id\":199,\"Value\":25,\"Duration\":Infinity,\"Timer\":0}],\"collectedSouls\":[1,2],\"disabledSoulPowers\":[],\"hasUnlockedSouls\":true,\"inventory\":[{\"objectID\":100,\"amount\":50,\"variation\":0}],\"inventoryObjectNames\":[\"Custom pet 名稱\"],\"inventoryAuxData\":["+aux+"],\"lockedObjects\":[false],\"lastActiveSession\":{\"Value\":{\"x\":1,\"y\":2,\"z\":3,\"w\":4}}}";
        Files.writeString(root.resolve("saves/0.json"),source);Files.writeString(root.resolve("worldinfos/0.worldinfo"),"{\"version\":1,\"name\":\"World\",\"mode\":0}");SaveService s=new SaveService(temp.resolve("app"),root);s.open("saves/0.json");
        check(((List<?>)obj(s.view()).get("rows")).stream().map(ReleaseTest::obj).filter(r->r.get("path").equals("/maxHealth")).noneMatch(r->Boolean.TRUE.equals(r.get("editable"))),"derived maximum health is read-only");
        reject(()->s.edit(rev(s),Json.parse("[{\"path\":\"/maxHealth\",\"raw\":\"200\"}]").array()),"maximum health snapshot cannot be directly edited");
        Map<String,Object> add=Map.of("action","pet-talent","slot",0,"key",key,"id",id,"points",1,"mode","add");
        s.operate(rev(s),Map.of("action","multi","experimental",true,"operations",Collections.nCopies(3,add)));
        List<?> pets=(List<?>)obj(s.options()).get("pets");check(((List<?>)obj(((List<?>)obj(pets.get(0)).get("talents")).get(0)).get("entries")).size()==12,"three pet talents added atomically");check(obj(s.view()).get("inventoryReload").equals(true),"bulk pet change schedules inventory reload");check(Files.readString(root.resolve("saves/0.json")).equals(source),"bulk does not touch actual source");
        String before=output(s);long revision=rev(s);List<Object> bad=List.of(add,Map.of("action","pet-talent","slot",0,"key",key,"id","{\"m_low\":1,\"m_high\":2}","points",1,"mode","add"));
        reject(()->s.operate(rev(s),Map.of("action","multi","experimental",true,"operations",bad)),"later invalid child rejects full batch");check(rev(s)==revision&&output(s).equals(before),"failed bulk retains revision and every original draft value");
        reject(()->s.operate(rev(s),Map.of("action","multi","operations",List.of())),"empty batch rejected");reject(()->s.operate(rev(s),Map.of("action","multi","operations",Collections.nCopies(129,add))),"oversized batch rejected");reject(()->s.operate(rev(s),Map.of("action","multi","operations",List.of(Map.of("action","multi","operations",List.of(add))))),"nested batch rejected");
        reject(()->s.operate(rev(s),Map.of("action","multi","operations",List.of(add))),"advanced opt-in required for batch children");
        s.operate(rev(s),Map.of("action","multi","experimental",true,"operations",List.of(Map.of("action","soul","id",1,"owned",true,"enabled",false),Map.of("action","soul","id",2,"owned",true,"enabled",false))));
        check(Json.parse(output(s)).get("disabledSoulPowers").array().size()==2,"multiple souls disabled in one draft revision");
        s.operate(rev(s),Map.of("action","multi","experimental",true,"operations",List.of(Map.of("action","condition","mode","edit","index",0,"Value","50","Duration","Infinity"),Map.of("action","skill-all","value",200))));
        check(Json.parse(output(s)).get("conditionsList").array().get(0).get("Value").value.toString().equals("50"),"bulk condition values updated");check(output(s).contains("Infinity"),"non-finite duration retained in bulk");
        reject(()->s.operate(rev(s),Map.of("action","condition","mode","unknown","index",0,"experimental",true)),"unknown condition mode rejected");
        s.reset(rev(s),"");check(output(s).equals(source),"bulk reset restores all source bytes and marker");s.open("worldinfos/0.worldinfo");reject(()->s.operate(rev(s),Map.of("action","skill-all","value",1,"experimental",true)),"skill-all cannot edit worlds");
        Path preferences=temp.resolve("preferences");check(Preferences.read(preferences).isEmpty(),"missing settings default to empty");check(!Files.exists(preferences.resolve("data/preferences.json")),"reading settings has no write side effect");
        Preferences.set(preferences,"root",root.toString());Preferences.set(preferences,"language","en");check(Preferences.read(preferences).get("root").equals(root.toString()),"language preference preserves source folder");Preferences.set(preferences,"root",temp.toString());check(Preferences.read(preferences).get("language").equals("en"),"source folder preference preserves language");
        reject(()->Preferences.set(preferences,"language","invalid"),"unsupported locale rejected");check(Preferences.read(preferences).get("language").equals("en"),"invalid preference does not overwrite settings");reject(()->Preferences.set(preferences,"path","arbitrary"),"unknown preference key rejected");
        System.out.println("PASS "+checks+" release checks. Only isolated synthetic data was written.");
    }
}
