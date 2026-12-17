package com.example.campusmarket.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.campusmarket.MarketContract;
import com.example.campusmarket.MarketDBHelper;

/**
 * 自定义内容提供者：把 5 张表统一包成 URI 接口。
 * 页面一律通过 ContentResolver 访问，不直接碰数据库。
 */
public class MarketProvider extends ContentProvider {

    // 兼容实验六旧代码引用的常量
    public static final String AUTHORITY = MarketContract.AUTHORITY;
    public static final String PATH_PRODUCTS = "products";
    public static final Uri CONTENT_URI = MarketContract.PRODUCTS_URI;

    public static final Uri USERS_URI = MarketContract.USERS_URI;
    public static final Uri CART_URI = MarketContract.CART_URI;
    public static final Uri ORDERS_URI = MarketContract.ORDERS_URI;
    public static final Uri ORDER_ITEMS_URI = MarketContract.ORDER_ITEMS_URI;

    public static final String TYPE_DIR = "vnd.android.cursor.dir/vnd.market.item";
    public static final String TYPE_ITEM = "vnd.android.cursor.item/vnd.market.item";

    private static final int CODE_PRODUCTS = 1;
    private static final int CODE_PRODUCT = 2;
    private static final int CODE_USERS = 10;
    private static final int CODE_USER = 11;
    private static final int CODE_CART = 20;
    private static final int CODE_CART_ITEM = 21;
    private static final int CODE_ORDERS = 30;
    private static final int CODE_ORDER = 31;
    private static final int CODE_ORDER_ITEMS = 40;
    private static final int CODE_ORDER_ITEM = 41;

    private static final UriMatcher URI_MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        URI_MATCHER.addURI(AUTHORITY, "products", CODE_PRODUCTS);
        URI_MATCHER.addURI(AUTHORITY, "products/#", CODE_PRODUCT);
        URI_MATCHER.addURI(AUTHORITY, "users", CODE_USERS);
        URI_MATCHER.addURI(AUTHORITY, "users/#", CODE_USER);
        URI_MATCHER.addURI(AUTHORITY, "cart", CODE_CART);
        URI_MATCHER.addURI(AUTHORITY, "cart/#", CODE_CART_ITEM);
        URI_MATCHER.addURI(AUTHORITY, "orders", CODE_ORDERS);
        URI_MATCHER.addURI(AUTHORITY, "orders/#", CODE_ORDER);
        URI_MATCHER.addURI(AUTHORITY, "order_items", CODE_ORDER_ITEMS);
        URI_MATCHER.addURI(AUTHORITY, "order_items/#", CODE_ORDER_ITEM);
    }

    private MarketDBHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = new MarketDBHelper(getContext());
        return true;
    }

    /** 根据 URI 编号返回对应的表名 */
    private String tableOf(int code) {
        switch (code) {
            case CODE_PRODUCTS:
            case CODE_PRODUCT:   return MarketDBHelper.TABLE_PRODUCTS;
            case CODE_USERS:
            case CODE_USER:      return MarketDBHelper.TABLE_USERS;
            case CODE_CART:
            case CODE_CART_ITEM: return MarketDBHelper.TABLE_CART;
            case CODE_ORDERS:
            case CODE_ORDER:     return MarketDBHelper.TABLE_ORDERS;
            case CODE_ORDER_ITEMS:
            case CODE_ORDER_ITEM:return MarketDBHelper.TABLE_ORDER_ITEMS;
            default:             return MarketDBHelper.TABLE_PRODUCTS;
        }
    }

    /** where 条件与参数的轻量载体 */
    private static class Where {
        final String clause;
        final String[] args;
        Where(String clause, String[] args) { this.clause = clause; this.args = args; }
    }

    /** 单项 URI（带 #）在 where 前拼上 _id 条件；集合 URI 原样返回 */
    private Where resolveWhere(Uri uri, int code, String selection, String[] selectionArgs) {
        boolean isItem = code == CODE_PRODUCT || code == CODE_USER || code == CODE_CART_ITEM
                || code == CODE_ORDER || code == CODE_ORDER_ITEM;
        if (!isItem) return new Where(selection, selectionArgs);
        String id = uri.getLastPathSegment();
        if (selection == null) return new Where("_id = ?", new String[]{id});
        String where = "_id = ? AND (" + selection + ")";
        String[] args = new String[selectionArgs.length + 1];
        args[0] = id;
        System.arraycopy(selectionArgs, 0, args, 1, selectionArgs.length);
        return new Where(where, args);
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        int code = URI_MATCHER.match(uri);
        String table = tableOf(code);
        Where w = resolveWhere(uri, code, selection, selectionArgs);
        String order = sortOrder != null ? sortOrder : "_id DESC";
        return db.query(table, projection, w.clause, w.args, null, null, order);
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @NonNull ContentValues values) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int code = URI_MATCHER.match(uri);
        String table = tableOf(code);
        long id = db.insert(table, null, values);
        if (id > 0) {
            notifyChange(code);
            return ContentUris.withAppendedId(uri, id);
        }
        return null;
    }

    @Override
    public int update(@NonNull Uri uri, @NonNull ContentValues values, @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int code = URI_MATCHER.match(uri);
        String table = tableOf(code);
        Where w = resolveWhere(uri, code, selection, selectionArgs);
        int count = db.update(table, values, w.clause, w.args);
        if (count > 0) notifyChange(code);
        return count;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int code = URI_MATCHER.match(uri);
        String table = tableOf(code);
        Where w = resolveWhere(uri, code, selection, selectionArgs);
        int count = db.delete(table, w.clause, w.args);
        if (count > 0) notifyChange(code);
        return count;
    }

    @Nullable
    @Override
    public String getType(@NonNull Uri uri) {
        int code = URI_MATCHER.match(uri);
        boolean isItem = code == CODE_PRODUCT || code == CODE_USER || code == CODE_CART_ITEM
                || code == CODE_ORDER || code == CODE_ORDER_ITEM;
        return isItem ? TYPE_ITEM : TYPE_DIR;
    }

    /** 数据变化统一出口：通知内容观察者 + 发自定义广播 */
    private void notifyChange(int code) {
        Uri changed = baseUriOf(code);
        getContext().getContentResolver().notifyChange(changed, null);
        // 商品变化额外通知商品集合 URI，保证主页观察者刷新
        if (code != CODE_PRODUCTS && code != CODE_PRODUCT) {
            getContext().getContentResolver().notifyChange(CONTENT_URI, null);
        }
        Intent intent = new Intent(MarketContract.ACTION_PRODUCT_CHANGED);
        intent.setPackage(getContext().getPackageName());
        getContext().sendBroadcast(intent);
    }

    private Uri baseUriOf(int code) {
        switch (code) {
            case CODE_USERS:
            case CODE_USER:       return USERS_URI;
            case CODE_CART:
            case CODE_CART_ITEM:  return CART_URI;
            case CODE_ORDERS:
            case CODE_ORDER:      return ORDERS_URI;
            case CODE_ORDER_ITEMS:
            case CODE_ORDER_ITEM: return ORDER_ITEMS_URI;
            default:              return CONTENT_URI;
        }
    }
}
