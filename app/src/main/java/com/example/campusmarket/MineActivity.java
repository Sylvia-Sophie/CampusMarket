package com.example.campusmarket;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;
import com.example.campusmarket.receiver.ReceiverOne;
import com.example.campusmarket.receiver.ReceiverTwo;
import com.example.campusmarket.receiver.ReceiverThree;

public class MineActivity extends AppCompatActivity {
    private ListView lvMyGoods;
    private TextView tvAccount, tvMyListTitle, tvMyPublishCount;
    private TextView tvOrderCount, tvCartCount, tvAvatar, tvMineSub;
    private ImageView ivAvatar;
    private String account;

    // ★ 声明三个接收者变量
    private ReceiverOne receiverOne;
    private ReceiverTwo receiverTwo;
    private ReceiverThree receiverThree;

    /** 从系统相册选择头像（GetContent 返回带临时读权限的 Uri，比 ACTION_PICK 稳定） */
    private final ActivityResultLauncher<String> avatarLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                String path = saveAvatar(uri);
                if (!path.isEmpty()) {
                    Dao.setAvatarPath(this, account, path);
                    showAvatar(path);
                    Toast.makeText(this, "头像已更新", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mine);

        lvMyGoods = findViewById(R.id.lv_my_goods);
        tvAccount = findViewById(R.id.tv_mine_account);
        tvMyListTitle = findViewById(R.id.tv_my_list_title);
        tvMyPublishCount = findViewById(R.id.tv_my_publish_count);
        tvOrderCount = findViewById(R.id.tv_order_count);
        tvCartCount = findViewById(R.id.tv_cart_count);
        tvAvatar = findViewById(R.id.tv_avatar);
        ivAvatar = findViewById(R.id.iv_avatar);
        tvMineSub = findViewById(R.id.tv_mine_sub);
        Button btnLogout = findViewById(R.id.btn_logout);
        TextView tvToSettings = findViewById(R.id.tv_to_settings);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);
        if (account != null) {
            // 显示昵称而不是账号拼音
            String nickname = Dao.getNickname(this, account);
            tvAccount.setText(nickname);
            tvAvatar.setText(nickname.isEmpty() ? "我" : nickname.substring(0, 1));
            // 隐私考虑：不在个人页展示手机号，只显示简洁身份文案
            tvMineSub.setText("简介：这个人很神秘~");
            // 有自定义头像则显示图片，否则显示昵称首字
            String avatarPath = Dao.getAvatarPath(this, account);
            if (!avatarPath.isEmpty()) showAvatar(avatarPath);
        }

        // 点击头像 → 从系统相册选择图片
        findViewById(R.id.fl_avatar).setOnClickListener(v ->
                avatarLauncher.launch("image/*"));

        // 三个统计项均可点击
        findViewById(R.id.stat_publish).setOnClickListener(v ->
                Toast.makeText(this, "我的发布共 " + tvMyPublishCount.getText() + " 件", Toast.LENGTH_SHORT).show());
        findViewById(R.id.stat_orders).setOnClickListener(v -> {
            Intent intent = new Intent(MineActivity.this, OrderListActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });
        findViewById(R.id.stat_cart).setOnClickListener(v -> {
            Intent intent = new Intent(MineActivity.this, CartActivity.class);
            intent.putExtra("account", account);
            startActivity(intent);
        });

        TextView tvMineBack = findViewById(R.id.tv_mine_back);
        tvMineBack.setOnClickListener(v -> finish());
        tvToSettings.setOnClickListener(v ->
                startActivity(new Intent(MineActivity.this, SettingsActivity.class)));
        // 集市公告（第 9 章网络编程）
        findViewById(R.id.tv_to_news).setOnClickListener(v ->
                startActivity(new Intent(MineActivity.this, NewsActivity.class)));

        // 退出登录
        btnLogout.setOnClickListener(v -> {
            SPUtil.clear(this);
            Toast.makeText(this, "已退出登录", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(MineActivity.this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
        //  在这里加：注册三个有序广播接收者，并设置优先级
        receiverOne = new ReceiverOne();
        IntentFilter filterOne = new IntentFilter("com.example.market.action.ORDERED_DELETE");
        filterOne.setPriority(100);
        registerReceiver(receiverOne, filterOne, Context.RECEIVER_NOT_EXPORTED);

        receiverTwo = new ReceiverTwo();
        IntentFilter filterTwo = new IntentFilter("com.example.market.action.ORDERED_DELETE");
        filterTwo.setPriority(50);
        registerReceiver(receiverTwo, filterTwo, Context.RECEIVER_NOT_EXPORTED);

        receiverThree = new ReceiverThree();
        IntentFilter filterThree = new IntentFilter("com.example.market.action.ORDERED_DELETE");
        filterThree.setPriority(0);
        registerReceiver(receiverThree, filterThree, Context.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    public void loadData() {
        Cursor cursor = getContentResolver().query(
                MarketProvider.CONTENT_URI,
                null,
                "owner = ?",
                new String[]{account},
                null);
        GoodsAdapter adapter = new GoodsAdapter(this, cursor, true, account);
        lvMyGoods.setAdapter(adapter);

        int count = cursor.getCount();
        tvMyListTitle.setText("我的发布 共 " + count + " 条");
        tvMyPublishCount.setText(String.valueOf(count));

        // 真实数据：我的订单数（orders 表按 user_id）+ 购物车条目数
        int userId = Dao.getUserId(this, account);
        // 清理“自己买自己商品”的历史无效订单，保证统计准确
        Dao.cleanupSelfOrders(this, userId);
        Cursor orders = getContentResolver().query(
                MarketProvider.ORDERS_URI, new String[]{"_id"},
                "user_id = ?", new String[]{String.valueOf(userId)}, null);
        int orderCount = orders == null ? 0 : orders.getCount();
        if (orders != null) orders.close();
        tvOrderCount.setText(String.valueOf(orderCount));
        tvCartCount.setText(String.valueOf(Dao.cartCount(this, userId)));
    }

    //  新增 onDestroy：注销广播，防止内存泄漏
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (receiverOne != null) unregisterReceiver(receiverOne);
        if (receiverTwo != null) unregisterReceiver(receiverTwo);
        if (receiverThree != null) unregisterReceiver(receiverThree);
    }

    /** 显示自定义头像（失败则回退到昵称首字） */
    private void showAvatar(String path) {
        Bitmap bm = ImageLoader.decodeSampled(path, 200, 200);
        if (bm != null) {
            ivAvatar.setImageBitmap(bm);
            ivAvatar.setVisibility(ImageView.VISIBLE);
            tvAvatar.setVisibility(TextView.GONE);
        }
    }

    /** 读取相册图片并压缩保存到应用私有目录，返回绝对路径 */
    private String saveAvatar(Uri imageUri) {
        try (java.io.InputStream is = getContentResolver().openInputStream(imageUri)) {
            Bitmap src = android.graphics.BitmapFactory.decodeStream(is);
            if (src == null) return "";
            int max = 400;
            int w = src.getWidth(), h = src.getHeight();
            float scale = Math.min(1f, max / (float) Math.max(w, h));
            Bitmap out = Bitmap.createScaledBitmap(src,
                    Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)), true);
            java.io.File dir = new java.io.File(getFilesDir(), "avatars");
            if (!dir.exists()) dir.mkdirs();
            java.io.File file = new java.io.File(dir, "avatar_" + account + ".jpg");
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(file)) {
                out.compress(Bitmap.CompressFormat.JPEG, 85, fos);
                fos.flush();
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            Toast.makeText(this, "头像保存失败", Toast.LENGTH_SHORT).show();
            return "";
        }
    }
}