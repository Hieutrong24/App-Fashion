package com.example.ungdungbanthoitrang.supabase;
import android.os.Handler;
import android.os.Looper;
import com.google.android.gms.tasks.Task;
import java.util.concurrent.CopyOnWriteArrayList;

/** PostgREST read model: normalized PostgreSQL tables using RLS-protected compatibility views. */
public final class SupaDb {
    public SupaDb(){}
    static final Handler UI=new Handler(Looper.getMainLooper());
    private static final CopyOnWriteArrayList<Runnable> resumeHooks=new CopyOnWriteArrayList<>();
    private static final CopyOnWriteArrayList<Runnable> pauseHooks=new CopyOnWriteArrayList<>();
    private static volatile boolean foreground=true;
    public static SupaQuery collection(String name){return new SupaQuery(name);}
    public static void setForeground(boolean isForeground){
        boolean previous=foreground;foreground=isForeground;
        if(isForeground&&!previous)for(Runnable r:resumeHooks)r.run();
        if(!isForeground&&previous)for(Runnable r:pauseHooks)r.run();
    }
    public static boolean isForeground(){return foreground;}
    public static void register(Runnable r){resumeHooks.add(r);}
    public static void unregister(Runnable r){resumeHooks.remove(r);}
    public static void registerPause(Runnable r){pauseHooks.add(r);}
    public static void unregisterPause(Runnable r){pauseHooks.remove(r);}
    public static void refreshAll(){for(Runnable r:resumeHooks)r.run();}
    public static void refresh(String collection){refreshAll();}
}
