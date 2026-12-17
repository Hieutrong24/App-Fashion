package com.example.ungdungbanthoitrang.supabase;
import com.google.android.gms.tasks.Task;

/** Supabase Auth user with only the operations used by BanThoiTrang. */
public final class SupaUser {
    private final SupaAuth auth;
    SupaUser(SupaAuth auth){this.auth=auth;}
    public String getUid(){return auth.getUid();}
    public String getEmail(){return auth.getEmail();}
    public boolean isEmailVerified(){return auth.emailVerified();}
    public Task<Void> reload(){return auth.reload();}
    public Task<String> getIdToken(boolean forceRefresh){return auth.getAccessTokenTask(forceRefresh);}
    public Task<Void> updatePassword(String password){return auth.updatePassword(password);}
}
