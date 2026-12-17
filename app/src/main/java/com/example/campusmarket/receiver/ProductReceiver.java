package com.example.campusmarket.receiver;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import com.example.campusmarket.MarketContract;

/** 自定义广播接收者：收到商品变化广播后只记录日志，界面由 ContentObserver 自动刷新。 */
public class ProductReceiver extends BroadcastReceiver {
    private static final String TAG = "ProductReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (MarketContract.ACTION_PRODUCT_CHANGED.equals(action)) {
            long id = intent.getLongExtra(MarketContract.EXTRA_PRODUCT_ID, -1);
            Log.d(TAG, "收到商品变化广播，商品 ID = " + id);
        }
    }
}
