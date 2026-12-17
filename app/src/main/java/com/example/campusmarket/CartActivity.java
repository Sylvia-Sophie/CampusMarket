package com.example.campusmarket;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.provider.MarketProvider;

/** 购物车页：数量增减、删除、合计，去结算携带条目 id 列表。 */
public class CartActivity extends AppCompatActivity implements CartAdapter.Listener {

    private RecyclerView rvCart;
    private TextView tvEmpty, tvTotal;
    private CartAdapter adapter;
    private String account;
    private int userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_cart);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);
        userId = Dao.getUserId(this, account);

        rvCart = findViewById(R.id.rv_cart);
        tvEmpty = findViewById(R.id.tv_cart_empty);
        tvTotal = findViewById(R.id.tv_total);
        rvCart.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CartAdapter(this, this);
        rvCart.setAdapter(adapter);

        findViewById(R.id.tv_cart_back).setOnClickListener(v -> finish());
        Button btnCheckout = findViewById(R.id.btn_checkout);
        btnCheckout.setOnClickListener(v -> {
            if (adapter.getItemCount() == 0) {
                Toast.makeText(this, "购物车是空的", Toast.LENGTH_SHORT).show();
                return;
            }
            Intent intent = new Intent(this, CheckoutActivity.class);
            intent.putExtra("account", account);
            intent.putExtra("total", adapter.getTotal());
            intent.putIntegerArrayListExtra("cartIds", collectCartIds());
            startActivity(intent);
        });
    }

    private java.util.ArrayList<Integer> collectCartIds() {
        java.util.ArrayList<Integer> ids = new java.util.ArrayList<>();
        Cursor c = queryCart();
        if (c != null && c.moveToFirst()) {
            do { ids.add(c.getInt(c.getColumnIndexOrThrow("_id"))); } while (c.moveToNext());
        }
        if (c != null) c.close();
        return ids;
    }

    private Cursor queryCart() {
        // ContentProvider 不支持联表，先查购物车条目，再逐条查商品，合并成 MatrixCursor
        String[] cols = {"_id", "product_id", "quantity", "name", "price", "cover_path", "category"};
        android.database.MatrixCursor merged = new android.database.MatrixCursor(cols);

        Cursor cart = getContentResolver().query(
                MarketProvider.CART_URI, new String[]{"_id", "product_id", "quantity"},
                "user_id = ?", new String[]{String.valueOf(userId)}, null);
        if (cart != null && cart.moveToFirst()) {
            do {
                int cartId = cart.getInt(cart.getColumnIndexOrThrow("_id"));
                int productId = cart.getInt(cart.getColumnIndexOrThrow("product_id"));
                int qty = cart.getInt(cart.getColumnIndexOrThrow("quantity"));

                android.net.Uri itemUri = android.net.Uri.withAppendedPath(
                        MarketProvider.CONTENT_URI, String.valueOf(productId));
                Cursor p = getContentResolver().query(itemUri, null, null, null, null);
                String name = "商品已下架";
                int price = 0, coverIdx = -1, catIdx = -1;
                String cover = "", category = "";
                boolean skip = true;
                if (p != null && p.moveToFirst()) {
                    name = p.getString(p.getColumnIndexOrThrow("name"));
                    price = p.getInt(p.getColumnIndexOrThrow("price"));
                    int ci = p.getColumnIndex("cover_path");
                    int gi = p.getColumnIndex("category");
                    if (ci >= 0) cover = p.getString(ci);
                    if (gi >= 0) category = p.getString(gi);
                    String st = p.getString(p.getColumnIndex("status"));
                    String owner = p.getString(p.getColumnIndex("owner"));
                    // 只有“在售”且非自己发布的商品才能留在购物车
                    skip = !"在售".equals(st)
                            || (owner != null && account != null && owner.equals(account));
                }
                if (p != null) p.close();

                if (skip) {
                    // 清理这条无效购物车记录
                    Dao.removeCartItem(this, cartId);
                } else {
                    merged.addRow(new Object[]{cartId, productId, qty, name, price, cover, category});
                }
            } while (cart.moveToNext());
        }
        if (cart != null) cart.close();
        return merged;
    }

    private void reload() {
        Cursor c = queryCart();
        adapter.setCursor(c);
        tvTotal.setText("¥" + adapter.getTotal());
        tvEmpty.setVisibility(adapter.getItemCount() == 0 ? android.view.View.VISIBLE : android.view.View.GONE);
        rvCart.setVisibility(adapter.getItemCount() == 0 ? android.view.View.GONE : android.view.View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    @Override
    public void onQtyChanged(int cartId, int newQty) {
        Dao.updateCartQty(this, cartId, newQty);
        reload();
    }

    @Override
    public void onRemoved(int cartId) {
        Dao.removeCartItem(this, cartId);
        Toast.makeText(this, "已移出购物车", Toast.LENGTH_SHORT).show();
        reload();
    }
}
