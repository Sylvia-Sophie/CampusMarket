package com.example.campusmarket.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.campusmarket.OrderListActivity;
import com.example.campusmarket.R;
import com.example.campusmarket.SPUtil;
import com.example.campusmarket.provider.MarketProvider;

/**
 * 订单处理 Service（Started Service）：
 * 下单后在后台延时模拟处理，把订单状态从“待发货”更新为“已发货”，
 * 并在设置页“订单状态通知”开启时推送通知。
 */
public class OrderService extends Service {
    private static final String TAG = "OrderService";
    private static final String CHANNEL_ID = "order_status";
    private static final int NOTIFY_ID = 1001;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        final int orderId = intent.getIntExtra("order_id", -1);
        final String orderNo = intent.getStringExtra("order_no");
        if (orderId <= 0) {
            stopSelf();
            return START_NOT_STICKY;
        }

        // 后台线程：延时 3 秒模拟订单处理
        new Thread(() -> {
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) { }

            ContentValues values = new ContentValues();
            values.put("status", "已发货");
            int count = getContentResolver().update(
                    MarketProvider.ORDERS_URI, values, "_id = ?",
                    new String[]{String.valueOf(orderId)});
            Log.d(TAG, "订单 " + orderNo + " 状态更新为已发货，影响行数=" + count);

            new Handler(Looper.getMainLooper()).post(() -> {
                if (SPUtil.getBoolean(OrderService.this, "notice_enabled", true)) {
                    notifyOrderShipped(orderNo);
                }
                stopSelf(startId);
            });
        }).start();

        return START_NOT_STICKY;
    }

    private void notifyOrderShipped(String orderNo) {
        // 通知点击后打开订单列表
        Intent open = new Intent(this, OrderListActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "订单状态", NotificationManager.IMPORTANCE_DEFAULT);
            nm.createNotificationChannel(channel);
        }
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_more)
                .setContentTitle("订单状态更新")
                .setContentText("订单 " + orderNo + " 已发货")
                .setAutoCancel(true)
                .setContentIntent(pi);

        boolean canNotify = true;
        if (Build.VERSION.SDK_INT >= 33) {
            canNotify = checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                    == PackageManager.PERMISSION_GRANTED;
        }
        if (canNotify) {
            nm.notify(NOTIFY_ID, builder.build());
        } else {
            // 没有通知权限时用 Toast 兜底提示
            Toast.makeText(this, "订单 " + orderNo + " 已发货", Toast.LENGTH_SHORT).show();
        }
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
