import com.sun.net.httpserver.*;
import java.awt.Desktop;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.SecureRandom;
import java.util.*;
import java.util.concurrent.*;

public final class Main {
    public static void main(String[] args) throws Exception {
        Map<String,String> options=new HashMap<>(); boolean browser=true;
        for(int i=0;i<args.length;i++) { if(args[i].equals("--no-browser")) browser=false; else if(args[i].startsWith("--") && i+1<args.length) options.put(args[i],args[++i]); else throw new IllegalArgumentException("未知啟動參數"); }
        Path home=Path.of(options.getOrDefault("--home",Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent().toString())).toAbsolutePath().normalize();
        if(options.containsKey("--game"))System.setProperty("ck.gameRoot",options.get("--game"));
        SaveService service=new SaveService(home,SaveLocations.initial(home,options.get("--root")));
        HttpServer server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        byte[] secret=new byte[32]; new SecureRandom().nextBytes(secret); String token=HexFormat.of().formatHex(secret);
        String origin="http://127.0.0.1:"+server.getAddress().getPort();
        ExecutorService pool=Executors.newFixedThreadPool(4); server.setExecutor(pool);
        server.createContext("/",exchange->{
            try {
                exchange.getResponseHeaders().set("Cache-Control","no-store");
                exchange.getResponseHeaders().set("X-Content-Type-Options","nosniff");
                exchange.getResponseHeaders().set("Content-Security-Policy","default-src 'self'; script-src 'self'; style-src 'self'; connect-src 'self'; img-src 'self' data:; frame-ancestors 'none'; base-uri 'none'; form-action 'none'");
                exchange.getResponseHeaders().set("Referrer-Policy","no-referrer");
                if(!Objects.equals(exchange.getRequestHeaders().getFirst("Host"),"127.0.0.1:"+server.getAddress().getPort())) { send(exchange,403,Map.of("error","Host 不符")); return; }
                String path=exchange.getRequestURI().getPath();
                if(path.startsWith("/api/")) {
                    String supplied=exchange.getRequestHeaders().getFirst("X-Session-Token"), requestOrigin=exchange.getRequestHeaders().getFirst("Origin");
                    if(supplied==null || !java.security.MessageDigest.isEqual(supplied.getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)) || requestOrigin!=null && !requestOrigin.equals(origin)) { send(exchange,403,Map.of("error","工作階段授權失效, 請使用啟動器提供的網址")); return; }
                    boolean post=exchange.getRequestMethod().equals("POST");
                    Set<String> readRoutes=Set.of("/api/catalog","/api/backups","/api/options","/api/preferences");
                    if(!(post || exchange.getRequestMethod().equals("GET") && readRoutes.contains(path))) { send(exchange,405,Map.of("error","不支援的請求方法")); return; }
                    Json.Node body=null;
                    if(post) {
                        if(!Objects.toString(exchange.getRequestHeaders().getFirst("Content-Type"),"").startsWith("application/json")) throw new IllegalArgumentException("請使用 JSON 請求");
                        byte[] data=exchange.getRequestBody().readNBytes(1024*1024+1); if(data.length>1024*1024) throw new IllegalArgumentException("請求內容過大");
                        body=Json.parse(new String(data,StandardCharsets.UTF_8));
                    }
                    Object result;
                    switch(path) {
                        case "/api/preferences" -> result=post?Preferences.set(home,"language",body.get("language").string()):Preferences.read(home);
                        case "/api/catalog" -> result=service.catalog();
                        case "/api/backups" -> result=service.backups();
                        case "/api/options" -> result=service.options();
                        case "/api/operate" -> result=service.operate(number(body,"revision"),EditOperations.obj(Json.value(body.get("operation"))));
                        case "/api/root" -> {
                            result=service.setRoot(Path.of(body.get("root").string()));
                            Preferences.set(home,"root",((Map<?,?>)result).get("root").toString());
                        }
                        case "/api/open" -> result=service.open(body.get("id").string());
                        case "/api/edit" -> result=service.edit(number(body,"revision"),body.get("edits").array(),body.get("experimental")!=null&&Boolean.TRUE.equals(body.get("experimental").value));
                        case "/api/reset" -> result=service.reset(number(body,"revision"),body.get("path").string());
                        case "/api/save" -> result=service.save(number(body,"revision"),body.get("apply").value.equals(true));
                        case "/api/restore" -> result=service.restore(body.get("key").string(),body.get("expectedHash").string());
                        case "/api/quit" -> {
                            result=Map.of("message","編輯器已關閉"); send(exchange,200,result);
                            new Thread(()->{server.stop(1); pool.shutdown();}).start(); return;
                        }
                        default -> { send(exchange,404,Map.of("error","找不到功能")); return; }
                    }
                    send(exchange,200,result);
                } else {
                    if(!exchange.getRequestMethod().equals("GET")) { send(exchange,405,Map.of("error","不支援的請求方法")); return; }
                    String file=switch(path) { case "/" -> "index.html"; case "/app.js" -> "app.js"; case "/features.js" -> "features.js"; case "/style.css" -> "style.css"; case "/i18n.js" -> "i18n.js"; case "/names.js" -> "names.js"; default -> null; };
                    if(file==null) { send(exchange,404,Map.of("error","找不到頁面")); return; }
                    byte[] bytes=Files.readAllBytes(home.resolve("web").resolve(file));
                    exchange.getResponseHeaders().set("Content-Type",file.endsWith("js")?"text/javascript; charset=utf-8":file.endsWith("css")?"text/css; charset=utf-8":"text/html; charset=utf-8");
                    exchange.sendResponseHeaders(200,bytes.length); exchange.getResponseBody().write(bytes); exchange.close();
                }
            } catch(IllegalArgumentException | NullPointerException | ClassCastException e) { send(exchange,400,Map.of("error",Objects.toString(e.getMessage(),"請求資料不完整或型別錯誤"))); }
            catch(Exception e) { send(exchange,500,Map.of("error",Objects.toString(e.getMessage(),"檔案操作失敗"))); }
        });
        Runtime.getRuntime().addShutdownHook(new Thread(()->{server.stop(0); pool.shutdownNow();}));
        server.start(); String url=origin+"/#"+token;
        System.out.println("READY "+url); System.out.println("Keep this window open. Use the editor's Exit button to stop.");
        if(browser && Desktop.isDesktopSupported()) try { Desktop.getDesktop().browse(URI.create(url)); } catch(IOException e) { System.out.println("Open the READY URL in your browser."); }
    }
    private static long number(Json.Node body,String key) { return ((java.math.BigDecimal)body.get(key).value).longValueExact(); }
    private static void send(HttpExchange e,int code,Object value) throws IOException {
        byte[] bytes=Json.stringify(value).getBytes(StandardCharsets.UTF_8); e.getResponseHeaders().set("Content-Type","application/json; charset=utf-8"); e.sendResponseHeaders(code,bytes.length); e.getResponseBody().write(bytes); e.close();
    }
}
