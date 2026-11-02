# Translation inventory notes (local, ignored)
- apktool-base/: decoded base.apk resources (apktool -s --no-assets)
- strings.xml: 2377 CJK entries; 740 layouts hard-code CJK text
- crawl/home.*: first uiautomator+screenshot sample (Samsung SM-S931B, guest)
Findings (home): classic Views (TextView id/tab_title, id/text, search id/title); templates seen: "N人想要";
 server chips/categories (关注/推荐/新发/省钱神券/手机数码...); search hint is server-driven;
 baked-in image text exists (省钱神券 banner, 严选, 包邮 badges) -> cannot translate by text hook (limitation / image replacement).
 content-desc strings are composite ("电动车,搜索,点击跳转到搜索激活页").
## 同城 tab (screenshot-only; uiautomator blocked by PermissionActivity overlay, location prompt never reaches system dialog)
Visible: 二手车 租房 二手房 租赁 摩托车 | tabs 推荐 家具 严选车 租好物 找好房 代步 萌宠 家电 免... | 海淀区/朝阳区/大兴区 (location chips, server)
 | 包邮 几乎全新 描述不符包邮退 卖家信用极好/优秀 N人想要 | overlay 位置信息权限使用说明 + long LBS explainer (PermissionActivity, Java)
## Login screen (from My tab as guest, FishUserLoginActivity, Java EditText/Button): see crawl/my-tab.xml
## search-active (Flutter, FishFlutterBoostActivity)
Flutter semantics labels contain U+200B between every char (e.g. 猜​你​可​能​在​找) -> strip ZWSP before matching if matching semantics text; Paragraph text likely has none (verify).
UI: 返回 开启AI智搜 拍照搜索 搜索 猜你可能在找 ; server-driven: hot keywords, category headers (游戏道具 动漫周边 手机配件), product names.
## Login: guest taps on 我的/消息 -> FishUserLoginActivity (Java). 更多 sheet: 帮助 找回会员名 解绑账号 取消.
## search-results (Java SearchResultActivity, TextViews)
Templates/compounds: "N人想要", "7小时前发布|0.1万公里以内", "2人小刀价657人想要", "包邮48小时发货", "未登录，点击登录" (login bar), "460元"(price desc), tabs 全部/AI智搜/个人闲置/行情/回收/用户, sort 综合/价格/降价/新发/区域/筛选, chips 鱼小铺/验货宝/品牌/成色. Province names (安徽/广东) = data.
## search-filter (Flutter transparent activity): 重置 查看全部 快捷筛选 个人闲置 双11 闲鱼集市 包邮 转卖 区域 全新 超赞鱼小铺 鱼小铺 验货宝; 发布时间 1天内/3天内/7天内/14天内; 信用筛选 信用极好/信用优秀; category-specific filter titles (电池规格 电池类型 续航里程 已用年限 服务权益 里程 成色 品牌 价格 其他 3C认证) = server-driven
## detail (Flutter FishFlutterBoostActivity): 返回 搜索栏 分享 更多 用户区域关注 留言按钮 收藏 我想要按钮; templates "2小时前来过", "现价460 , ¥ 460 包邮 196人想要 1623浏览", "13人想要", "广告", "分期免息", "卖家信用极好"; 买前了解退货规则，保障你的交易权益; attribute names (品牌 成色 已用年限 续航里程 里程) and values server-driven; 消费提醒 block server text.
## Crawl status (guest)
Captured: home, 同城 (screenshot only), login + 更多 sheet, search-active, search-results, search-filter, detail, detail-scroll.
Login-gated (not reachable): 我的, 消息, 卖闲置/publish, home category entries, 更多 on results, 签到.
NOT captured: results tabs 行情/回收/用户/AI智搜 (blind taps hit search-active instead), detail 更多/分享, 扫一扫, any logged-in screens.
Incident: a stray tap on 拍照搜索 granted CAMERA (one-time); revoked via pm revoke. Location never granted.
