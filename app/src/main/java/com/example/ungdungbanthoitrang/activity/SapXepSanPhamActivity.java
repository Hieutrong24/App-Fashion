package com.example.ungdungbanthoitrang.activity;
import android.os.Bundle;
import android.widget.*;
import com.example.ungdungbanthoitrang.repository.BoLocSanPham;
public class SapXepSanPhamActivity extends PanelActivity {
    @Override protected boolean requiresLogin(){return false;}
    @Override protected void onCreate(Bundle b){super.onCreate(b);page("Sắp xếp sản phẩm");String[] values={"Mặc định","Giá tăng dần","Giá giảm dần","Tên sản phẩm"};Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values));content.addView(spinner);spinner.setSelection(Math.max(0,java.util.Arrays.asList(values).indexOf(BoLocSanPham.sort)));button(content,"Áp dụng",v->{BoLocSanPham.sort=spinner.getSelectedItem().toString();finish();});}
}
