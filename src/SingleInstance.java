import java.io.*;
import java.net.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** The file lock owns the installation; stale URL files never establish ownership. */
final class SingleInstance implements AutoCloseable {
    private final FileChannel channel;
    private final FileLock lock;
    private final Path address;
    SingleInstance(Path home)throws IOException {
        Path data=home.resolve("data");Files.createDirectories(data);
        address=data.resolve(".instance.url");
        channel=FileChannel.open(data.resolve(".instance.lock"),StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        lock=channel.tryLock();
    }
    boolean isOwner(){return lock!=null;}
    void publish(String url)throws IOException{Files.writeString(address,url,StandardCharsets.UTF_8);}
    String existingUrl()throws IOException,InterruptedException {
        for(int i=0;i<100;i++){
            try{
                if(Files.size(address)<200){
                    String value=Files.readString(address,StandardCharsets.UTF_8).trim();
                    if(value.matches("http://127\\.0\\.0\\.1:[0-9]{1,5}/#[0-9a-f]{64}")){
                        URI uri=URI.create(value);String origin="http://127.0.0.1:"+uri.getPort();
                        if(uri.getPort()<1||uri.getPort()>65535)throw new IOException("Invalid instance port");
                        HttpURLConnection connection=(HttpURLConnection)URI.create(origin+"/api/instance").toURL().openConnection();
                        try{
                            connection.setConnectTimeout(200);connection.setReadTimeout(200);connection.setRequestMethod("POST");connection.setDoOutput(true);
                            connection.setRequestProperty("Content-Type","application/json");connection.setRequestProperty("X-Session-Token",uri.getFragment());
                            try(OutputStream out=connection.getOutputStream()){out.write("{}".getBytes(StandardCharsets.UTF_8));}
                            if(connection.getResponseCode()==200)return value;
                        }finally{connection.disconnect();}
                    }
                }
            }catch(IOException|IllegalArgumentException ignored){}
            Thread.sleep(100);
        }
        throw new IOException("既有編輯器仍在啟動或關閉, 請稍後重試");
    }
    @Override public void close()throws IOException {
        try{if(lock!=null&&lock.isValid()){try{Files.deleteIfExists(address);}finally{lock.release();}}}
        finally{channel.close();}
    }
}
