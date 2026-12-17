package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

public class ReceiverOne extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        setResultCode(101);
        setResultData("ReceiverOne_OK");
        Toast.makeText(context, "【优先级100】ReceiverOne：校验通过", Toast.LENGTH_SHORT).show();
    }
}