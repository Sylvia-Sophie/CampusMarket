package com.example.campusmarket;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * 数据库辅助类：校园集市完整数据表。
 * 在实验五/六的 products 表基础上，按期末选题6要求扩展为 5 张表。
 */
public class MarketDBHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "market.db";
    private static final int DB_VERSION = 3;

    public static final String TABLE_PRODUCTS = "products";
    public static final String TABLE_USERS = "users";
    public static final String TABLE_CART = "cart";
    public static final String TABLE_ORDERS = "orders";
    public static final String TABLE_ORDER_ITEMS = "order_items";

    // 兼容旧代码里的 MarketDBHelper.TABLE
    public static final String TABLE = TABLE_PRODUCTS;

    public MarketDBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 用户表：账号 + 密码哈希 + 昵称 + 手机号 + 头像路径
        db.execSQL("CREATE TABLE " + TABLE_USERS + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "account TEXT NOT NULL UNIQUE," +
                "password_hash TEXT NOT NULL," +
                "nickname TEXT," +
                "phone TEXT," +
                "avatar_path TEXT)");

        // 商品表：沿用实验五六字段，追加 seller_id/成色/封面/创建时间
        db.execSQL("CREATE TABLE " + TABLE_PRODUCTS + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "price INTEGER," +
                "category TEXT," +
                "desc TEXT," +
                "owner TEXT," +
                "status TEXT," +
                "seller_id INTEGER," +
                "condition TEXT," +
                "cover_path TEXT," +
                "created_at TEXT DEFAULT (datetime('now','localtime')))");

        // 购物车表
        db.execSQL("CREATE TABLE " + TABLE_CART + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "user_id INTEGER NOT NULL," +
                "product_id INTEGER NOT NULL," +
                "quantity INTEGER NOT NULL DEFAULT 1," +
                "UNIQUE(user_id, product_id))");

        // 订单表（orders 避开 SQL 关键字 order）
        db.execSQL("CREATE TABLE " + TABLE_ORDERS + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "order_no TEXT NOT NULL," +
                "user_id INTEGER," +
                "receiver TEXT," +
                "phone TEXT," +
                "total_amount INTEGER," +
                "status TEXT," +
                "created_at TEXT DEFAULT (datetime('now','localtime')))");

        // 订单明细表：商品名/价格快照，防止商品改价影响历史订单
        db.execSQL("CREATE TABLE " + TABLE_ORDER_ITEMS + " (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "order_id INTEGER NOT NULL," +
                "product_id INTEGER," +
                "product_name TEXT," +
                "price_snapshot INTEGER," +
                "quantity INTEGER)");

        seed(db);
    }

    private void seed(SQLiteDatabase db) {
        // 演示账号：账号 zhangsan / 密码 123456（MD5 见 MD5Util）
        db.execSQL("INSERT INTO users (account, password_hash, nickname, phone) VALUES " +
                "('zhangsan', 'e10adc3949ba59abbe56e057f20f883e', '张三', '13800000001')");
        db.execSQL("INSERT INTO users (account, password_hash, nickname, phone) VALUES " +
                "('lisi', 'e10adc3949ba59abbe56e057f20f883e', '李四', '13800000002')");

        db.execSQL("INSERT INTO products (name, price, category, desc, owner, status, seller_id, condition) VALUES " +
                "('小米 14 手机 256G 黑色 99新', 2899, '数码', '自用九成新，配件齐全，可小刀', 'zhangsan', '在售', 1, '99新')");
        db.execSQL("INSERT INTO products (name, price, category, desc, owner, status, seller_id, condition) VALUES " +
                "('高数教材 同济第七版 上下册', 25, '教材', '无笔记，封面完好', 'lisi', '在售', 2, '九成新')");
        db.execSQL("INSERT INTO products (name, price, category, desc, owner, status, seller_id, condition) VALUES " +
                "('捷安特山地自行车 27速 送车锁', 450, '生活', '骑了半年，车况良好', 'zhangsan', '在售', 1, '八成新')");
        db.execSQL("INSERT INTO products (name, price, category, desc, owner, status, seller_id, condition) VALUES " +
                "('优衣库羽绒服 黑色 L码', 180, '服饰', '冬天买的，只穿过两次', 'lisi', '已下架', 2, '全新')");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // v1 -> v2：实验六的单表结构升级为 5 张表，直接重建并写入初始数据
        if (oldVersion < 2) {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDER_ITEMS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_ORDERS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_CART);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_PRODUCTS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
            onCreate(db);
            return;
        }
        // v2 -> v3：新增用户头像字段，用 ALTER 增量升级，保留已有商品/订单数据
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE " + TABLE_USERS + " ADD COLUMN avatar_path TEXT");
        }
    }

    // ===== 兼容实验五六的旧方法（部分页面/报告代码仍会引用） =====
    public long insertProduct(String name, int price, String category, String desc, String owner) {
        SQLiteDatabase db = this.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("price", price);
        values.put("category", category);
        values.put("desc", desc);
        values.put("owner", owner);
        values.put("status", "在售");
        return db.insert(TABLE_PRODUCTS, null, values);
    }

    public Cursor queryProducts() {
        return this.getReadableDatabase().query(TABLE_PRODUCTS, null, null, null, null, null, "_id DESC");
    }

    public Cursor queryMyProducts(String owner) {
        return this.getReadableDatabase().query(TABLE_PRODUCTS, null, "owner = ?", new String[]{owner}, null, null, "_id DESC");
    }

    public int deleteProduct(int id) {
        return this.getWritableDatabase().delete(TABLE_PRODUCTS, "_id = ?", new String[]{String.valueOf(id)});
    }

    public int countProducts() {
        Cursor cursor = this.getReadableDatabase().rawQuery("SELECT COUNT(*) FROM " + TABLE_PRODUCTS, null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
            cursor.close();
        }
        return count;
    }
}
