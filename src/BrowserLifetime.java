import java.util.*;
import java.util.concurrent.*;

/** Tracks documents rather than visibility, so background tabs and multiple windows remain usable. */
final class BrowserLifetime implements AutoCloseable {
    private record Client(long sequence,long seen,boolean closed) {}
    private final Map<String,Client> clients=new HashMap<>();
    private final ScheduledExecutorService timer=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"editor-lifetime");t.setDaemon(true);return t;});
    private final long grace=Long.getLong("ck.lifecycle.graceMillis",10_000L);
    private final long stale=Long.getLong("ck.lifecycle.staleMillis",300_000L);
    private final Runnable stop;
    private long deadline,lastCheck=now();
    private int requests;
    private boolean attached,stopping;

    BrowserLifetime(boolean browser,Runnable stop) {
        this.stop=stop;
        deadline=browser?now()+Long.getLong("ck.lifecycle.startupMillis",120_000L):Long.MAX_VALUE;
    }
    void start(){timer.scheduleWithFixedDelay(this::check,1,1,TimeUnit.SECONDS);}
    private static long now(){return TimeUnit.NANOSECONDS.toMillis(System.nanoTime());}
    synchronized boolean beginRequest(){if(stopping)return false;requests++;return true;}
    synchronized void endRequest(){requests--;}
    synchronized void awaitBrowser(){if(!hasLiveClient(now()))deadline=now()+Long.getLong("ck.lifecycle.startupMillis",120_000L);}
    synchronized void update(String id,long sequence,String action) {
        if(id==null||!id.matches("[A-Za-z0-9-]{16,80}")||sequence<0||!Set.of("open","heartbeat","close").contains(action))throw new IllegalArgumentException("無效的介面工作階段");
        Client previous=clients.get(id);
        if(previous!=null&&sequence<=previous.sequence())return;
        boolean closed=action.equals("close");
        clients.put(id,new Client(sequence,now(),closed));
        attached=true;
        if(closed){if(!hasLiveClient(now()))deadline=now()+grace;}
        else deadline=Long.MAX_VALUE;
    }
    private boolean hasLiveClient(long time){return clients.values().stream().anyMatch(c->!c.closed()&&time-c.seen()<stale);}
    private void check(){
        boolean exit=false;
        synchronized(this){
            if(stopping)return;
            long time=now();
            // A paused computer also pauses this timer; give existing tabs time to reconnect after resume.
            if(time-lastCheck>30_000L){clients.replaceAll((id,c)->c.closed()?c:new Client(c.sequence(),time,false));}
            lastCheck=time;
            if(attached&&!hasLiveClient(time)&&deadline==Long.MAX_VALUE)deadline=time+grace;
            if(time>=deadline&&requests==0){stopping=true;exit=true;}
        }
        if(exit)stop.run();
    }
    @Override public void close(){timer.shutdownNow();}
}
