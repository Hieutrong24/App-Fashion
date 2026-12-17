package com.example.ungdungbanthoitrang.activity;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.*;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;

public class AuthCallbackActivity extends DataActivity {
    private Button save;
    @Override protected boolean requiresLogin(){return false;}
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(38,48,38,32);setContentView(box);
        TextView heading=new TextView(this);heading.setText("Đặt lại mật khẩu");heading.setTextSize(24);box.addView(heading);
        EditText password=new EditText(this);password.setHint("Mật khẩu mới (ít nhất 8 ký tự)");
        password.setInputType(129);box.addView(password);
        EditText confirm=new EditText(this);confirm.setHint("Nhập lại mật khẩu mới");
        confirm.setInputType(129);box.addView(confirm);
        save=new Button(this);save.setText("Lưu mật khẩu mới");save.setEnabled(false);box.addView(save);
        Button cancel=new Button(this);cancel.setText("Về đăng nhập");box.addView(cancel);
        cancel.setOnClickListener(v->startLogin());
        Uri link=getIntent()==null?null:getIntent().getData();
        String fragment=link==null?null:link.getEncodedFragment();
        Uri values=Uri.parse("https://callback.invalid/?"+(fragment==null?"":fragment));
        String access=values.getQueryParameter("access_token");
        String refresh=values.getQueryParameter("refresh_token");
        if(access==null||refresh==null){SupabaseStore.message("Liên kết khôi phục thiếu phiên xác thực. Hãy yêu cầu email mới.");return;}
        SupabaseStore.auth.acceptRecovery(access,refresh).addOnCompleteListener(this,t->{
            if(t.isSuccessful())save.setEnabled(true);
            else SupabaseStore.error(t.getException());
        });
        save.setOnClickListener(v->{
            String value=password.getText().toString(),again=confirm.getText().toString();
            if(value.length()<8||!value.equals(again)){
                SupabaseStore.message("Mật khẩu ít nhất 8 ký tự và phải trùng khớp.");return;
            }
            save.setEnabled(false);
            SupabaseStore.auth.updatePassword(value).addOnCompleteListener(this,t->{
                save.setEnabled(true);
                if(t.isSuccessful()){
                    SupabaseStore.message("Mật khẩu đã đổi. Hãy đăng nhập lại.");
                    SupabaseStore.signOut();startLogin();
                }else SupabaseStore.error(t.getException());
            });
        });
    }
    private void startLogin(){
        Intent i=new Intent(this,DangNhapActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);finish();
    }
}
