package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.example.campusmarket.provider.MarketProvider;

/**
 * 数据访问工具：所有数据库操作统一走 ContentResolver（内容提供者单一入口）。
 * 集中封装购物车、订单相关的多步操作，供各页面复用。
 */
public class Dao {

    /** 根据账号取 user._id，未找到返回 -1 */
    public static int getUserId(Context context, String account) {
        if (account == null) return -1;
        Cursor c = context.getContentResolver().query(
                MarketProvider.USERS_URI, new String[]{"_id"},
                "account = ?", new String[]{account}, null);
        int id = -1;
        if (c != null && c.moveToFirst()) id = c.getInt(0);
        if (c != null) c.close();
        return id;
    }

    /** 取用户昵称 */
    public static String getNickname(Context context, String account) {
        Cursor c = context.getContentResolver().query(
                MarketProvider.USERS_URI, new String[]{"nickname"},
                "account = ?", new String[]{account}, null);
        String name = account;
        if (c != null && c.moveToFirst()) {
            String n = c.getString(0);
            if (n != null && !n.isEmpty()) name = n;
        }
        if (c != null) c.close();
        return name;
    }

    /** 取用户手机号 */
    public static String getPhone(Context context, String account) {
        Cursor c = context.getContentResolver().query(
                MarketProvider.USERS_URI, new String[]{"phone"},
                "account = ?", new String[]{account}, null);
        String phone = "";
        if (c != null && c.moveToFirst()) {
            String p = c.getString(0);
            if (p != null) phone = p;
        }
        if (c != null) c.close();
        return phone;
    }

    /** 取用户头像路径（为空表示用昵称首字占位） */
    public static String getAvatarPath(Context context, String account) {
        if (account == null) return "";
        Cursor c = context.getContentResolver().query(
                MarketProvider.USERS_URI, new String[]{"avatar_path"},
                "account = ?", new String[]{account}, null);
        String path = "";
        if (c != null && c.moveToFirst()) {
            int i = c.getColumnIndex("avatar_path");
            if (i >= 0 && c.getString(i) != null) path = c.getString(i);
        }
        if (c != null) c.close();
        return path;
    }

    /** 保存用户头像路径 */
    public static void setAvatarPath(Context context, String account, String path) {
        ContentValues v = new ContentValues();
        v.put("avatar_path", path == null ? "" : path);
        context.getContentResolver().update(
                MarketProvider.USERS_URI, v, "account = ?", new String[]{account});
    }

    /** 商品加入购物车：已存在则数量 +1 */
    public static boolean addToCart(Context context, int userId, int productId) {
        Cursor c = context.getContentResolver().query(
                MarketProvider.CART_URI, new String[]{"_id", "quantity"},
                "user_id = ? AND product_id = ?",
                new String[]{String.valueOf(userId), String.valueOf(productId)}, null);
        if (c != null && c.moveToFirst()) {
            int cartId = c.getInt(0);
            int qty = c.getInt(1) + 1;
            c.close();
            ContentValues v = new ContentValues();
            v.put("quantity", qty);
            context.getContentResolver().update(
                    MarketProvider.CART_URI, v, "_id = ?",
                    new String[]{String.valueOf(cartId)});
        } else {
            if (c != null) c.close();
            ContentValues v = new ContentValues();
            v.put("user_id", userId);
            v.put("product_id", productId);
            v.put("quantity", 1);
            context.getContentResolver().insert(MarketProvider.CART_URI, v);
        }
        return true;
    }

    /** 修改购物车条目数量 */
    public static void updateCartQty(Context context, int cartId, int qty) {
        ContentValues v = new ContentValues();
        if (qty <= 0) {
            context.getContentResolver().delete(
                    MarketProvider.CART_URI, "_id = ?", new String[]{String.valueOf(cartId)});
        } else {
            v.put("quantity", qty);
            context.getContentResolver().update(
                    MarketProvider.CART_URI, v, "_id = ?", new String[]{String.valueOf(cartId)});
        }
    }

    /** 删除购物车条目 */
    public static void removeCartItem(Context context, int cartId) {
        context.getContentResolver().delete(
                MarketProvider.CART_URI, "_id = ?", new String[]{String.valueOf(cartId)});
    }

    /** 清空当前用户购物车 */
    public static void clearCart(Context context, int userId) {
        context.getContentResolver().delete(
                MarketProvider.CART_URI, "user_id = ?", new String[]{String.valueOf(userId)});
    }

    /** 购物车条目数（角标用），并顺带清理已下架/已删除商品 */
    public static int cartCount(Context context, int userId) {
        cleanupInvalidCart(context, userId);
        Cursor c = context.getContentResolver().query(
                MarketProvider.CART_URI, new String[]{"_id"},
                "user_id = ?", new String[]{String.valueOf(userId)}, null);
        int n = c == null ? 0 : c.getCount();
        if (c != null) c.close();
        return n;
    }

    /**
     * 清理历史脏数据：把自己发布的商品买给自己的订单记录删掉。
     * 现在新流程已禁止购买自己的商品，这里用于修正早期产生的无效订单。
     */
    public static void cleanupSelfOrders(Context context, int userId) {
        String account = SPUtil.getLoginAccount(context);
        if (account == null) return;

        // 1) 找出该用户订单下、属于自己发布的商品明细
        Cursor items = context.getContentResolver().query(
                MarketProvider.ORDER_ITEMS_URI, new String[]{"_id", "order_id", "product_id"},
                null, null, null);
        if (items == null) return;
        java.util.List<Integer> badItemIds = new java.util.ArrayList<>();
        java.util.Set<Integer> touchedOrders = new java.util.HashSet<>();
        if (items.moveToFirst()) {
            do {
                int itemId = items.getInt(items.getColumnIndexOrThrow("_id"));
                int orderId = items.getInt(items.getColumnIndexOrThrow("order_id"));
                int productId = items.getInt(items.getColumnIndexOrThrow("product_id"));
                android.net.Uri itemUri = android.net.Uri.withAppendedPath(
                        MarketProvider.CONTENT_URI, String.valueOf(productId));
                Cursor p = context.getContentResolver().query(itemUri,
                        new String[]{"owner"}, null, null, null);
                boolean mine = false;
                if (p != null && p.moveToFirst()) {
                    String owner = p.getString(0);
                    mine = owner != null && owner.equals(account);
                }
                if (p != null) p.close();
                if (mine) {
                    badItemIds.add(itemId);
                    touchedOrders.add(orderId);
                }
            } while (items.moveToNext());
        }
        items.close();

        for (int itemId : badItemIds) {
            context.getContentResolver().delete(MarketProvider.ORDER_ITEMS_URI,
                    "_id = ?", new String[]{String.valueOf(itemId)});
        }

        // 2) 删掉已经没有任何明细的订单
        for (int orderId : touchedOrders) {
            Cursor remain = context.getContentResolver().query(
                    MarketProvider.ORDER_ITEMS_URI, new String[]{"_id"},
                    "order_id = ?", new String[]{String.valueOf(orderId)}, null);
            int left = remain == null ? 0 : remain.getCount();
            if (remain != null) remain.close();
            if (left == 0) {
                context.getContentResolver().delete(MarketProvider.ORDERS_URI,
                        "_id = ?", new String[]{String.valueOf(orderId)});
            }
        }
    }

    /** 清理购物车里已下架、已不存在、或是自己发布的商品 */
    public static void cleanupInvalidCart(Context context, int userId) {
        String account = SPUtil.getLoginAccount(context);
        Cursor cart = context.getContentResolver().query(
                MarketProvider.CART_URI, new String[]{"_id", "product_id"},
                "user_id = ?", new String[]{String.valueOf(userId)}, null);
        if (cart == null) return;
        java.util.List<Integer> invalid = new java.util.ArrayList<>();
        if (cart.moveToFirst()) {
            do {
                int cartId = cart.getInt(cart.getColumnIndexOrThrow("_id"));
                int productId = cart.getInt(cart.getColumnIndexOrThrow("product_id"));
                android.net.Uri itemUri = android.net.Uri.withAppendedPath(
                        MarketProvider.CONTENT_URI, String.valueOf(productId));
                Cursor p = context.getContentResolver().query(itemUri,
                        new String[]{"status", "owner"}, null, null, null);
                boolean valid = false;
                if (p != null && p.moveToFirst()) {
                    String st = p.getString(0);
                    String owner = p.getString(1);
                    // 必须是“在售”，且不能是自己发布的商品
                    valid = "在售".equals(st)
                            && !(owner != null && account != null && owner.equals(account));
                }
                if (p != null) p.close();
                if (!valid) invalid.add(cartId);
            } while (cart.moveToNext());
        }
        cart.close();
        for (int id : invalid) {
            context.getContentResolver().delete(
                    MarketProvider.CART_URI, "_id = ?", new String[]{String.valueOf(id)});
        }
    }
}
