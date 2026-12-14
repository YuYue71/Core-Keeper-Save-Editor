import java.math.BigDecimal;
import java.util.*;

/** The world skips character inventory import when its session marker still matches. */
final class InventorySession {
    static final Set<String> ROOTS=Set.of("inventory","inventoryObjectNames","inventoryAuxData");
    static String cleared(Json.Node session){
        try{
            if(session==null||!session.object().keySet().equals(Set.of("Value")))throw new IllegalArgumentException();
            Json.Node value=session.get("Value");if(!value.object().keySet().equals(Set.of("x","y","z","w")))throw new IllegalArgumentException();
            for(Json.Node item:value.object().values()){long n=((BigDecimal)item.value).longValueExact();if(n<0||n>0xffffffffL)throw new IllegalArgumentException();}
            Map<String,Object> zero=new LinkedHashMap<>();for(String key:value.object().keySet())zero.put(key,0);
            return Json.saveStringify(Map.of("Value",zero));
        }catch(Exception e){throw new IllegalArgumentException("無法識別角色的背包載入狀態, 此版本暫不支援背包修改");}
    }
    static boolean required(Set<String> touched){return !Collections.disjoint(ROOTS,touched);}
    private InventorySession(){}
}
