import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.util.*;

/** Unity FixedString stores UTF-8 bytes in nested byteNNNN fields. */
final class NameCodec {
    record Field(String prefix,String lengthPath,Map<Integer,String> bytes,String text) {
        boolean plain() { return lengthPath==null; }
    }
    static Field inspect(String prefix,Json.Node name,Map<String,Json.Node> leaves) {
        if(name.value instanceof String s) return new Field(prefix,null,Map.of(),s);
        Map<Integer,String> paths=new TreeMap<>();
        leaves.forEach((p,n)-> { if(p.startsWith(prefix+"/bytes/")) { String key=p.substring(p.lastIndexOf('/')+1); if(key.matches("byte[0-9]+")) paths.put(Integer.parseInt(key.substring(4)),p); } });
        Json.Node length=leaves.get(prefix+"/utf8LengthInBytes");
        if(length==null || paths.isEmpty()) throw new IllegalArgumentException("尚不支援此角色名稱格式");
        int count=((java.math.BigDecimal)length.value).intValueExact();
        if(count<0 || count>paths.size()-1) throw new IllegalArgumentException("角色名稱位元組長度無效");
        byte[] bytes=new byte[count];
        for(int i=0;i<count;i++) { Json.Node node=leaves.get(paths.get(i)); if(node==null) throw new IllegalArgumentException("角色名稱位元組不連續");int v=((java.math.BigDecimal)node.value).intValueExact();if(v<0||v>255)throw new IllegalArgumentException("角色名稱位元組超出範圍");bytes[i]=(byte)v; }
        try { return new Field(prefix,prefix+"/utf8LengthInBytes",paths,StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()); }
        catch(CharacterCodingException e) { throw new IllegalArgumentException("角色名稱不是有效 UTF-8"); }
    }
    static Map<String,String> encode(Field field,String name) {
        if(field.plain())return Map.of(field.prefix(),Json.quote(name));
        byte[] bytes=name.getBytes(StandardCharsets.UTF_8);
        if(bytes.length>=field.bytes().size()) throw new IllegalArgumentException("此存檔角色名稱最多 "+(field.bytes().size()-1)+" 個 UTF-8 位元組. 中文通常每字 3 位元組");
        Map<String,String> patches=new LinkedHashMap<>();patches.put(field.lengthPath(),Integer.toString(bytes.length));
        for(int i=0;i<field.bytes().size();i++) { String path=field.bytes().get(i);if(path==null)throw new IllegalArgumentException("角色名稱位元組不連續");patches.put(path,Integer.toString(i<bytes.length?Byte.toUnsignedInt(bytes[i]):0)); }
        return patches;
    }
}
