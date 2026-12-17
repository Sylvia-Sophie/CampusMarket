# 校园集市 CampusMarket

移动应用开发技术课程设计作品 —— 面向校园的二手闲置交易应用（期末选题 6：校园集市 / 综合商城）。

## 一、开发环境

| 项目 | 版本 / 配置 |
|---|---|
| 操作系统 | Windows 11 |
| JDK | 17（Gradle Daemon 使用 JDK 17） |
| Gradle | 9.5.0（wrapper 自带） |
| Android Gradle Plugin | 9.3.0 |
| compileSdk / targetSdk | 37 |
| minSdk | 26（Android 8.0） |
| 编程语言 | Java 11 |
| 第三方依赖 | androidx.appcompat / activity / recyclerview / constraintlayout / material（均来自官方库，无网络图片库） |
| 测试设备 | Android 模拟器（API 35，1080×2400） |

## 二、编译与运行步骤

1. **准备环境**：安装 Android Studio（Ladybug 及以上）与 JDK 17，用 Android SDK Manager 安装 **API 37** 平台。
2. **导入工程**：Android Studio → `File → Open`，选择本工程根目录（含 `settings.gradle` 的那一层）。
3. **配置 SDK 路径**：确认 `local.properties` 中 `sdk.dir` 指向你的 Android SDK 目录（不同机器需自行修改）。
4. **联网依赖**：首次构建需联网下载 Gradle 与依赖；若使用命令行，请确保 Gradle 能访问 Maven 仓库。
5. **命令行编译**（可选）：
   ```bash
   ./gradlew assembleDebug
   # 产物：app/build/outputs/apk/debug/app-debug.apk
   ```
   > 注意：本工程在 `gradle.properties` 中开启了 Gradle 配置缓存，命令行构建若出现
   > “BUILD SUCCESSFUL 但未生成 APK”的情况，请改用
   > `./gradlew assembleDebug --no-configuration-cache --rerun-tasks`。
   > Android Studio 图形界面直接点 Run 不受影响。
6. **运行**：连接真机或启动模拟器，点击 Run 安装到 `com.example.campusmarket`。
7. **演示账号**：首次运行会自动写入初始数据，可直接用下列账号登录（密码均为 `123456`）：
   - `zhangsan`（张三）——持有 3 件在售商品
   - `lisi`（李四）——持有 2 件商品（含 1 件已下架）

## 三、开发者

| 姓名 | 学号 | 院校 |
|---|---|---|
| 张舒淇 | 202434076012 | 河南财经政法大学 |

软件版本：CampusMarket 1.0　　版权所有 © 2026 张舒淇

## 四、模块说明

### 4.1 页面清单（共 12 个 Activity）

| 页面 | 类名 | 职责 |
|---|---|---|
| 欢迎界面 | `WelcomeActivity` | 启动入口，展示 Logo 后跳转登录/主页 |
| 登录 | `LoginActivity` | 账号+MD5 密码校验、记住我、登录态持久化 |
| 注册 | `RegisterActivity` | 账号查重、MD5 落库 |
| 主界面 | `MainActivity` | 商品列表（仅他人商品）、搜索、统计、底部导航 |
| 我的 | `MineActivity` | 我的发布管理（增/改/查/删）、订单与购物车入口、头像上传 |
| 发布/编辑 | `PublishActivity` | 新增商品 / 编辑商品（同一页双模式）、图片压缩保存 |
| 商品详情 | `DetailActivity` | 详情展示、联系卖家拨号、加购、编辑、下架/上架 |
| 购物车 | `CartActivity` | 数量增减、删除、合计、去结算 |
| 结算 | `CheckoutActivity` | 通讯录选收货人、提交订单、订单快照 |
| 订单列表 | `OrderListActivity` | 历史订单与快照明细、状态实时刷新 |
| 设置 | `SettingsActivity` | 订单通知开关持久化、版权说明、退出登录 |
| 网上商城 | `NewsActivity` | HTTP GET 请求 JSON 接口并解析展示，支持同步到本地集市 |

### 4.2 数据层（5 张表）

| 表名 | 关键字段 | 说明 |
|---|---|---|
| `users` | account(UNIQUE), password_hash, nickname, phone, avatar_path | 账号体系 |
| `products` | name, price, category, condition, desc, cover_path, seller_id↔, status, created_at | 商品 |
| `cart` | user_id↔, product_id↔, quantity, UNIQUE(user_id,product_id) | 购物车 |
| `orders` | order_no, user_id↔, receiver, phone, total_amount, status, created_at | 订单主表 |
| `order_items` | order_id↔, product_id↔, product_name(快照), price_snapshot, quantity | 订单明细快照 |

数据库版本 3：`v1→v2` 重建为多表结构，`v2→v3` 用 `ALTER TABLE` 增量新增 `avatar_path` 字段（**不丢已有数据**）。

### 4.3 各章节知识点落点

| 章节 | 落点 |
|---|---|
| 第1章 Android 基础 | 工程结构、AndroidManifest 配置、Logcat 排查（Log.d/Log.e） |
| 第2章 界面布局 | LinearLayout / FrameLayout / RelativeLayout / ScrollView 多层嵌套骨架 |
| 第3章 界面控件 | ListView、RecyclerView、Spinner、RadioGroup、SwitchCompat、**AlertDialog 删除确认** |
| 第4章 Activity 与 Intent | 12 页面跳转、显式 Intent 传参、**ActivityResultLauncher 结果回传**（编辑商品）、隐式 Intent（拨号/选联系人/选图） |
| 第5章 数据存储与 IO | SQLiteOpenHelper 封装 CRUD、SharedPreferences 登录态与通知开关、File 存封面图与头像 |
| 第6章 内容提供者 | 自定义 `MarketProvider` 统一 5 表 URI 路由 + `notifyChange` 自动刷新；系统通讯录 `ACTION_PICK` |
| 第7章 广播机制 | 有序广播（ReceiverOne/Two/Three 优先级演示）、无序自定义广播、开机广播 BootReceiver |
| 第8章 服务 | `OrderService`（Started Service）后台延时更新订单状态并推送通知 |
| 第9章 网络编程 | `HttpUtils` 使用 HttpURLConnection + org.json 拉取 JSON；`ImageLoader.loadNetwork` 下载并缓存网络图片 |

### 4.4 其他自研工具类

| 类名 | 作用 |
|---|---|
| `Dao` | 数据访问统一封装（用户、购物车、订单、头像、脏数据清理） |
| `ImageLoader` | 本地图片采样压缩加载 + 网络图片下载与内存缓存 + 分类占位图 |
| `MD5Util` | 密码 MD5 加密 |
| `SPUtil` | SharedPreferences 读写封装 |
| `DeveloperInfo` | 开发者姓名/学号/院校常量（版权说明引用） |
| `MarketContract` | URI 与 Action 常量集中管理 |

## 五、核心功能闭环

- **查看**：首页列表展示数据库真实数据（仅他人商品），自己的商品在“我的”页
- **新增**：发布页填写名称/价格/分类/成色/描述/图片，带非法输入校验
- **修改**：详情页“编辑商品”→ 复用发布页预填原数据 → update 落库 → **结果回传后详情页自动刷新**
- **删除**：删除前弹 AlertDialog 确认，经有序广播三级接收者后真正删库，列表与统计同步
- **查询**：关键词搜索（Provider 拼 LIKE）、状态筛选（他人下架）、分类筛选

## 六、权限说明

| 权限 | 用途 |
|---|---|
| `INTERNET` / `ACCESS_NETWORK_STATE` | 网上商城页的网络请求 |
| `READ_CONTACTS` | 结算/发布页从系统通讯录选择联系人 |
| `POST_NOTIFICATIONS` | Service 更新订单状态时推送通知 |
| `RECEIVE_BOOT_COMPLETED` | 开机广播演示 |

## 七、注意事项

1. 首次启动会自动创建数据库并写入演示数据（5 件商品、2 个账号）。
2. 「网上商城」页需要联网；网络不可用时会提示“网络不可用，请检查网络后点击右上角刷新重试”，不影响其他功能。
3. 「我的订单」中的订单由“购物车 → 去结算 → 提交订单”产生；提交后 `OrderService` 会在 3 秒后自动把状态更新为“已发货”并通知。
4. 自己发布的商品不能加入购物车，也不能给自己下单（详情页会拦截，购物车与结算页也会二次过滤）。
5. 头像在「我的」页点击圆形头像即可从相册选择，图片压缩后存于应用私有目录 `files/avatars/`。
