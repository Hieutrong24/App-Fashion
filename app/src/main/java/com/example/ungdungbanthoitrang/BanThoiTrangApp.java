package com.example.ungdungbanthoitrang;

import android.app.Application;
import com.example.ungdungbanthoitrang.repository.QuanLyGiaoDien;
import com.example.ungdungbanthoitrang.supabase.SupaDb;
import android.app.Activity;
import android.os.Bundle;

public class BanThoiTrangApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        QuanLyGiaoDien.khoiTaoGiaoDien(this);
        com.example.ungdungbanthoitrang.repository.SupabaseStore.init(this);
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks(){
            int resumed=0;
            @Override public void onActivityResumed(Activity a){resumed++;SupaDb.setForeground(true);}
            @Override public void onActivityPaused(Activity a){resumed=Math.max(0,resumed-1);if(resumed==0)SupaDb.setForeground(false);}
            @Override public void onActivityCreated(Activity a,Bundle b){}
            @Override public void onActivityStarted(Activity a){}
            @Override public void onActivityStopped(Activity a){}
            @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
            @Override public void onActivityDestroyed(Activity a){}
        });
    }
}