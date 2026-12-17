package com.example.campusmarket;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** 简单密码哈希工具：MD5。教学项目使用，生产中应改用 BCrypt + 盐。 */
public class MD5Util {
    public static String md5(String input) {
        if (input == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] bytes = digest.digest(input.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) sb.append('0');
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            return input;
        }
    }
}
