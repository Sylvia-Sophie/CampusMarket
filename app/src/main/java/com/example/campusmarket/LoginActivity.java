package com.example.campusmarket;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.campusmarket.provider.MarketProvider;

/** 登录页：对 users 表做真实校验（账号 + 密码MD5），支持记住我与登录态持久化。 */
public class LoginActivity extends AppCompatActivity {
    private EditText etAccount, etPassword;
    private CheckBox cbRemember;
    private Button btnLogin;
    private TextView tvRegister, tvSpHint;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etAccount = findViewById(R.id.et_account);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        btnLogin = findViewById(R.id.btn_login);
        tvRegister = findViewById(R.id.tv_register);
        tvSpHint = findViewById(R.id.tv_sp_hint);

        // 若已登录，直接进入主页
        if (SPUtil.isLoggedIn(this)) {
            goMain(SPUtil.getLoginAccount(this));
            return;
        }

        // 记住我：自动回填
        if (SPUtil.isRemembered(this)) {
            etAccount.setText(SPUtil.getAccount(this));
            etPassword.setText(SPUtil.getPassword(this));
            cbRemember.setChecked(true);
            if (tvSpHint != null) tvSpHint.setVisibility(View.VISIBLE);
        }

        btnLogin.setOnClickListener(v -> doLogin());
        tvRegister.setOnClickListener(v -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void doLogin() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(account)) {
            etAccount.setError("请输入账号");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("请输入密码");
            return;
        }

        // 真校验：查询 users 表
        Cursor cursor = getContentResolver().query(
                MarketProvider.USERS_URI,
                new String[]{"_id", "account", "password_hash", "nickname"},
                "account = ? AND password_hash = ?",
                new String[]{account, MD5Util.md5(password)}, null);

        if (cursor != null && cursor.moveToFirst()) {
            String nickname = cursor.getString(cursor.getColumnIndexOrThrow("nickname"));
            cursor.close();

            if (cbRemember.isChecked()) SPUtil.save(this, account, password);
            SPUtil.saveLogin(this, account, nickname);
            Toast.makeText(this, "登录成功，欢迎 " + nickname, Toast.LENGTH_SHORT).show();
            goMain(account);
        } else {
            if (cursor != null) cursor.close();
            Toast.makeText(this, "账号或密码错误", Toast.LENGTH_SHORT).show();
        }
    }

    private void goMain(String account) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra("account", account);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}
