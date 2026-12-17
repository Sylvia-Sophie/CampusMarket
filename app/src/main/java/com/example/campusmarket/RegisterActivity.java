package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;

/** 注册页：校验合法性 → 查重 → 通过 Provider 写入 users 表（密码 MD5 哈希）。 */
public class RegisterActivity extends AppCompatActivity {

    private EditText etAccount, etNickname, etPhone, etPwd, etPwd2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etAccount = findViewById(R.id.et_reg_account);
        etNickname = findViewById(R.id.et_reg_nickname);
        etPhone = findViewById(R.id.et_reg_phone);
        etPwd = findViewById(R.id.et_reg_password);
        etPwd2 = findViewById(R.id.et_reg_password2);
        Button btnRegister = findViewById(R.id.btn_do_register);
        TextView tvToLogin = findViewById(R.id.tv_to_login);

        tvToLogin.setOnClickListener(v -> finish());
        btnRegister.setOnClickListener(v -> doRegister());
    }

    private void doRegister() {
        String account = etAccount.getText().toString().trim();
        String nickname = etNickname.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String pwd = etPwd.getText().toString().trim();
        String pwd2 = etPwd2.getText().toString().trim();

        if (TextUtils.isEmpty(account)) {
            etAccount.setError("请输入账号");
            return;
        }
        if (!account.matches("[A-Za-z0-9_]{3,16}")) {
            etAccount.setError("账号限3-16位字母数字下划线");
            return;
        }
        if (TextUtils.isEmpty(pwd) || pwd.length() < 6) {
            etPwd.setError("密码至少6位");
            return;
        }
        if (!pwd.equals(pwd2)) {
            etPwd2.setError("两次密码不一致");
            return;
        }

        // 查重：账号是否已存在
        Cursor cursor = getContentResolver().query(
                MarketProvider.USERS_URI,
                new String[]{"_id"}, "account = ?", new String[]{account}, null);
        boolean exists = cursor != null && cursor.getCount() > 0;
        if (cursor != null) cursor.close();
        if (exists) {
            etAccount.setError("该账号已被注册");
            return;
        }

        ContentValues values = new ContentValues();
        values.put("account", account);
        values.put("password_hash", MD5Util.md5(pwd));
        values.put("nickname", TextUtils.isEmpty(nickname) ? account : nickname);
        values.put("phone", phone);

        if (getContentResolver().insert(MarketProvider.USERS_URI, values) != null) {
            Toast.makeText(this, "注册成功，请登录", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "注册失败，请重试", Toast.LENGTH_SHORT).show();
        }
    }
}
