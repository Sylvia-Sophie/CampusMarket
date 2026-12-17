package com.example.campusmarket;

import android.content.Context;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** 购物车适配器：显示商品、单价、数量增减、删除。 */
public class CartAdapter extends RecyclerView.Adapter<CartAdapter.VH> {

    public interface Listener {
        void onQtyChanged(int cartId, int newQty);
        void onRemoved(int cartId);
    }

    private final Context context;
    private final Listener listener;
    private Cursor cursor;
    private int total = 0;

    public CartAdapter(Context context, Listener listener) {
        this.context = context;
        this.listener = listener;
    }

    public void setCursor(Cursor cursor) {
        this.cursor = cursor;
        total = 0;
        if (cursor != null) {
            if (cursor.moveToFirst()) {
                do {
                    int price = cursor.getInt(cursor.getColumnIndexOrThrow("price"));
                    int qty = cursor.getInt(cursor.getColumnIndexOrThrow("quantity"));
                    total += price * qty;
                } while (cursor.moveToNext());
            }
        }
        notifyDataSetChanged();
    }

    public int getTotal() { return total; }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_cart, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        cursor.moveToPosition(position);
        final int cartId = cursor.getInt(cursor.getColumnIndexOrThrow("_id"));
        final int productId = cursor.getInt(cursor.getColumnIndexOrThrow("product_id"));
        int price = cursor.getInt(cursor.getColumnIndexOrThrow("price"));
        int qty = cursor.getInt(cursor.getColumnIndexOrThrow("quantity"));
        String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));

        h.tvName.setText(name);
        h.tvPrice.setText("¥" + price);
        h.tvQty.setText(String.valueOf(qty));
        ImageLoader.load(context, h.ivGoods, cursor, "cover_path", "category");

        h.btnMinus.setOnClickListener(v -> listener.onQtyChanged(cartId, qty - 1));
        h.btnPlus.setOnClickListener(v -> listener.onQtyChanged(cartId, qty + 1));
        h.btnDelete.setOnClickListener(v -> listener.onRemoved(cartId));
        h.itemView.setOnClickListener(v -> {
            // 点击可进详情（可选）
        });
    }

    @Override
    public int getItemCount() { return cursor == null ? 0 : cursor.getCount(); }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivGoods;
        TextView tvName, tvPrice, tvQty, btnDelete;
        Button btnMinus, btnPlus;
        VH(View v) {
            super(v);
            ivGoods = v.findViewById(R.id.iv_cart_goods);
            tvName = v.findViewById(R.id.tv_cart_name);
            tvPrice = v.findViewById(R.id.tv_cart_price);
            tvQty = v.findViewById(R.id.tv_qty);
            btnMinus = v.findViewById(R.id.btn_minus);
            btnPlus = v.findViewById(R.id.btn_plus);
            btnDelete = v.findViewById(R.id.btn_cart_delete);
        }
    }
}
