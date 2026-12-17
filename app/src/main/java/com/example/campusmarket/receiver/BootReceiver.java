package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.example.campusmarket.SPUtil;


public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            // 开机后把上次登录的账号从 SP 读出来，模拟自动登录
            String account = SPUtil.getAccount(context);
            if (!account.isEmpty()) {
                Log.d("BootReceiver", "检测到开机广播，自动登录账号：" + account);
            }
        }
    }
}