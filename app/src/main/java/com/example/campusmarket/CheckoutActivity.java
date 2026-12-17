package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;
import com.example.campusmarket.service.OrderService;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * 结算页：从系统通讯录选收货人 → 提交订单。
 * 下单时把商品名/价格写入 order_items 做快照，之后商品改价不影响历史订单。
 */
public class CheckoutActivity extends AppCompatActivity {

    private EditText etReceiver, etPhone;
    private TextView tvItems, tvTotal;
    private String account;
    private int userId;
    private int total;
    private ArrayList<Integer> cartIds;
    private StringBuilder itemsText = new StringBuilder();
    // 下单所需的商品快照明细
    private final ArrayList<int[]> snapshot = new ArrayList<>(); // {productId, price, qty}
    private final ArrayList<String> snapshotNames = new ArrayList<>();

    private final ActivityResultLauncher<Intent> contactLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri contactUri = result.getData().getData();
                    if (contactUri == null) return;
                    Cursor c = getContentResolver().query(contactUri,
                            new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                    ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
                    if (c != null && c.moveToFirst()) {
                        String name = c.getString(0);
                        String phone = c.getString(1);
                        etReceiver.setText(name);
                        etPhone.setText(phone);
                        c.close();
                        Toast.makeText(this, "已填入通讯录联系人", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_checkout);

        etReceiver = findViewById(R.id.et_receiver);
        etPhone = findViewById(R.id.et_receiver_phone);
        tvItems = findViewById(R.id.tv_order_items);
        tvTotal = findViewById(R.id.tv_order_total);

        account = getIntent().getStringExtra("account");
        if (account == null) account = SPUtil.getLoginAccount(this);
        userId = Dao.getUserId(this, account);
        total = getIntent().getIntExtra("total", 0);
        cartIds = getIntent().getIntegerArrayListExtra("cartIds");
        if (cartIds == null) cartIds = new ArrayList<>();

        tvTotal.setText("¥" + total);
        buildOrderItems();

        findViewById(R.id.tv_checkout_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_pick_contact).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            contactLauncher.launch(intent);
        });
        findViewById(R.id.btn_place_order).setOnClickListener(v -> placeOrder());
    }

    /** 读取每个购物车条目对应的商品，生成商品清单与快照 */
    private void buildOrderItems() {
        for (Integer cartId : cartIds) {
            Cursor c = getContentResolver().query(
                    MarketProvider.CART_URI, new String[]{"product_id", "quantity"},
                    "_id = ?", new String[]{String.valueOf(cartId)}, null);
            if (c != null && c.moveToFirst()) {
                int productId = c.getInt(0);
                int qty = c.getInt(1);
                c.close();

                Uri itemUri = Uri.withAppendedPath(MarketProvider.CONTENT_URI, String.valueOf(productId));
                Cursor p = getContentResolver().query(itemUri, null, null, null, null);
                if (p != null && p.moveToFirst()) {
                    String name = p.getString(p.getColumnIndexOrThrow("name"));
                    int price = p.getInt(p.getColumnIndexOrThrow("price"));
                    String st = p.getString(p.getColumnIndex("status"));
                    String owner = p.getString(p.getColumnIndex("owner"));
                    p.close();
                    boolean mine = owner != null && owner.equals(account);
                    if (!"在售".equals(st) || mine) {
                        // 商品已下架或是自己发布的：从购物车移除并跳过
                        getContentResolver().delete(MarketProvider.CART_URI, "_id = ?",
                                new String[]{String.valueOf(cartId)});
                        continue;
                    }
                    snapshot.add(new int[]{productId, price, qty});
                    snapshotNames.add(name);
                    itemsText.append("· ").append(name).append("  ¥").append(price)
                            .append("  ×").append(qty).append("\n");
                }
            }
        }
        // 以实际有效商品重算总额，避免已下架商品计入
        int sum = 0;
        for (int[] s : snapshot) sum += s[1] * s[2];
        total = sum;
        tvTotal.setText("¥" + total);
        tvItems.setText(itemsText.length() == 0 ? "（无商品）" : itemsText.toString());
    }

    private void placeOrder() {
        String receiver = etReceiver.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        if (TextUtils.isEmpty(receiver)) {
            etReceiver.setError("请填写收货人");
            return;
        }
        if (TextUtils.isEmpty(phone)) {
            etPhone.setError("请填写电话");
            return;
        }
        if (snapshot.isEmpty()) {
            Toast.makeText(this, "没有可结算的商品", Toast.LENGTH_SHORT).show();
            return;
        }

        String orderNo = new SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(new Date())
                + String.format(Locale.getDefault(), "%03d", (int) (Math.random() * 1000));

        ContentValues order = new ContentValues();
        order.put("order_no", orderNo);
        order.put("user_id", userId);
        order.put("receiver", receiver);
        order.put("phone", phone);
        order.put("total_amount", total);
        order.put("status", "待发货");
        Uri orderUri = getContentResolver().insert(MarketProvider.ORDERS_URI, order);
        if (orderUri == null) {
            Toast.makeText(this, "下单失败", Toast.LENGTH_SHORT).show();
            return;
        }
        long orderId = Long.parseLong(orderUri.getLastPathSegment());

        // 写入订单明细（快照：商品名 + 下单时价格）
        for (int i = 0; i < snapshot.size(); i++) {
            int[] s = snapshot.get(i);
            ContentValues item = new ContentValues();
            item.put("order_id", orderId);
            item.put("product_id", s[0]);
            item.put("product_name", snapshotNames.get(i));
            item.put("price_snapshot", s[1]);
            item.put("quantity", s[2]);
            getContentResolver().insert(MarketProvider.ORDER_ITEMS_URI, item);
        }

        // 清空已下单的购物车条目
        for (Integer cartId : cartIds) {
            getContentResolver().delete(MarketProvider.CART_URI, "_id = ?",
                    new String[]{String.valueOf(cartId)});
        }

        // 启动后台 Service：延时把订单状态从“待发货”更新为“已发货”并通知
        Intent serviceIntent = new Intent(this, OrderService.class);
        serviceIntent.putExtra("order_id", (int) orderId);
        serviceIntent.putExtra("order_no", orderNo);
        startService(serviceIntent);

        Toast.makeText(this, "下单成功！订单号 " + orderNo, Toast.LENGTH_LONG).show();
        startActivity(new Intent(this, OrderListActivity.class).putExtra("account", account));
        finish();
    }
}
