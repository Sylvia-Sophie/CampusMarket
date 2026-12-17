package com.example.campusmarket;

import android.database.ContentObserver;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.provider.MarketProvider;

/** 订单列表页：查看历史订单及快照明细；Service 更新状态后自动刷新。 */
public class OrderListActivity extends AppCompatActivity {

    private RecyclerView rvOrders;
    private TextView tvEmpty;
    private OrderAdapter adapter;
    private String account;
    private int userId;
    private ContentObserver observer;
    private boolean cleaning = false; // 防止清理写库触发 observer 造成循环刷新

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_order_list);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);
        userId = Dao.getUserId(this, account);

        rvOrders = findViewById(R.id.rv_orders);
        tvEmpty = findViewById(R.id.tv_order_empty);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter(this);
        rvOrders.setAdapter(adapter);

        findViewById(R.id.tv_order_back).setOnClickListener(v -> finish());

        // 订单数据变化（如 Service 更新状态）时自动刷新列表
        observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                reload();
            }
        };
        getContentResolver().registerContentObserver(MarketProvider.ORDERS_URI, true, observer);
    }

    private void reload() {
        reload(true);
    }

    /** @param cleanup 是否顺带清理“自己买自己商品”的历史无效订单 */
    private void reload(boolean cleanup) {
        // 先清理“自己买自己商品”的历史无效订单（清理会写库，用标志位防止自触发循环）
        if (cleanup && !cleaning) {
            cleaning = true;
            try {
                Dao.cleanupSelfOrders(this, userId);
            } finally {
                cleaning = false;
            }
        }
        Cursor c = getContentResolver().query(
                MarketProvider.ORDERS_URI, null,
                "user_id = ?", new String[]{String.valueOf(userId)}, null);
        adapter.setCursor(c);
        boolean empty = adapter.getItemCount() == 0;
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvOrders.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (observer != null) getContentResolver().unregisterContentObserver(observer);
    }
}
