package com.example.campusmarket;

import android.net.Uri;

/** 全应用的 URI、列名、广播 action 集中定义，Provider 与各页面共用。 */
public class MarketContract {

    public static final String AUTHORITY = "com.example.market.provider";

    // ---------- 广播 ----------
    public static final String ACTION_PRODUCT_CHANGED = "com.example.market.action.PRODUCT_CHANGED";
    public static final String EXTRA_PRODUCT_ID = "product_id";
    public static final String ACTION_ORDERED_DELETE = "com.example.market.action.ORDERED_DELETE";

    // ---------- products ----------
    public static final Uri PRODUCTS_URI = Uri.parse("content://" + AUTHORITY + "/products");

    // ---------- users ----------
    public static final Uri USERS_URI = Uri.parse("content://" + AUTHORITY + "/users");

    // ---------- cart ----------
    public static final Uri CART_URI = Uri.parse("content://" + AUTHORITY + "/cart");

    // ---------- orders ----------
    public static final Uri ORDERS_URI = Uri.parse("content://" + AUTHORITY + "/orders");

    // ---------- order_items ----------
    public static final Uri ORDER_ITEMS_URI = Uri.parse("content://" + AUTHORITY + "/order_items");

    /** 系统通讯录选联系人后回填的手机号，暂存在发布/结算页的 intent extra。 */
    public static final String EXTRA_CONTACT_PHONE = "contact_phone";
}
