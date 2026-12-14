import java.math.BigDecimal;
import java.util.*;

/** Keeps token spans so untouched save bytes never need reserialization. */
final class Json {
    record NonFinite(String token) {}
    static final class Node {
        final int start, end;
        final Object value;
        Node(int start, int end, Object value) { this.start=start; this.end=end; this.value=value; }
        @SuppressWarnings("unchecked") Map<String,Node> object() { return (Map<String,Node>)value; }
        @SuppressWarnings("unchecked") List<Node> array() { return (List<Node>)value; }
        Node get(String key) { return object().get(key); }
        String string() { return (String)value; }
        boolean scalar() { return !(value instanceof Map || value instanceof List); }
        String type() { return value==null?"null":value instanceof String?"string":value instanceof BigDecimal?"number":value instanceof NonFinite?"nonfinite":value instanceof Boolean?"boolean":value instanceof Map?"object":"array"; }
    }
    private final String source;
    private int pos, depth;
    private Json(String source) { this.source=source; }
    static Node parse(String source) {
        Json parser=new Json(source);
        if (source.startsWith("\uFEFF")) parser.pos++;
        Node result=parser.read(); parser.space();
        if (parser.pos!=source.length()) throw new IllegalArgumentException("JSON 尾端有多餘內容");
        return result;
    }
    private void space() { while(pos<source.length() && " \r\n\t".indexOf(source.charAt(pos))>=0) pos++; }
    private char take() { if(pos>=source.length()) throw new IllegalArgumentException("JSON 提前結束"); return source.charAt(pos++); }
    private void expect(char c) { space(); if(take()!=c) throw new IllegalArgumentException("JSON 格式錯誤, 位置 "+pos); }
    private Node read() {
        if (++depth>128) throw new IllegalArgumentException("JSON 巢狀層數超出限制");
        space(); int start=pos; char c=take(); Object value;
        if(c=='{') {
            Map<String,Node> map=new LinkedHashMap<>(); space();
            if(pos<source.length() && source.charAt(pos)=='}') pos++;
            else while(true) {
                space(); expect('"'); String key=readString(); expect(':');
                if(map.putIfAbsent(key,read())!=null) throw new IllegalArgumentException("JSON 有重複欄位: "+key);
                space(); char sep=take(); if(sep=='}') break; if(sep!=',') throw new IllegalArgumentException("JSON 物件格式錯誤");
            }
            value=map;
        } else if(c=='[') {
            List<Node> list=new ArrayList<>(); space();
            if(pos<source.length() && source.charAt(pos)==']') pos++;
            else while(true) { list.add(read()); space(); char sep=take(); if(sep==']') break; if(sep!=',') throw new IllegalArgumentException("JSON 陣列格式錯誤"); }
            value=list;
        } else if(c=='"') value=readString();
        else {
            while(pos<source.length() && ",]} \r\n\t".indexOf(source.charAt(pos))<0) pos++;
            String token=source.substring(start,pos);
            if(token.equals("true")) value=true;
            else if(token.equals("false")) value=false;
            else if(token.equals("null")) value=null;
            else if(Set.of("Infinity","-Infinity","NaN").contains(token)) value=new NonFinite(token);
            else {
                if(token.length()>128 || !token.matches("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")) throw new IllegalArgumentException("JSON 數值格式錯誤 at "+start+": "+token.substring(0,Math.min(50,token.length())));
                value=new BigDecimal(token);
            }
        }
        depth--; return new Node(start,pos,value);
    }
    private String readString() {
        StringBuilder b=new StringBuilder();
        while(true) {
            char c=take(); if(c=='"') return b.toString();
            if(c<32) throw new IllegalArgumentException("JSON 字串含控制字元");
            if(c!='\\') { b.append(c); continue; }
            char escaped=take();
            switch(escaped) {
                case '"','\\','/' -> b.append(escaped);
                case 'b' -> b.append('\b'); case 'f' -> b.append('\f');
                case 'n' -> b.append('\n'); case 'r' -> b.append('\r'); case 't' -> b.append('\t');
                case 'u' -> { if(pos+4>source.length()) throw new IllegalArgumentException("JSON Unicode 格式錯誤"); try { b.append((char)Integer.parseInt(source.substring(pos,pos+4),16)); } catch(NumberFormatException e) { throw new IllegalArgumentException("JSON Unicode 格式錯誤"); } pos+=4; }
                default -> throw new IllegalArgumentException("JSON 跳脫格式錯誤");
            }
        }
    }
    static String quote(String s) {
        StringBuilder b=new StringBuilder("\"");
        for(char c:s.toCharArray()) switch(c) {
            case '"' -> b.append("\\\""); case '\\' -> b.append("\\\\");
            case '\n' -> b.append("\\n"); case '\r' -> b.append("\\r"); case '\t' -> b.append("\\t");
            default -> { if(c<32 || Character.isSurrogate(c)) b.append(String.format("\\u%04x",(int)c)); else b.append(c); }
        }
        return b.append('"').toString();
    }
    static String stringify(Object v) {
        if(v==null) return "null";
        if(v instanceof String s) return quote(s);
        if(v instanceof Number || v instanceof Boolean) return v.toString();
        StringJoiner j;
        if(v instanceof Map<?,?> m) { j=new StringJoiner(",","{","}"); m.forEach((k,x)->j.add(quote(k.toString())+":"+stringify(x))); }
        else if(v instanceof Collection<?> c) { j=new StringJoiner(",","[","]"); c.forEach(x->j.add(stringify(x))); }
        else throw new IllegalArgumentException("無法輸出 JSON 型別");
        return j.toString();
    }
    static Object value(Node n) {
        if(n.value instanceof Map) { Map<String,Object> m=new LinkedHashMap<>(); n.object().forEach((k,v)->m.put(k,value(v)));return m; }
        if(n.value instanceof List)return n.array().stream().map(Json::value).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        return n.value;
    }
    static String saveStringify(Object v) {
        if(v instanceof NonFinite f)return f.token();
        if(v instanceof Map<?,?> m) {StringJoiner j=new StringJoiner(",","{","}");m.forEach((k,x)->j.add(quote(k.toString())+":"+saveStringify(x)));return j.toString();}
        if(v instanceof Collection<?> a){StringJoiner j=new StringJoiner(",","[","]");a.forEach(x->j.add(saveStringify(x)));return j.toString();}
        return stringify(v);
    }
    static Map<String,Node> nodes(Node n) {Map<String,Node> out=new LinkedHashMap<>();all(n,"",out);return out;}
    private static void all(Node n,String p,Map<String,Node> out){out.put(p,n);if(n.value instanceof Map)n.object().forEach((k,v)->all(v,p+"/"+escapePath(k),out));else if(n.value instanceof List)for(int i=0;i<n.array().size();i++)all(n.array().get(i),p+"/"+i,out);}
    static String replace(String text,String path,String raw){Node n=nodes(parse(text)).get(path);if(n==null)throw new IllegalArgumentException("不存在的路徑: "+path);parse(raw);return text.substring(0,n.start)+raw+text.substring(n.end);}
    static String escapePath(String s) { return s.replace("~","~0").replace("/","~1"); }
    static Map<String,Node> flatten(Node node) { Map<String,Node> out=new LinkedHashMap<>(); walk(node,"",out); return out; }
    private static void walk(Node n,String path,Map<String,Node> out) {
        if(n.value instanceof Map) n.object().forEach((k,v)->walk(v,path+"/"+escapePath(k),out));
        else if(n.value instanceof List) { for(int i=0;i<n.array().size();i++) walk(n.array().get(i),path+"/"+i,out); }
        else out.put(path,n);
    }
}
