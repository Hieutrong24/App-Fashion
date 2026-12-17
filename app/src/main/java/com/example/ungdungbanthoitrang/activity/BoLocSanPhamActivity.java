package com.example.ungdungbanthoitrang.activity;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
import com.example.ungdungbanthoitrang.repository.*;
import com.example.ungdungbanthoitrang.model.DanhMuc;
public class BoLocSanPhamActivity extends PanelActivity {
    @Override protected boolean requiresLogin(){return false;}
    @Override protected void onCreate(Bundle b){super.onCreate(b);page("Lọc sản phẩm");
        List<String> names=new ArrayList<>();names.add("Tất cả");for(DanhMuc d:KhoDuLieuMau.getDanhSachDanhMuc())names.add(d.getTenDanhMuc());
        Spinner category=new Spinner(this);category.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,names));category.setSelection(Math.max(0,names.indexOf(BoLocSanPham.category)));content.addView(category);
        EditText min=field(content,"Giá tối thiểu",String.valueOf((long)BoLocSanPham.min),true),max=field(content,"Giá tối đa",BoLocSanPham.max==Double.MAX_VALUE?"":String.valueOf((long)BoLocSanPham.max),true);
        button(content,"Đặt lại",v->{BoLocSanPham.min=0;BoLocSanPham.max=Double.MAX_VALUE;BoLocSanPham.category="Tất cả";finish();});
        button(content,"Áp dụng",v->{try{double a=val(min).isEmpty()?0:Double.parseDouble(val(min)),z=val(max).isEmpty()?Double.MAX_VALUE:Double.parseDouble(val(max));if(!Double.isFinite(a)||!Double.isFinite(z)||a<0||a>z)throw new IllegalArgumentException();BoLocSanPham.min=a;BoLocSanPham.max=z;BoLocSanPham.category=category.getSelectedItem().toString();finish();}catch(Exception e){SupabaseStore.message("Khoảng giá không hợp lệ.");}});
    }
}
