package com.example.campusmarket;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.provider.MarketProvider;

/** 订单列表适配器：每个订单显示订单号、状态、商品快照明细、金额。 */
public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.VH> {

    private final Context context;
    private Cursor cursor;

    public OrderAdapter(Context context) { this.context = context; }

    public void setCursor(Cursor c) { this.cursor = c; notifyDataSetChanged(); }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(context).inflate(R.layout.item_order, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        cursor.moveToPosition(position);
        final long orderId = cursor.getLong(cursor.getColumnIndexOrThrow("_id"));
        String orderNo = cursor.getString(cursor.getColumnIndexOrThrow("order_no"));
        String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
        int amount = cursor.getInt(cursor.getColumnIndexOrThrow("total_amount"));
        String time = cursor.getString(cursor.getColumnIndexOrThrow("created_at"));

        h.tvNo.setText("订单号：" + orderNo);
        h.tvStatus.setText(status == null ? "" : status);
        h.tvAmount.setText("¥" + amount);
        h.tvTime.setText(time == null ? "" : time);

        // 查询该订单的明细快照
        StringBuilder sb = new StringBuilder();
        Cursor items = context.getContentResolver().query(
                MarketProvider.ORDER_ITEMS_URI, null, "order_id = ?",
                new String[]{String.valueOf(orderId)}, null);
        if (items != null && items.moveToFirst()) {
            do {
                String name = items.getString(items.getColumnIndexOrThrow("product_name"));
                int price = items.getInt(items.getColumnIndexOrThrow("price_snapshot"));
                int qty = items.getInt(items.getColumnIndexOrThrow("quantity"));
                sb.append("· ").append(name).append("  ¥").append(price).append(" ×").append(qty).append("\n");
            } while (items.moveToNext());
            items.close();
        }
        h.tvGoods.setText(sb.length() == 0 ? "（无明细）" : sb.toString().trim());
    }

    @Override
    public int getItemCount() { return cursor == null ? 0 : cursor.getCount(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvNo, tvStatus, tvGoods, tvTime, tvAmount;
        VH(View v) {
            super(v);
            tvNo = v.findViewById(R.id.tv_order_no);
            tvStatus = v.findViewById(R.id.tv_order_status);
            tvGoods = v.findViewById(R.id.tv_order_goods);
            tvTime = v.findViewById(R.id.tv_order_time);
            tvAmount = v.findViewById(R.id.tv_order_amount);
        }
    }
}
