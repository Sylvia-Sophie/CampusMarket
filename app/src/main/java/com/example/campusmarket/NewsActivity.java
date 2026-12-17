package com.example.campusmarket;

import android.content.ContentValues;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.campusmarket.provider.MarketProvider;

import java.util.ArrayList;
import java.util.List;

/**
 * 网上商城页（第 9 章 网络编程落点）：
 * 后台线程用 HttpURLConnection 请求 JSON 接口，org.json 解析后用 RecyclerView 展示；
 * 点击“同步”把该商品写入本地 SQLite（网络数据 → 本地入库）。
 */
public class NewsActivity extends AppCompatActivity {

    private static final String NEWS_URL = "https://dummyjson.com/products?limit=10";
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private RecyclerView rvNews;
    private TextView tvStatus;
    private NewsAdapter adapter;
    private Thread worker;
    private String account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_news);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);

        rvNews = findViewById(R.id.rv_news);
        tvStatus = findViewById(R.id.tv_news_status);
        rvNews.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NewsAdapter();
        adapter.setHost(this);
        rvNews.setAdapter(adapter);

        findViewById(R.id.tv_news_back).setOnClickListener(v -> finish());
        findViewById(R.id.tv_news_refresh).setOnClickListener(v -> loadNews());

        loadNews();
    }

    /** 联网加载：子线程请求，主线程更新 UI */
    private void loadNews() {
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText("正在从网络加载网上商城数据…");
        rvNews.setVisibility(View.GONE);

        if (worker != null) worker.interrupt();
        worker = new Thread(() -> {
            final List<HttpUtils.RemoteProduct> data = HttpUtils.fetchProducts(NEWS_URL);
            mainHandler.post(() -> {
                if (isFinishing()) return;
                if (data == null) {
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setText("网络不可用，请检查网络后点击右上角“刷新”重试。");
                    rvNews.setVisibility(View.GONE);
                } else if (data.isEmpty()) {
                    tvStatus.setVisibility(View.VISIBLE);
                    tvStatus.setText("暂时没有数据。");
                    rvNews.setVisibility(View.GONE);
                } else {
                    tvStatus.setVisibility(View.GONE);
                    rvNews.setVisibility(View.VISIBLE);
                    adapter.setData(data);
                }
            });
        });
        worker.start();
    }

    /** 把网络商品同步到本地 SQLite */
    private void syncToLocal(HttpUtils.RemoteProduct p) {
        ContentValues values = new ContentValues();
        values.put("name", p.title);
        values.put("price", (int) Math.round(p.price));
        values.put("category", "其他");
        values.put("desc", p.description);
        values.put("owner", account == null ? "lisi" : account);
        values.put("status", "在售");
        values.put("seller_id", Dao.getUserId(this, account));
        values.put("condition", "九成新");
        values.put("cover_path", "");
        if (getContentResolver().insert(MarketProvider.CONTENT_URI, values) != null) {
            Toast.makeText(this, "已同步到集市：" + p.title, Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "同步失败", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (worker != null) worker.interrupt();
    }

    /** 网上商城列表适配器 */
    static class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.VH> {
        private final List<HttpUtils.RemoteProduct> data = new ArrayList<>();
        private NewsActivity host;

        void setHost(NewsActivity h) { this.host = h; }

        void setData(List<HttpUtils.RemoteProduct> list) {
            data.clear();
            data.addAll(list);
            notifyDataSetChanged();
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_news, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            HttpUtils.RemoteProduct p = data.get(position);
            holder.tvTitle.setText(p.title);
            holder.tvBody.setText(p.category + " · " + p.description);
            holder.tvPrice.setText("¥" + Math.round(p.price));
            ImageLoader.loadNetwork(holder.ivImg, p.thumbnail);
            holder.btnSync.setOnClickListener(v -> {
                if (host != null) host.syncToLocal(p);
            });
        }

        @Override
        public int getItemCount() {
            return data.size();
        }

        static class VH extends RecyclerView.ViewHolder {
            final TextView tvTitle, tvBody, tvPrice;
            final ImageView ivImg;
            final Button btnSync;
            VH(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tv_news_title);
                tvBody = v.findViewById(R.id.tv_news_body);
                tvPrice = v.findViewById(R.id.tv_news_price);
                ivImg = v.findViewById(R.id.iv_news_img);
                btnSync = v.findViewById(R.id.btn_sync);
            }
        }
    }
}
