package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ReceiverTwo extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        // 从Intent里读取开关，默认true（拦截）
        boolean needAbort = intent.getBooleanExtra("abort", true);
        if (needAbort) {
            abortBroadcast(); // 掐断广播！
            Toast.makeText(context, "【优先级50】ReceiverTwo：有人正在看，已拦截！", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(context, "【优先级50】ReceiverTwo：放行", Toast.LENGTH_SHORT).show();
        }
    }
}