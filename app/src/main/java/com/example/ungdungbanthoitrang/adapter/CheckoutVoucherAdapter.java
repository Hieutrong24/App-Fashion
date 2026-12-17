package com.example.ungdungbanthoitrang.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.ungdungbanthoitrang.R;
import com.example.ungdungbanthoitrang.model.SanPham;
import com.example.ungdungbanthoitrang.model.VoucherItem;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public final class CheckoutVoucherAdapter extends RecyclerView.Adapter<CheckoutVoucherAdapter.VoucherHolder> {
    private final List<VoucherItem> vouchers;
    private final Double subtotal;
    private final String appliedCode;
    private final Consumer<String> onApply;
    private final NumberFormat percentFormat = NumberFormat.getPercentInstance();

    public CheckoutVoucherAdapter(List<VoucherItem> vouchers, Double subtotal, String appliedCode,
                                  Consumer<String> onApply) {
        this.vouchers = new ArrayList<>(vouchers);
        this.subtotal = subtotal;
        this.appliedCode = appliedCode;
        this.onApply = onApply;
        this.vouchers.sort(Comparator.comparing((VoucherItem voucher) -> !isApplied(voucher))
                .thenComparing(voucher -> amountMissing(voucher) > 0)
                .thenComparing(VoucherItem::getMaGiamGia));
        percentFormat.setMaximumFractionDigits(2);
    }

    @NonNull
    @Override
    public VoucherHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View item = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_checkout_voucher, parent, false);
        return new VoucherHolder(item);
    }

    @Override
    public void onBindViewHolder(@NonNull VoucherHolder holder, int position) {
        VoucherItem voucher = vouchers.get(position);
        Context context = holder.itemView.getContext();
        boolean applied = isApplied(voucher);
        double missing = amountMissing(voucher);

        String discount = voucher.isLaPhanTram() ? percentFormat.format(voucher.getGiaTriGiam())
                : SanPham.formatGia(voucher.getGiaTriGiam());
        holder.value.setText(context.getString(R.string.checkout_voucher_discount, discount));
        holder.code.setText(voucher.getMaGiamGia());
        holder.minimum.setText(voucher.getMinDonHang() > 0
                ? context.getString(R.string.checkout_voucher_minimum, SanPham.formatGia(voucher.getMinDonHang()))
                : context.getString(R.string.checkout_voucher_no_minimum));
        holder.expiry.setText(context.getString(R.string.checkout_voucher_expiry, voucher.getHanSuDung()));
        holder.shortfall.setVisibility(missing > 0 && !applied ? View.VISIBLE : View.GONE);
        if (missing > 0) {
            holder.shortfall.setText(context.getString(R.string.checkout_voucher_shortfall, SanPham.formatGia(missing)));
        }

        holder.itemView.setBackgroundResource(applied ? R.drawable.bg_checkout_voucher_selected : R.drawable.bg_the_trang);
        holder.apply.setText(applied ? R.string.checkout_voucher_applied : R.string.checkout_apply_voucher);
        holder.apply.setEnabled(!applied && missing <= 0);
        holder.apply.setAlpha(missing > 0 && !applied ? 0.50f : 1f);
        holder.apply.setOnClickListener(v -> onApply.accept(voucher.getMaGiamGia()));
    }

    @Override
    public int getItemCount() {
        return vouchers.size();
    }

    private boolean isApplied(VoucherItem voucher) {
        return voucher.getMaGiamGia().equalsIgnoreCase(appliedCode);
    }

    private double amountMissing(VoucherItem voucher) {
        return subtotal == null ? 0 : Math.max(0, voucher.getMinDonHang() - subtotal);
    }

    static final class VoucherHolder extends RecyclerView.ViewHolder {
        final TextView value;
        final TextView code;
        final TextView minimum;
        final TextView expiry;
        final TextView shortfall;
        final Button apply;

        VoucherHolder(@NonNull View item) {
            super(item);
            value = item.findViewById(R.id.tv_checkout_voucher_value);
            code = item.findViewById(R.id.tv_checkout_voucher_code);
            minimum = item.findViewById(R.id.tv_checkout_voucher_minimum);
            expiry = item.findViewById(R.id.tv_checkout_voucher_expiry);
            shortfall = item.findViewById(R.id.tv_checkout_voucher_shortfall);
            apply = item.findViewById(R.id.btn_checkout_voucher_apply);
        }
    }
}
