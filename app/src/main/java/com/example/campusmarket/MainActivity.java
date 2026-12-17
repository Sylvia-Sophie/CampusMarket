package com.example.campusmarket;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.database.Cursor;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;
import com.example.campusmarket.receiver.ProductReceiver;

/** 主界面：商品列表（Provider + 自动刷新）+ 搜索 + 底部导航。 */
public class MainActivity extends AppCompatActivity {

    private TextView tvWelcome;
    private TextView tvCountTotal, tvCountMine, tvCountOff;
    private ListView lvGoods;
    private TextView tvMine, tvPublish, tvCart, tvOrders, tvSearch;
    private EditText etSearch;

    private String account;
    private String keyword = "";
    private String statusFilter = null; // null=全部，或“在售”/“已下架”
    private ContentObserver observer;
    private ProductReceiver productReceiver;
    private BroadcastReceiver networkReceiver;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvWelcome = findViewById(R.id.tv_welcome);
        tvCountTotal = findViewById(R.id.tv_count_total);
        tvCountMine = findViewById(R.id.tv_count_mine);
        tvCountOff = findViewById(R.id.tv_count_off);
        lvGoods = findViewById(R.id.lv_goods);
        tvPublish = findViewById(R.id.tv_publish);
        tvMine = findViewById(R.id.tv_mine);
        tvCart = findViewById(R.id.tv_cart);
        tvOrders = findViewById(R.id.tv_orders);
        tvSearch = findViewById(R.id.tv_search);
        etSearch = findViewById(R.id.et_search);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);
        if (account != null) tvWelcome.setText("你好，" + Dao.getNickname(this, account));

        tvPublish.setOnClickListener(v -> {
            Intent intent = new Intent(this, PublishActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        tvCart.setOnClickListener(v -> {
            Intent intent = new Intent(this, CartActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        tvOrders.setOnClickListener(v -> {
            Intent intent = new Intent(this, OrderListActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        tvMine.setOnClickListener(v -> {
            Intent intent = new Intent(this, MineActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        // 搜索：直接呈现结果，不再弹 Toast
        tvSearch.setOnClickListener(v -> {
            keyword = etSearch.getText().toString().trim();
            statusFilter = null; // 搜索时清除分类筛选
            loadData();
        });

        // 三个统计项点击：他人商品 / 我的发布（跳“我的”页）/ 他人下架
        findViewById(R.id.stat_all).setOnClickListener(v -> {
            statusFilter = null;
            etSearch.setText("");
            keyword = "";
            loadData();
        });
        findViewById(R.id.stat_mine).setOnClickListener(v -> {
            Intent intent = new Intent(this, MineActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        findViewById(R.id.stat_off).setOnClickListener(v -> {
            statusFilter = "已下架";
            etSearch.setText("");
            keyword = "";
            loadData();
        });

        // 输入框被清空时立即恢复显示全部，避免旧的搜索关键词残留导致只剩一条
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (s.length() == 0 && !keyword.isEmpty()) {
                    keyword = "";
                    loadData();
                }
            }
            @Override public void afterTextChanged(android.text.Editable s) { }
        });

        // 内容观察者：数据变化自动刷新
        observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                // 静默自动刷新，不弹提示
                loadData();
            }
        };
        getContentResolver().registerContentObserver(MarketProvider.CONTENT_URI, true, observer);

        // 自定义广播接收者
        productReceiver = new ProductReceiver();
        IntentFilter filter = new IntentFilter(MarketContract.ACTION_PRODUCT_CHANGED);
        registerReceiver(productReceiver, filter, Context.RECEIVER_NOT_EXPORTED);

        // 网络变化监听（静默，仅记录日志）
        IntentFilter networkFilter = new IntentFilter(android.net.ConnectivityManager.CONNECTIVITY_ACTION);
        networkReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                android.util.Log.d("MainActivity", "网络状态发生变化");
            }
        };
        registerReceiver(networkReceiver, networkFilter, Context.RECEIVER_NOT_EXPORTED);

        loadData();
    }

    private void loadData() {
        // 每次都以输入框的当前内容为准，杜绝关键词残留
        keyword = etSearch.getText().toString().trim();

        // ① 列表查询：叠加搜索关键字与状态筛选
        StringBuilder sel = new StringBuilder();
        java.util.List<String> selArgs = new java.util.ArrayList<>();
        // 首页只展示别人的商品；自己的商品统一在“我的”页管理
        if (account != null) {
            sel.append("owner != ?");
            selArgs.add(account);
        }
        if (!keyword.isEmpty()) {
            if (sel.length() > 0) sel.append(" AND ");
            sel.append("(name LIKE ? OR desc LIKE ?)");
            selArgs.add("%" + keyword + "%");
            selArgs.add("%" + keyword + "%");
        }
        // 有搜索词时在全部商品中搜索；无搜索词时才应用“已下架”筛选
        if (statusFilter != null && keyword.isEmpty()) {
            if (sel.length() > 0) sel.append(" AND ");
            sel.append("status = ?");
            selArgs.add(statusFilter);
        }
        String selection = sel.length() == 0 ? null : sel.toString();
        String[] args = selArgs.isEmpty() ? null : selArgs.toArray(new String[0]);

        Cursor cursor = getContentResolver().query(
                MarketProvider.CONTENT_URI, null, selection, args, "_id DESC");

        GoodsAdapter adapter = new GoodsAdapter(this, cursor, false, account);
        lvGoods.setAdapter(adapter);

        // ② 统计查询：始终基于全部商品，不受筛选影响
        Cursor all = getContentResolver().query(MarketProvider.CONTENT_URI, null, null, null, null);
        int total = 0, mineCount = 0, offCount = 0;
        if (all != null) {
            if (all.moveToFirst()) {
                do {
                    String owner = all.getString(all.getColumnIndexOrThrow("owner"));
                    String status = all.getString(all.getColumnIndexOrThrow("status"));
                    boolean mine = account != null && account.equals(owner);
                    if (mine) mineCount++;
                    else {
                        // 列表中可见的他人商品
                        total++;
                        if ("已下架".equals(status)) offCount++;
                    }
                } while (all.moveToNext());
            }
            all.close();
        }
        tvCountTotal.setText(String.valueOf(total));
        tvCountMine.setText(String.valueOf(mineCount));
        tvCountOff.setText(String.valueOf(offCount));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (observer != null) getContentResolver().unregisterContentObserver(observer);
        if (productReceiver != null) unregisterReceiver(productReceiver);
        if (networkReceiver != null) unregisterReceiver(networkReceiver);
    }
}
