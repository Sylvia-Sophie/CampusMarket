package com.example.campusmarket;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.widget.ImageView;

import java.io.FileInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** 图片加载与压缩工具：从本地路径按采样率压缩加载，无图时按分类显示彩色占位。 */
public class ImageLoader {

    /** 从 Cursor 的 cover_path 列加载商品图，失败则按 category 显示占位色块 */
    public static void load(Context context, ImageView iv, Cursor cursor, String coverCol, String categoryCol) {
        String path = "";
        String category = "";
        try {
            int ci = cursor.getColumnIndex(coverCol);
            if (ci >= 0) path = cursor.getString(ci);
            int gi = cursor.getColumnIndex(categoryCol);
            if (gi >= 0) category = cursor.getString(gi);
        } catch (Exception ignored) { }

        Bitmap bm = decodeSampled(path, 160, 160);
        if (bm != null) {
            iv.setImageBitmap(bm);
            iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
        } else {
            iv.setImageDrawable(placeholder(category));
            iv.setScaleType(ImageView.ScaleType.CENTER);
        }
    }

    /** 按目标尺寸采样压缩加载，避免大图 OOM */
    public static Bitmap decodeSampled(String path, int reqW, int reqH) {
        if (path == null || path.isEmpty()) return null;
        try (FileInputStream fis = new FileInputStream(path)) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(fis, null, options);
            int scale = 1;
            if (options.outHeight > reqH || options.outWidth > reqW) {
                scale = Math.max(
                        Math.round(options.outHeight / (float) reqH),
                        Math.round(options.outWidth / (float) reqW));
            }
            options.inJustDecodeBounds = false;
            options.inSampleSize = Math.max(1, scale);
            try (FileInputStream fis2 = new FileInputStream(path)) {
                return BitmapFactory.decodeStream(fis2, null, options);
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** 分类占位色块：数码蓝/教材橙/生活绿/服饰粉 */
    private static GradientDrawable placeholder(String category) {
        int color;
        if (category == null) color = 0xFF90A4AE;
        else if (category.contains("数码")) color = 0xFF64B5F6;
        else if (category.contains("教材")) color = 0xFFFFB74D;
        else if (category.contains("生活")) color = 0xFF81C784;
        else if (category.contains("服饰")) color = 0xFFF06292;
        else color = 0xFF90A4AE;
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(color);
        d.setCornerRadius(8);
        return d;
    }

    /** 网络图片内存缓存，避免重复下载 */
    private static final java.util.Map<String, Bitmap> MEM_CACHE = new java.util.HashMap<>();

    /**
     * 加载网络图片（第 9 章网络编程配套）：先查内存缓存，
     * 未命中则用 HttpURLConnection 下载并采样压缩。
     */
    public static void loadNetwork(final ImageView iv, final String url) {
        if (url == null || url.isEmpty()) {
            iv.setImageDrawable(placeholder(null));
            return;
        }
        Bitmap cached = MEM_CACHE.get(url);
        if (cached != null) {
            iv.setImageBitmap(cached);
            iv.setTag(url);
            return;
        }
        // 先显示占位，下载完成后回主线程更新
        iv.setImageDrawable(placeholder(null));
        iv.setTag(url);
        new Thread(() -> {
            Bitmap bm = null;
            HttpURLConnection conn = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                if (conn.getResponseCode() == HttpURLConnection.HTTP_OK) {
                    try (InputStream is = conn.getInputStream()) {
                        Bitmap src = BitmapFactory.decodeStream(is);
                        if (src != null) {
                            int max = 200;
                            float scale = Math.min(1f, max / (float) Math.max(src.getWidth(), src.getHeight()));
                            bm = Bitmap.createScaledBitmap(src,
                                    Math.max(1, (int) (src.getWidth() * scale)),
                                    Math.max(1, (int) (src.getHeight() * scale)), true);
                        }
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
            if (bm != null) {
                MEM_CACHE.put(url, bm);
                final Bitmap result = bm;
                iv.post(() -> {
                    if (url.equals(iv.getTag())) iv.setImageBitmap(result);
                });
            }
        }).start();
    }
}
