package com.example.campusmarket;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

/** 设置页：订单通知开关（SharedPreferences 持久化）+ 版权说明（含姓名与学号）。 */
public class SettingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        findViewById(R.id.tv_settings_back).setOnClickListener(v -> finish());

        SwitchCompat swNotice = findViewById(R.id.sw_notice);
        TextView tvNoticeDesc = findViewById(R.id.tv_notice_desc);

        boolean noticeEnabled = SPUtil.getBoolean(this, "notice_enabled", true);
        swNotice.setChecked(noticeEnabled);
        tvNoticeDesc.setText(noticeEnabled
                ? "已开启：下单后订单状态变化会通知"
                : "已关闭：不推送订单状态通知");

        swNotice.setOnCheckedChangeListener((buttonView, isChecked) -> {
            SPUtil.putBoolean(this, "notice_enabled", isChecked);
            tvNoticeDesc.setText(isChecked
                    ? "已开启：下单后订单状态变化会通知"
                    : "已关闭：不推送订单状态通知");
        });

        // 整行可点击：点文字区域也能切换开关
        findViewById(R.id.row_notice).setOnClickListener(v ->
                swNotice.setChecked(!swNotice.isChecked()));

        TextView tvCopyright = findViewById(R.id.tv_copyright);
        tvCopyright.setText(
                "版本：CampusMarket 1.0 \n\n" +
                "开发作者：" + DeveloperInfo.NAME + "\n" +
                "学　　号：" + DeveloperInfo.STUDENT_ID + "\n" +
                "院　　校：" + DeveloperInfo.SCHOOL + "\n\n" +
                "版权所有 © 2026 " + DeveloperInfo.NAME + "。\n" +
                "本软件为移动应用开发技术课程设计作品，仅供学习交流使用。\n" +
                "未经作者许可，不得用于任何商业用途。");

        findViewById(R.id.btn_settings_logout).setOnClickListener(v -> {
            SPUtil.clear(this);
            Intent intent = new Intent(this, LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }
}
