package com.example.campusmarket;

public class Goods {
    private String name;    // 商品名
    private String status;  // 状态（在售/已下架）
    private String price;   // 价格
    private int iconRes;    // 图片资源（这次我们随便找个颜色或者图标代替）

    public Goods(String name, String status, String price, int iconRes) {
        this.name = name;
        this.status = status;
        this.price = price;
        this.iconRes = iconRes;
    }

    public String getName() { return name; }
    public String getStatus() { return status; }
    public String getPrice() { return price; }
    public int getIconRes() { return iconRes; }
}