package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;

/**
 * 商品详情页：按 id 单项 URI 查询，支持联系卖家（拨号）与加入购物车；
 * 自己的商品额外提供“编辑商品”和“下架/重新上架”，修改后本页即时刷新。
 */
public class DetailActivity extends AppCompatActivity {

    private String sellerPhone = "";
    private int productId = -1;
    private String owner = null;
    private String status = "";

    /** 编辑页回传结果：RESULT_OK 表示保存成功，需要刷新本页 */
    private final ActivityResultLauncher<Intent> editLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    loadProduct();
                    Toast.makeText(this, "修改已保存", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_detail);

        findViewById(R.id.tv_detail_back).setOnClickListener(v -> finish());

        productId = getIntent().getIntExtra("product_id", -1);
        if (productId == -1) return;

        loadProduct();
    }

    /** 读取商品并刷新界面 */
    private void loadProduct() {
        sellerPhone = "";
        owner = null;
        status = "";

        Uri itemUri = Uri.withAppendedPath(MarketProvider.CONTENT_URI, String.valueOf(productId));
        Cursor cursor = getContentResolver().query(itemUri, null, null, null, null);
        if (cursor == null || !cursor.moveToFirst()) {
            if (cursor != null) cursor.close();
            return;
        }

        String name = cursor.getString(cursor.getColumnIndexOrThrow("name"));
        int price = cursor.getInt(cursor.getColumnIndexOrThrow("price"));
        String category = cursor.getString(cursor.getColumnIndexOrThrow("category"));
        String condition = cursor.getString(cursor.getColumnIndexOrThrow("condition"));
        String desc = cursor.getString(cursor.getColumnIndexOrThrow("desc"));
        owner = cursor.getString(cursor.getColumnIndexOrThrow("owner"));
        status = cursor.getString(cursor.getColumnIndexOrThrow("status"));

        ImageView cover = findViewById(R.id.iv_detail_cover);
        ImageLoader.load(this, cover, cursor, "cover_path", "category");
        cursor.close();

        ((TextView) findViewById(R.id.tv_detail_name)).setText(name);
        ((TextView) findViewById(R.id.tv_detail_price)).setText("¥" + price);
        ((TextView) findViewById(R.id.tv_detail_category)).setText(
                "分类：" + (category == null ? "其他" : category)
                        + "　状态：" + (status == null ? "在售" : status));
        ((TextView) findViewById(R.id.tv_detail_condition)).setText("成色：" + (condition == null ? "—" : condition));
        ((TextView) findViewById(R.id.tv_detail_desc)).setText(desc == null ? "" : desc);

        // 卖家手机号：优先从 users 表按账号查
        sellerPhone = Dao.getPhone(this, owner);
        String sellerNick = Dao.getNickname(this, owner);
        ((TextView) findViewById(R.id.tv_detail_seller)).setText(
                "卖家：" + (sellerNick == null ? owner : sellerNick)
                        + (sellerPhone.isEmpty() ? "" : "  " + sellerPhone));

        String currentAccount = getIntent().getStringExtra("account");
        if (currentAccount == null) currentAccount = SPUtil.getLoginAccount(this);
        final String loginAccount = currentAccount;
        final boolean isMine = owner != null && owner.equals(loginAccount);
        final boolean onSale = "在售".equals(status);

        android.widget.Button btnContact = findViewById(R.id.btn_contact_seller);
        android.widget.Button btnEdit = findViewById(R.id.btn_edit);
        android.widget.Button btnAddCart = findViewById(R.id.btn_add_cart);
        android.widget.Button btnToggle = findViewById(R.id.btn_toggle_status);
        android.view.View llOwnerActions = findViewById(R.id.ll_owner_actions);

        btnContact.setOnClickListener(v -> {
            if (!sellerPhone.isEmpty()) {
                Intent dial = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + sellerPhone));
                startActivity(dial);
            } else {
                Toast.makeText(this, "该卖家未登记手机号", Toast.LENGTH_SHORT).show();
            }
        });

        // 自己的商品：不显示“联系卖家”和“自己的商品”，只留“编辑商品”和“下架该商品”
        btnContact.setVisibility(isMine ? android.view.View.GONE : android.view.View.VISIBLE);
        btnAddCart.setVisibility(isMine ? android.view.View.GONE : android.view.View.VISIBLE);
        btnEdit.setVisibility(isMine ? android.view.View.VISIBLE : android.view.View.GONE);
        llOwnerActions.setVisibility(isMine ? android.view.View.VISIBLE : android.view.View.GONE);
        if (isMine) {
            btnEdit.setOnClickListener(v -> {
                Intent intent = new Intent(this, PublishActivity.class);
                intent.putExtra("account", loginAccount);
                intent.putExtra("product_id", productId);
                editLauncher.launch(intent);
            });
            btnToggle.setText(onSale ? "下架该商品" : "重新上架");
            btnToggle.setOnClickListener(v -> {
                ContentValues values = new ContentValues();
                values.put("status", onSale ? "已下架" : "在售");
                int rows = getContentResolver().update(MarketProvider.CONTENT_URI, values,
                        "_id = ?", new String[]{String.valueOf(productId)});
                if (rows > 0) {
                    loadProduct();
                    Toast.makeText(this, onSale ? "商品已下架" : "商品已重新上架", Toast.LENGTH_SHORT).show();
                }
            });
        }

        if (!onSale) {
            btnAddCart.setText("已下架");
            btnAddCart.setAlpha(0.5f);
        } else if (isMine) {
            btnAddCart.setText("自己的商品");
            btnAddCart.setAlpha(0.5f);
        } else {
            btnAddCart.setText("加入购物车");
            btnAddCart.setAlpha(1f);
        }
        btnAddCart.setOnClickListener(v -> {
            if (!onSale) {
                Toast.makeText(this, "该商品已下架，无法加入购物车", Toast.LENGTH_SHORT).show();
                return;
            }
            if (isMine) {
                Toast.makeText(this, "不能购买自己发布的商品", Toast.LENGTH_SHORT).show();
                return;
            }
            String account = getIntent().getStringExtra("account");
            if (account == null) account = SPUtil.getLoginAccount(this);
            int userId = Dao.getUserId(this, account);
            if (userId <= 0) {
                Toast.makeText(this, "请先登录", Toast.LENGTH_SHORT).show();
                return;
            }
            Dao.addToCart(this, userId, productId);
            Toast.makeText(this, "已加入购物车", Toast.LENGTH_SHORT).show();
        });
    }
}
