import java.nio.file.*;
import java.util.*;

public final class PetTest {
    static int checks;
    static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    interface Work{void run()throws Exception;}
    static void rejects(Work work,String message)throws Exception{boolean rejected=false;try{work.run();}catch(IllegalArgumentException e){rejected=true;}check(rejected,message);}
    static Map<String,Object> obj(Object value){return EditOperations.obj(value);}
    static Map<String,Object> group(String aux){return obj(PetCodec.talents(aux).get(0));}
    static List<?> entries(String aux){return (List<?>)group(aux).get("entries");}
    static String fixture(int outerEscape,int innerEscape){
        String entry="{\"petTalentID\":"+PetTalents.ENTRIES.get(0).id()+",\"Points\":1,\"unknown\":9007199254740993}";
        Object talents=Map.of("stableTypeHash",new java.math.BigDecimal("9074756815463791098"),"data",Collections.nCopies(9,PetCodec.encode(Json.value(Json.parse(entry)),innerEscape)));
        Object outer=Map.of("prefabs",List.of(Map.of("types",List.of(talents,Map.of("data",List.of("unknown component"))))));
        return Json.stringify(Map.of("index",7,"data",PetCodec.encode(outer,outerEscape)));
    }
    static long rev(SaveService service){return ((Number)obj(service.view()).get("revision")).longValue();}
    public static void main(String[] args)throws Exception{
        String id=PetTalents.ENTRIES.get(1).id();check(PetTalents.ENTRIES.size()==37,"37 verified talent definitions");check(PetTalents.ENTRIES.stream().map(PetTalents.Entry::id).distinct().count()==37,"catalog IDs unique");
        for(int outer=0;outer<3;outer++)for(int inner=0;inner<3;inner++){
            String aux=fixture(outer,inner),key=group(aux).get("key").toString();String appended=PetCodec.patchTalent(aux,key,"add",0,id,1);
            check(entries(appended).size()==10,"extra entry survives nested encoding");check(obj(entries(appended).get(9)).get("id").equals(id),"64-bit talent ID preserved");check(appended.contains("9007199254740993")&&appended.contains("unknown component"),"unknown data preserved");
            String changed=PetCodec.patchTalent(appended,key,"edit",0,id,0);check(obj(entries(changed).get(0)).get("points").equals(0),"deactivation persisted");check(obj(entries(changed).get(0)).get("id").equals(id),"existing talent kind changed");
            String removed=PetCodec.patchTalent(changed,key,"remove",9,"",0);check(entries(removed).size()==9,"extra removed without reducing base slots");
        }
        String aux=fixture(0,1),key=group(aux).get("key").toString();rejects(()->PetCodec.patchTalent(aux,key,"remove",0,"",0),"base nine cannot be deleted");rejects(()->PetCodec.patchTalent(aux,key,"edit",9,id,1),"index bounds");rejects(()->PetCodec.patchTalent(aux,key,"add",0,id,2),"points limited to activation flag");rejects(()->PetCodec.patchTalent(aux,"/bad","add",0,id,1),"arbitrary component path rejected");
        rejects(()->PetCodec.talentId("{\"m_low\":9223372036854775808,\"m_high\":1}"),"address overflow rejected");rejects(()->PetCodec.talentId("{\"m_low\":0.5,\"m_high\":1}"),"fractional address rejected");
        String capped=aux;while(entries(capped).size()<64)capped=PetCodec.patchTalent(capped,key,"add",0,id,1);String full=capped;rejects(()->PetCodec.patchTalent(full,key,"add",0,id,1),"tool count limit");
        Path temporary=Files.createTempDirectory("ck-pet-test-");Path root=temporary.resolve("account");Files.createDirectories(root.resolve("saves"));Files.createDirectories(root.resolve("worldinfos"));
        String source="{\"version\":18,\"characterGuid\":\"pet-test\",\"characterCustomization\":{\"name\":\"Pet test\"},\"coinAmount\":0,\"inventory\":[{\"objectID\":100,\"amount\":50,\"variation\":0}],\"inventoryObjectNames\":[\"Pet\"],\"inventoryAuxData\":["+aux+"],\"lockedObjects\":[false]}";
        Files.writeString(root.resolve("saves/0.json"),source);SaveService s=new SaveService(temporary.resolve("app"),root);s.open("saves/0.json");
        Map<String,Object> request=new LinkedHashMap<>(Map.of("action","pet-talent","slot",0,"key",key,"mode","add","id",id,"points",1));
        rejects(()->s.operate(rev(s),request),"experimental opt-in required");request.put("experimental",true);s.operate(rev(s),request);
        String output=new String(s.output(),java.nio.charset.StandardCharsets.UTF_8);Json.Node n=Json.parse(output);check(entries(Json.saveStringify(Json.value(n.get("inventoryAuxData").array().get(0)))).size()==10,"service outputs tenth talent");check(n.get("inventory").array().get(0).get("amount").value.toString().equals("50"),"pet experience unchanged");check(Files.readString(root.resolve("saves/0.json")).equals(source),"draft leaves source untouched");
        long before=rev(s);String beforeOutput=output;request.put("id","{\"m_low\":1,\"m_high\":2}");rejects(()->s.operate(rev(s),request),"unrecognized talent ID rejected");check(rev(s)==before&&new String(s.output(),java.nio.charset.StandardCharsets.UTF_8).equals(beforeOutput),"failed mutation is atomic");
        s.reset(rev(s),"");check(new String(s.output(),java.nio.charset.StandardCharsets.UTF_8).equals(source),"full reset restores original bytes");
        if(args.length>0){Path account=Path.of(args[0]);for(Path file:Files.list(account.resolve("saves")).filter(f->f.toString().endsWith(".json")).toList()){
            String original=Files.readString(file);Json.Node character=Json.parse(original);for(Json.Node item:character.get("inventoryAuxData").array()){
                String raw=Json.saveStringify(Json.value(item));for(Object g:PetCodec.talents(raw)){String k=obj(g).get("key").toString();List<?> originalEntries=(List<?>)obj(g).get("entries");int size=originalEntries.size();String roundtrip;
                    if(size<64){String modified=PetCodec.patchTalent(raw,k,"add",0,id,1);check(entries(modified).size()==size+1,"actual pet structure accepts extra entry in memory");roundtrip=PetCodec.patchTalent(modified,k,"remove",size,"",0);}
                    else{Map<String,Object> first=obj(originalEntries.get(0));int points=((Number)first.get("points")).intValue();String modified=PetCodec.patchTalent(raw,k,"edit",0,first.get("id").toString(),points==0?1:0);check(entries(modified).size()==size,"full actual pet retains every entry during toggle");roundtrip=PetCodec.patchTalent(modified,k,"edit",0,first.get("id").toString(),points);}
                    check(Json.saveStringify(Json.value(Json.parse(roundtrip))).equals(Json.saveStringify(Json.value(item))),"actual pet edit roundtrip");}
            }check(Files.readString(file).equals(original),"actual save unchanged");
        }}
        System.out.println("PASS "+checks+" pet checks. Game runtime effects were not exercised.");
    }
}
