package com.example.campusmarket;

import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * 网络工具：使用 HttpURLConnection 发起 HTTP GET 请求，
 * 用 org.json 解析 JSON 数据（第 9 章 网络编程知识点的落地）。
 */
public class HttpUtils {

    private static final String TAG = "HttpUtils";
    private static final int CONNECT_TIMEOUT = 8000;
    private static final int READ_TIMEOUT = 8000;

    /** 一条网络商品 */
    public static class RemoteProduct {
        public String title;
        public String description;
        public String category;
        public double price;
        public String thumbnail;
    }

    /**
     * 请求 JSON 接口并解析为商品列表。
     * 网络异常时返回 null，由调用方给出友好提示。
     */
    public static List<RemoteProduct> fetchProducts(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(CONNECT_TIMEOUT);
            conn.setReadTimeout(READ_TIMEOUT);
            conn.setRequestProperty("Accept", "application/json");

            int code = conn.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                Log.e(TAG, "HTTP 状态码异常: " + code);
                return null;
            }

            StringBuilder sb = new StringBuilder();
            try (InputStream is = conn.getInputStream();
                 BufferedReader br = new BufferedReader(new InputStreamReader(is, "UTF-8"))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }

            return parseProducts(sb.toString());
        } catch (Exception e) {
            Log.e(TAG, "网络请求失败: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    /** 解析 dummyjson 的 products 结构 */
    private static List<RemoteProduct> parseProducts(String json) {
        List<RemoteProduct> list = new ArrayList<>();
        try {
            JSONObject root = new JSONObject(json);
            JSONArray arr = root.optJSONArray("products");
            if (arr == null) return list;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                RemoteProduct p = new RemoteProduct();
                p.title = o.optString("title", "未知商品");
                p.description = o.optString("description", "");
                p.category = o.optString("category", "其他");
                p.price = o.optDouble("price", 0);
                p.thumbnail = o.optString("thumbnail", "");
                list.add(p);
            }
        } catch (Exception e) {
            Log.e(TAG, "JSON 解析失败: " + e.getMessage());
        }
        return list;
    }
}
