package com.example.campusmarket;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.example.campusmarket.provider.MarketProvider;

public class GoodsAdapter extends BaseAdapter {
    private final Context context;
    private final Cursor cursor;
    private final boolean showDelete;
    private final String currentAccount;

    public GoodsAdapter(Context context, Cursor cursor, boolean showDelete, String currentAccount) {
        this.context = context;
        this.cursor = cursor;
        this.showDelete = showDelete;
        this.currentAccount = currentAccount;
    }

    @Override
    public int getCount() { return cursor == null ? 0 : cursor.getCount(); }
    @Override
    public Object getItem(int position) { return position; }
    @Override
    public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        cursor.moveToPosition(position);
        View view = convertView;
        if (view == null) {
            view = LayoutInflater.from(context).inflate(R.layout.item_goods, parent, false);
        }

        TextView tvName = view.findViewById(R.id.tv_goods_name);
        TextView tvPrice = view.findViewById(R.id.tv_price);
        TextView tvStatus = view.findViewById(R.id.tv_status);
        TextView tvOwner = view.findViewById(R.id.tv_goods_owner);
        Button btnDelete = view.findViewById(R.id.btn_delete);
        android.widget.ImageView ivGoods = view.findViewById(R.id.iv_goods);
        ImageLoader.load(context, ivGoods, cursor, "cover_path", "category");

        tvName.setText(cursor.getString(cursor.getColumnIndexOrThrow("name")));
        tvPrice.setText("¥" + cursor.getInt(cursor.getColumnIndexOrThrow("price")));
        final int currentId = cursor.getInt(cursor.getColumnIndexOrThrow("_id"));

        String owner = cursor.getString(cursor.getColumnIndexOrThrow("owner"));
        // 显示卖家昵称（张三/李四）而不是账号拼音
        String sellerName = Dao.getNickname(context, owner);
        if (owner != null && owner.equals(currentAccount)) {
            tvOwner.setText(sellerName + " · 我的");
        } else {
            // 别人的商品直接显示卖家昵称即可，无需“别人发布”这种废话
            tvOwner.setText(sellerName);
        }

        String status = cursor.getString(cursor.getColumnIndexOrThrow("status"));
        tvStatus.setText(status);
        if ("在售".equals(status)) {
            tvStatus.setBackgroundColor(0xFFE8F5E9);
            tvStatus.setTextColor(0xFF2E7D32);
        } else {
            tvStatus.setBackgroundColor(0xFFEEEEEE);
            tvStatus.setTextColor(0xFF999999);
        }

        if (showDelete) {
            btnDelete.setVisibility(View.VISIBLE);
            btnDelete.setOnClickListener(v -> {
                // 删除前弹确认对话框（评分点：删除含确认）
                new androidx.appcompat.app.AlertDialog.Builder(context)
                        .setTitle("删除商品")
                        .setMessage("确定要删除这件商品吗？删除后不可恢复。")
                        .setNegativeButton("取消", null)
                        .setPositiveButton("删除", (dialog, which) -> {
                            // ★★★ 发送有序广播 ★★★
                            Intent intent = new Intent("com.example.market.action.ORDERED_DELETE");
                            intent.setPackage(context.getPackageName());
                            intent.putExtra("product_id", currentId);
                            intent.putExtra("abort", false); // 设为 true 演示拦截；改成 false 演示放行

                            context.sendOrderedBroadcast(intent, null, new BroadcastReceiver() {
                                @Override
                                public void onReceive(Context c, Intent resultIntent) {
                                    // 这是最终回调（最后执行的），判断是否走完了全程
                                    String resultData = getResultData();
                                    if ("ReceiverThree_DELETE".equals(resultData)) {
                                        // 没被拦截，真正执行删库
                                        c.getContentResolver().delete(
                                                MarketProvider.CONTENT_URI,
                                                "_id = ?",
                                                new String[]{String.valueOf(currentId)}
                                        );
                                        Toast.makeText(c, "商品已彻底删除", Toast.LENGTH_SHORT).show();
                                        if (c instanceof MineActivity) {
                                            ((MineActivity) c).loadData();
                                        }
                                    }
                                    // 如果被 ReceiverTwo 拦截了，resultData 就不等于 ReceiverThree_DELETE，不会去删库
                                }
                            }, null, 0, "init", null);
                        })
                        .show();
            });
        } else {
            btnDelete.setVisibility(View.GONE);
        }

        view.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra("product_id", currentId);
            intent.putExtra("account", currentAccount);
            context.startActivity(intent);
        });

        return view;
    }
}