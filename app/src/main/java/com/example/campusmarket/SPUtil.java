package com.example.campusmarket;

import android.content.Context;
import android.content.SharedPreferences;

/** SharedPreferences 封装：记住我 + 登录态持久化 + 设置项。 */
public class SPUtil {
    private static final String SP_NAME = "sp_market";

    // ---- 记住我（实验五六原有） ----
    public static void save(Context context, String account, String password) {
        SharedPreferences sp = context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE);
        sp.edit()
                .putString("account", account)
                .putString("password", password)
                .putBoolean("remember", true)
                .commit();
    }

    public static String getAccount(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getString("account", "");
    }

    public static String getPassword(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getString("password", "");
    }

    public static boolean isRemembered(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getBoolean("remember", false);
    }

    /** 清除记住的账号密码（退出登录时调用） */
    public static void clear(Context context) {
        context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).edit()
                .remove("account").remove("password").remove("remember")
                .remove("logged_in").remove("nickname").apply();
    }

    // ---- 登录态（期末新增，满足"会话持久化"加分项） ----
    public static void saveLogin(Context context, String account, String nickname) {
        context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).edit()
                .putBoolean("logged_in", true)
                .putString("login_account", account)
                .putString("nickname", nickname)
                .apply();
    }

    public static boolean isLoggedIn(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getBoolean("logged_in", false);
    }

    public static String getLoginAccount(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getString("login_account", "");
    }

    public static String getNickname(Context context) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getString("nickname", "");
    }

    // ---- 设置项 ----
    public static void putBoolean(Context context, String key, boolean value) {
        context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply();
    }

    public static boolean getBoolean(Context context, String key, boolean def) {
        return context.getSharedPreferences(SP_NAME, Context.MODE_PRIVATE).getBoolean(key, def);
    }
}
