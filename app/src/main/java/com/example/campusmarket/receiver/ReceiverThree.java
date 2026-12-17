package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ReceiverThree extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        setResultData("ReceiverThree_DELETE");
        Toast.makeText(context, "【优先级0】ReceiverThree：执行最终放行", Toast.LENGTH_SHORT).show();
    }
}