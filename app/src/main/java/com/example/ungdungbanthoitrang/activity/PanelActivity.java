package com.example.ungdungbanthoitrang.activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import com.example.ungdungbanthoitrang.repository.SupabaseStore;
import java.util.*;
public class PanelActivity extends DataActivity {
    protected LinearLayout page,content;
    protected void page(String title){
        ScrollView scroll=new ScrollView(this);page=new LinearLayout(this);page.setOrientation(1);page.setPadding(24,24,24,32);scroll.addView(page);setContentView(scroll);CanLeHeThong.apDung(this,scroll);
        Button back=button(page,"‹ Quay lại",v->finish());
        TextView h=label(page,title);h.setTextSize(25);h.setTypeface(null,1);
        content=new LinearLayout(this);content.setOrientation(1);page.addView(content);
    }
    protected TextView label(LinearLayout parent,String text){TextView v=new TextView(this);v.setText(text);v.setTextSize(16);v.setPadding(8,16,8,16);parent.addView(v,new LinearLayout.LayoutParams(-1,-2));return v;}
    protected Button button(LinearLayout parent,String text,View.OnClickListener click){Button b=new Button(this);b.setText(text);parent.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(click);return b;}
    protected EditText field(LinearLayout p,String title,String value,boolean number){label(p,title);EditText e=new EditText(this);e.setText(value);e.setSingleLine(false);if(number)e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);p.addView(e);return e;}
    protected LinearLayout form(){LinearLayout l=new LinearLayout(this);l.setPadding(24,16,24,16);l.setOrientation(1);return l;}
    protected AlertDialog dialog(String title,LinearLayout form,View.OnClickListener save){ScrollView s=new ScrollView(this);s.addView(form);AlertDialog d=new AlertDialog.Builder(this).setTitle(title).setView(s).setPositiveButton("Lưu",null).setNegativeButton("Hủy",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(save));d.show();return d;}
    protected void confirm(String title,Runnable action){new AlertDialog.Builder(this).setMessage(title).setPositiveButton("Đồng ý",(a,b)->action.run()).setNegativeButton("Hủy",null).show();}
    protected String val(EditText e){return e.getText().toString().trim();}
}
