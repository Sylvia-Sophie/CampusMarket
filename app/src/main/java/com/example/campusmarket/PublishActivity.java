package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;

import java.io.File;
import java.io.FileOutputStream;

/** 发布页：ContentResolver 写入；支持通讯录联系人、商品图片压缩保存、成色选择。
 *  同时兼作“编辑商品”页：传入 product_id 时预填原数据并执行 update，保存后 setResult 回传。 */
public class PublishActivity extends AppCompatActivity {

    private EditText etDesc;
    private EditText etName, etPrice;
    private Spinner spCondition;
    private ImageView ivPreview;
    private TextView tvTitle;
    private Button btnPublish;
    private String coverPath = "";
    private int editProductId = -1;   // ≥0 表示处于编辑模式

    private final ActivityResultLauncher<Intent> contactLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri contactUri = result.getData().getData();
                    if (contactUri == null) return;
                    Cursor cursor = getContentResolver().query(contactUri,
                            new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
                    if (cursor != null && cursor.moveToFirst()) {
                        String phoneNumber = cursor.getString(0);
                        String oldDesc = etDesc.getText().toString();
                        etDesc.setText(oldDesc + (oldDesc.isEmpty() ? "" : "\n") + "联系人电话：" + phoneNumber);
                        cursor.close();
                        Toast.makeText(this, "已添加联系人号码", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<Intent> imageLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    if (imageUri == null) return;
                    coverPath = saveCompressedImage(imageUri);
                    if (coverPath != null && !coverPath.isEmpty()) {
                        Bitmap bm = ImageLoader.decodeSampled(coverPath, 300, 300);
                        ivPreview.setImageBitmap(bm);
                        ivPreview.setVisibility(ImageView.VISIBLE);
                        Toast.makeText(this, "图片已压缩保存", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_publish);

        etName = findViewById(R.id.et_publish_name);
        etPrice = findViewById(R.id.et_publish_price);
        etDesc = findViewById(R.id.et_publish_desc);
        spCondition = findViewById(R.id.sp_condition);
        ivPreview = findViewById(R.id.iv_publish_preview);
        tvTitle = findViewById(R.id.tv_publish_title);
        RadioGroup rgCategory = findViewById(R.id.rg_category);
        btnPublish = findViewById(R.id.btn_do_publish);
        Button btnCancel = findViewById(R.id.btn_cancel);
        Button btnPickContact = findViewById(R.id.btn_pick_contact);
        Button btnPickImage = findViewById(R.id.btn_pick_image);

        String accountExtra = getIntent().getStringExtra("account");
        final String owner = accountExtra == null ? SPUtil.getLoginAccount(this) : accountExtra;

        // 编辑模式：读取原商品数据预填表单
        editProductId = getIntent().getIntExtra("product_id", -1);
        boolean isEdit = editProductId > 0;
        if (isEdit) {
            tvTitle.setText("编辑商品");
            btnPublish.setText("保存修改");
        }

        ArrayAdapter<String> conditionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"全新", "99新", "九成新", "八成新", "七成新及以下"});
        conditionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spCondition.setAdapter(conditionAdapter);

        // 注意：必须在 Spinner 设置 adapter 之后回显，否则 setSelection 会被重置
        if (isEdit) loadProductForEdit(editProductId, rgCategory);

        btnCancel.setOnClickListener(v -> finish());
        btnPickContact.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
            contactLauncher.launch(intent);
        });
        btnPickImage.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            intent.setType("image/*");
            imageLauncher.launch(intent);
        });

        btnPublish.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String priceStr = etPrice.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();

            if (name.isEmpty() || priceStr.isEmpty()) {
                Toast.makeText(this, "名称和价格不能为空", Toast.LENGTH_SHORT).show();
                return;
            }
            int price;
            try {
                price = Integer.parseInt(priceStr);
            } catch (NumberFormatException e) {
                Toast.makeText(this, "请输入合法价格", Toast.LENGTH_SHORT).show();
                return;
            }

            RadioButton selectedRb = findViewById(rgCategory.getCheckedRadioButtonId());
            String category = selectedRb != null ? selectedRb.getText().toString() : "其他";
            String condition = spCondition.getSelectedItem().toString();
            int sellerId = Dao.getUserId(this, owner);

            ContentValues values = new ContentValues();
            values.put("name", name);
            values.put("price", price);
            values.put("category", category);
            values.put("desc", desc);
            values.put("owner", owner);
            values.put("seller_id", sellerId);
            values.put("condition", condition);
            values.put("cover_path", coverPath == null ? "" : coverPath);

            if (editProductId > 0) {
                // 编辑模式：执行 update，并回传结果给调用方（结果回传）
                // 注意：编辑不改动 status，商品是否在售由“下架/上架”按钮单独控制
                int rows = getContentResolver().update(
                        MarketProvider.CONTENT_URI, values, "_id = ?",
                        new String[]{String.valueOf(editProductId)});
                if (rows > 0) {
                    Toast.makeText(this, "修改成功", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK, new Intent().putExtra("product_id", editProductId));
                    finish();
                } else {
                    Toast.makeText(this, "修改失败，请重试", Toast.LENGTH_SHORT).show();
                }
                return;
            }

            values.put("status", "在售");
            if (getContentResolver().insert(MarketProvider.CONTENT_URI, values) != null) {
                Toast.makeText(this, "发布成功", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                Toast.makeText(this, "发布失败，请重试", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** 编辑模式：把原商品数据填入表单 */
    private void loadProductForEdit(int productId, RadioGroup rgCategory) {
        android.net.Uri itemUri = android.net.Uri.withAppendedPath(
                MarketProvider.CONTENT_URI, String.valueOf(productId));
        Cursor c = getContentResolver().query(itemUri, null, null, null, null);
        if (c == null || !c.moveToFirst()) {
            if (c != null) c.close();
            return;
        }
        etName.setText(c.getString(c.getColumnIndexOrThrow("name")));
        etPrice.setText(String.valueOf(c.getInt(c.getColumnIndexOrThrow("price"))));
        etDesc.setText(c.getString(c.getColumnIndexOrThrow("desc")));
        String condition = c.getString(c.getColumnIndexOrThrow("condition"));
        String category = c.getString(c.getColumnIndexOrThrow("category"));
        coverPath = c.getString(c.getColumnIndexOrThrow("cover_path"));
        c.close();

        // 成色回显
        if (condition != null) {
            for (int i = 0; i < spCondition.getCount(); i++) {
                if (spCondition.getItemAtPosition(i).toString().equals(condition)) {
                    spCondition.setSelection(i);
                    break;
                }
            }
        }
        // 分类回显
        if (category != null) {
            int[] ids = {R.id.rb_book, R.id.rb_digital, R.id.rb_life, R.id.rb_clothes};
            for (int id : ids) {
                RadioButton rb = findViewById(id);
                if (rb.getText().toString().equals(category)) {
                    rgCategory.check(id);
                    break;
                }
            }
        }
        // 封面图回显
        if (coverPath != null && !coverPath.isEmpty()) {
            Bitmap bm = ImageLoader.decodeSampled(coverPath, 300, 300);
            if (bm != null) {
                ivPreview.setImageBitmap(bm);
                ivPreview.setVisibility(ImageView.VISIBLE);
            }
        }
    }

    /** 从相册 Uri 读取图片，压缩后保存到应用内部目录，返回绝对路径 */
    private String saveCompressedImage(Uri imageUri) {
        try (java.io.InputStream is = getContentResolver().openInputStream(imageUri)) {
            Bitmap src = BitmapFactoryDecode(is);
            if (src == null) return "";
            // 压缩到最长边 720
            int max = 720;
            int w = src.getWidth(), h = src.getHeight();
            float scale = Math.min(1f, max / (float) Math.max(w, h));
            Bitmap out = Bitmap.createScaledBitmap(src,
                    Math.max(1, (int) (w * scale)), Math.max(1, (int) (h * scale)), true);
            File dir = new File(getFilesDir(), "covers");
            if (!dir.exists()) dir.mkdirs();
            File file = new File(dir, "cover_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(file)) {
                out.compress(Bitmap.CompressFormat.JPEG, 80, fos);
                fos.flush();
            }
            return file.getAbsolutePath();
        } catch (Exception e) {
            return "";
        }
    }

    private Bitmap BitmapFactoryDecode(java.io.InputStream is) {
        return android.graphics.BitmapFactory.decodeStream(is);
    }
}
