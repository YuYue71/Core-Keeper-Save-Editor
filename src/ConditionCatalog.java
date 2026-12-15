import java.math.BigDecimal;
import java.util.*;

/** Inspected 1.3.1 table has every ID from 0 to 381; 0 is None, 382 is the sentinel. */
final class ConditionCatalog {
    static List<Integer> ids(int version){
        if(version!=12&&version!=18)return List.of();
        List<Integer> result=new ArrayList<>();for(int id=1;id<=381;id++)result.add(id);return result;
    }
    static Map<String,Object> create(int version,int id,String rawValue,String rawDuration){
        EditOperations.require(version==12||version==18,"此版本尚未支援固定狀態效果目錄");
        EditOperations.require(id>=1&&id<=381,"請選擇固定目錄中的有效狀態 ID");
        int value;
        try{value=((BigDecimal)Json.value(Json.parse(rawValue))).intValueExact();}
        catch(Exception e){throw new IllegalArgumentException("效果數值必須是 32 位元整數");}
        Object duration=Json.value(Json.parse(rawDuration));
        if(duration instanceof Json.NonFinite nonFinite)EditOperations.require(nonFinite.token().equals("Infinity"),"持續時間只接受非負數字或 Infinity");
        else EditOperations.require(duration instanceof BigDecimal n&&n.signum()>=0&&n.compareTo(new BigDecimal("1e12"))<=0,"持續時間只接受 0 至 1e12 或 Infinity");
        Map<String,Object> condition=new LinkedHashMap<>();
        condition.put("Id",BigDecimal.valueOf(id));condition.put("Value",BigDecimal.valueOf(value));condition.put("Duration",duration);condition.put("Timer",BigDecimal.ZERO);return condition;
    }
    private ConditionCatalog(){}
}
