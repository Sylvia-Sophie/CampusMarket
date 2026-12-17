package com.example.campusmarket;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

/** 欢迎/闪屏页：应用启动入口，延时后按登录态跳转。 */
public class WelcomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Class<?> target = SPUtil.isLoggedIn(this) ? MainActivity.class : LoginActivity.class;
            startActivity(new Intent(this, target));
            finish();
        }, 1500);
    }
}
