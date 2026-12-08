package com.eama.english.engine

import com.eama.english.model.Pos
import com.eama.english.model.Word

private const val G = "general"

private fun n(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.NOUN, zh, cefr, (tags.toList() + G).toSet())

private fun v(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.VERB, zh, cefr, (tags.toList() + G).toSet())

private fun adj(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.ADJ, zh, cefr, (tags.toList() + G).toSet())

private fun adv(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.ADV, zh, cefr, (tags.toList() + G).toSet())

private fun t(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.TIME, zh, cefr, (tags.toList() + G).toSet())

private fun pl(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.PLACE, zh, cefr, (tags.toList() + G).toSet())

private fun per(en: String, zh: String, cefr: Int = 2, vararg tags: String) =
    Word(en, Pos.PERSON, zh, cefr, (tags.toList() + G).toSet())

/**
 * 内置词库。生成引擎从这里按「词性 + 难度上限 + 话题标签」抽取槽位候选，
 * 因此词条必须带 [Word.tags]，标签与场景 [com.eama.english.model.Scene.tags] 重合时优先选用。
 */
object Lexicon {

    // ---------------------------------------------------------------- 常用动词
    private val verbs = listOf(
        v("have", "有", 1), v("need", "需要", 1), v("want", "想要", 1),
        // likeverb 标签用于 {LIKE} 封闭槽位：既锁住词义，又跟主语保持一致
        v("like", "喜欢", 1, "likeverb"),
        v("love", "喜爱", 1), v("help", "帮助", 1), v("use", "使用", 1), v("find", "找到", 2),
        v("get", "得到", 1), v("take", "拿", 1), v("give", "给", 1), v("buy", "买", 1),
        v("sell", "卖", 1), v("pay", "付款", 1), v("ask", "询问", 1), v("answer", "回答", 1),
        v("call", "打电话", 1), v("meet", "见面", 1), v("see", "看见", 1), v("look", "看", 1),
        v("watch", "观看", 1), v("listen", "听", 1), v("hear", "听见", 2), v("speak", "说", 1),
        v("talk", "交谈", 1), v("say", "说", 1), v("tell", "告诉", 1), v("work", "工作", 1),
        v("study", "学习", 1), v("read", "阅读", 1), v("write", "写", 1), v("learn", "学会", 1),
        v("remember", "记得", 2), v("forget", "忘记", 1), v("understand", "理解", 2),
        v("think", "认为", 1), v("know", "知道", 1), v("believe", "相信", 2), v("hope", "希望", 2),
        v("try", "尝试", 1), v("plan", "计划", 1), v("decide", "决定", 2), v("finish", "完成", 1),
        v("start", "开始", 1), v("open", "打开", 1), v("close", "关闭", 1), v("wait", "等待", 1),
        v("arrive", "到达", 1), v("leave", "离开", 1), v("come", "来", 1), v("go", "去", 1),
        v("travel", "旅行", 2, "travel"), v("book", "预订", 2, "hotel", "travel", "service"),
        v("order", "点单", 1, "restaurant", "cafe", "food"), v("send", "发送", 1, "tech", "phone"),
        v("receive", "收到", 2, "tech", "phone"), v("bring", "带来", 1), v("show", "展示", 1),
        v("explain", "解释", 2), v("check", "检查", 2, "airport", "hotel", "bank", "health"),
        v("choose", "选择", 2, "shopping", "food"), v("prefer", "更喜欢", 3),
        v("offer", "提供", 2, "service", "shopping"), v("recommend", "推荐", 2, "restaurant", "cafe", "shopping"),
        v("complain", "抱怨", 3, "service", "shopping"), v("apologize", "道歉", 3, "service"),
        v("invite", "邀请", 2, "social", "party"), v("visit", "拜访", 2, "social", "health"),
        v("drive", "驾驶", 2, "transport", "city"), v("park", "停车", 2, "transport", "city"),
        v("fix", "修理", 2), v("clean", "打扫", 1, "home"), v("cook", "做饭", 1, "food", "home"),
        v("wear", "穿着", 1, "shopping"), v("sit", "坐", 1), v("sleep", "睡觉", 1, "home", "health"),
        v("play", "玩", 1, "sport", "social"), v("exercise", "锻炼", 2, "sport", "health"),
        v("relax", "放松", 2, "sport", "social"), v("hurry", "匆忙", 2),
        v("miss", "想念", 2, "social"), v("agree", "同意", 2), v("refuse", "拒绝", 3, "service"),
        v("prepare", "准备", 2, "work", "study", "exam"), v("improve", "改进", 3, "work", "study"),
        v("practice", "练习", 2, "study", "sport"), v("share", "分享", 2, "social", "tech"),
        v("download", "下载", 2, "tech"), v("upload", "上传", 2, "tech"), v("search", "搜索", 2, "tech"),
        v("print", "打印", 2, "work", "tech"), v("sign", "签署", 3, "bank", "work"),
        v("follow", "跟随", 2), v("spend", "花费", 2, "money", "shopping"),
        v("save", "节省；保存", 2, "money", "tech"), v("earn", "赚取", 2, "work", "money"),
        v("feel", "感觉", 1, "emotion", "health"), v("change", "改变", 2, "money", "tech"),
        v("happen", "发生", 3), v("fit", "合适", 3, "shopping", "sport"), v("mind", "介意", 3),
    )

    // ---------------------------------------------------------------- 通用名词
    private val nouns = listOf(
        n("time", "时间", 1), n("day", "天", 1), n("week", "周", 1), n("month", "月份", 1),
        n("year", "年", 1), n("name", "名字", 1), n("number", "号码", 1), n("problem", "问题", 1),
        n("question", "问题", 1), n("idea", "主意", 2), n("reason", "原因", 2), n("chance", "机会", 2),
        n("price", "价格", 1, "shopping", "money"), n("plan", "计划", 1), n("project", "项目", 2, "work"),
        n("news", "消息", 2), n("information", "信息", 2), n("advice", "建议", 2),
        n("answer", "答案", 1), n("way", "方式；路", 1), n("home", "家", 1, "home"),
        n("house", "房子", 1, "home"), n("room", "房间", 1, "home", "hotel"),
        n("office", "办公室", 1, "work"), n("school", "学校", 1, "study"),
        n("university", "大学", 1, "study"), n("class", "课；班级", 1, "study"),
        n("student", "学生", 1, "study"), n("teacher", "老师", 1, "study"),
        n("friend", "朋友", 1, "social"), n("family", "家人", 1, "social"),
        n("child", "孩子", 1, "social", "home"), n("man", "男人", 1), n("woman", "女人", 1),
        n("people", "人们", 1), n("person", "人", 1), n("team", "团队", 2, "work"),
        n("company", "公司", 2, "work"), n("job", "工作", 1, "work"),
        n("money", "钱", 1, "money", "bank"), n("ticket", "票", 1, "travel", "airport", "service"),
        n("card", "卡", 1, "bank", "money", "tech"), n("phone", "手机", 1, "tech", "phone"),
        n("computer", "电脑", 1, "tech", "work"), n("email", "邮件", 1, "tech", "work"),
        n("message", "消息", 1, "tech", "phone"), n("photo", "照片", 1, "tech", "social"),
        n("music", "音乐", 1, "social"), n("film", "电影", 1, "social"),
        n("book", "书", 1, "study"), n("story", "故事", 1, "social"),
        n("game", "游戏", 1, "sport", "tech"), n("sport", "运动", 1, "sport"),
        n("food", "食物", 1, "food"), n("water", "水", 1, "food"),
        n("city", "城市", 1, "city"), n("street", "街道", 1, "city"),
        n("road", "道路", 1, "city", "transport"), n("map", "地图", 2, "city", "travel"),
        n("car", "汽车", 1, "transport"), n("bus", "公交车", 1, "transport", "city"),
        n("train", "火车", 1, "transport"), n("plane", "飞机", 1, "transport", "airport"),
        n("hotel", "酒店", 1, "hotel", "travel"), n("restaurant", "餐厅", 1, "restaurant", "food"),
        n("shop", "商店", 1, "shopping"), n("market", "市场", 1, "shopping", "food"),
        n("hospital", "医院", 1, "health"), n("bank", "银行", 1, "bank", "money"),
        n("museum", "博物馆", 1, "city", "social"), n("park", "公园", 1, "city", "sport"),
        n("beach", "海滩", 1, "travel", "city"), n("library", "图书馆", 1, "study"),
        n("meeting", "会议", 2, "work"), n("report", "报告", 2, "work", "study"),
        n("exam", "考试", 1, "study"), n("homework", "作业", 1, "study"),
        n("lesson", "课程", 2, "study"), n("course", "课程", 2, "study"),
        n("holiday", "假期", 2, "travel", "social"), n("party", "聚会", 1, "party", "social"),
        n("gift", "礼物", 1, "party", "shopping"), n("invitation", "邀请", 3, "party", "social"),
        n("weather", "天气", 1, "weather"), n("fever", "发烧", 2, "health"),
        n("pain", "疼痛", 2, "health"), n("appointment", "预约", 2, "health", "service"),
        n("flight", "航班", 2, "airport", "travel"), n("passport", "护照", 2, "airport"),
        n("luggage", "行李", 2, "airport", "hotel"), n("seat", "座位", 1, "airport", "travel", "restaurant"),
        n("delay", "延误", 3, "airport", "transport"), n("gate", "登机口", 2, "airport"),
        n("platform", "站台", 2, "transport"), n("trip", "旅行", 1, "travel"),
        n("size", "尺码", 1, "shopping"), n("color", "颜色", 1, "shopping"),
        n("quality", "质量", 2, "shopping"), n("receipt", "收据", 2, "shopping", "restaurant"),
        n("cash", "现金", 1, "money", "bank", "shopping"), n("bag", "袋子", 1, "shopping"),
        n("discount", "折扣", 2, "shopping", "money"), n("account", "账户", 2, "bank", "tech"),
        n("password", "密码", 2, "tech"), n("screen", "屏幕", 1, "tech"),
        n("battery", "电池", 2, "tech"), n("file", "文件", 2, "tech", "work"),
        n("app", "应用", 2, "tech"), n("coach", "教练", 2, "sport", "gym"),
        n("training", "训练", 2, "sport", "gym", "work"), n("skill", "技能", 2, "work"),
        n("experience", "经验", 2, "work"), n("salary", "薪水", 3, "work", "money"),
        n("deadline", "截止日期", 3, "work", "study"), n("interview", "面试", 2, "work"),
        n("medicine", "药", 2, "health"), n("temperature", "体温；温度", 2, "health", "weather"),
        n("headache", "头痛", 2, "health"), n("insurance", "保险", 3, "bank", "health"),
        // 衣物：wear / wash 的宾语。原先词库完全没有这一类，
        // 导致搭配表里 wear -> cloth 永远匹配不到任何词。
        n("clothes", "衣服", 1, "cloth", "shopping"),
        n("shirt", "衬衫", 1, "cloth", "shopping"),
        n("jacket", "夹克", 2, "cloth", "shopping"),
        n("dress", "连衣裙", 2, "cloth", "shopping"),
        n("hat", "帽子", 1, "cloth", "shopping"),
        n("shoes", "鞋", 1, "cloth", "shopping"),
        n("scarf", "围巾", 2, "cloth", "shopping"),
        // 下面这些是为了让「动宾逐项搭配表」有词可用而补的：
        // 有了 bike/taxi 才能区分 "drive a bike" 与 "drive a plane"；
        // 有了 bill/fee 才能表达 "pay the bill"、"ask about the fee"。
        n("bike", "自行车", 1, "transport", "sport"),
        n("taxi", "出租车", 1, "transport", "city"),
        n("window", "窗户", 1, "home", "hotel"),
        n("door", "门", 1, "home", "hotel"),
        n("table", "桌子", 1, "home", "restaurant"),
        n("letter", "信", 1, "study", "service"),
        n("note", "便条", 2, "study", "work"),
        n("bill", "账单", 2, "money", "restaurant", "service"),
        n("fee", "费用", 2, "money", "service"),
        n("meal", "一餐", 2, "food", "restaurant"),
        n("apple", "苹果", 1, "food"),
        n("cake", "蛋糕", 1, "food", "cafe"),
        n("cheese", "奶酪", 2, "food"),
        n("fish", "鱼", 1, "food"),
        n("egg", "鸡蛋", 1, "food"),
        n("milk", "牛奶", 1, "food", "drink"),
        n("wine", "葡萄酒", 2, "drink"),
        // lemonade / smoothie 是可数的饮料杯，"drink the lemonade" 这才成立，
        // 否则 drink 的逐项搭配表里全是不可数名词，约束会静默失效
        n("lemonade", "柠檬水", 2, "drink", "food"),
        n("smoothie", "冰沙", 2, "drink", "cafe"),
        n("guest", "客人", 2, "social", "hotel"),
        n("manager", "经理", 2, "work", "role"),
    )

    // ---------------------------------------------------------------- 形容词
    private val adjectives = listOf(
        adj("good", "好的", 1), adj("bad", "糟糕的", 1), adj("big", "大的", 1),
        adj("small", "小的", 1), adj("large", "巨大的", 2), adj("little", "小的", 1),
        adj("long", "长的", 1), adj("short", "短的", 1), adj("tall", "高的", 1),
        adj("old", "年老的；旧的", 1), adj("young", "年轻的", 1), adj("new", "新的", 1),
        adj("fast", "快的", 1), adj("slow", "慢的", 1), adj("easy", "容易的", 1),
        adj("difficult", "困难的", 2), adj("hard", "辛苦的；难的", 1), adj("busy", "忙碌的", 1),
        adj("free", "空闲的；免费的", 1), adj("happy", "开心的", 1), adj("sad", "难过的", 1),
        adj("tired", "累的", 1), adj("hungry", "饿的", 1), adj("hot", "热的", 1),
        adj("cold", "冷的", 1), adj("warm", "温暖的", 1), adj("nice", "好的", 1),
        adj("great", "很棒的", 1), adj("important", "重要的", 2),
        adj("expensive", "昂贵的", 1, "shopping", "money"), adj("cheap", "便宜的", 1, "shopping", "money"),
        adj("clean", "干净的", 1, "home", "hotel", "health"), adj("dirty", "脏的", 1),
        adj("quiet", "安静的", 1), adj("noisy", "吵闹的", 1), adj("safe", "安全的", 2),
        adj("delicious", "美味的", 2, "restaurant", "food", "cafe"),
        adj("ready", "准备好的", 1), adj("available", "可用的", 3, "hotel", "work"),
        adj("possible", "可能的", 2), adj("necessary", "必要的", 3),
        adj("popular", "受欢迎的", 3, "restaurant", "cafe", "shopping"),
        adj("different", "不同的", 2), adj("correct", "正确的", 2, "study"),
        adj("comfortable", "舒适的", 2, "hotel", "home", "sport"),
        adj("convenient", "方便的", 3, "city", "transport"), adj("crowded", "拥挤的", 2, "city", "airport"),
        adj("interesting", "有趣的", 2, "social", "study"), adj("boring", "无聊的", 2, "social"),
        adj("friendly", "友好的", 2, "social", "service"), adj("polite", "礼貌的", 3, "service"),
        adj("strong", "强壮的", 2, "sport", "health"), adj("healthy", "健康的", 2, "health", "sport"),
    )

    // ---------------------------------------------------------------- 副词与频率
    // degree=程度 / freq=频率 / manner=方式状语。槽位按小类取词，
    // 从根上避免生成「I very like it.」这类搭配错误的句子。
    private val adverbs = listOf(
        adv("very", "非常", 1, "degree"), adv("quite", "相当", 2, "degree"),
        adv("really", "确实", 1, "degree"), adv("too", "太", 1, "degree"),
        adv("always", "总是", 1, "freq"), adv("usually", "通常", 1, "freq"),
        adv("often", "经常", 1, "freq"), adv("sometimes", "有时", 1, "freq"),
        adv("never", "从不", 1, "freq"),
        adv("quickly", "很快地", 2, "manner"), adv("slowly", "慢慢地", 2, "manner"),
        adv("carefully", "仔细地", 2, "manner"), adv("early", "早地", 1, "manner"),
        adv("late", "晚地", 1, "manner"), adv("already", "已经", 2, "manner"),
        adv("maybe", "也许", 2, "manner"), adv("probably", "大概", 2, "manner"),
        adv("finally", "最后", 2, "manner"), adv("recently", "最近", 3, "manner"),
    )

    // ---------------------------------------------------------------- 时间状语
    // 时间按「可直接跟在动词后 / 只用于过去 / 必须带介词」三类拆开，
    // 模板据此选择槽位，从根上避免 “should book two days ago” 这类搭配错误。
    private val times = listOf(
        t("this morning", "今天早上", 1, "time-now"), t("this afternoon", "今天下午", 1, "time-now"),
        t("this evening", "今天晚上", 2, "time-now"), t("tonight", "今晚", 1, "time-now"),
        t("tomorrow", "明天", 1, "time-now"), t("tomorrow morning", "明天早上", 1, "time-now"),
        t("tomorrow evening", "明天晚上", 2, "time-now"), t("next week", "下周", 1, "time-now"),
        t("next month", "下个月", 1, "time-now"), t("next year", "明年", 2, "time-now"),
        t("this weekend", "这个周末", 1, "time-now"), t("right now", "现在", 1, "time-now"),
        t("every morning", "每天早上", 2, "time-now"), t("every day", "每天", 1, "time-now"),
        t("every week", "每周", 1, "time-now"),
        t("yesterday", "昨天", 1, "time-past"), t("last night", "昨晚", 1, "time-past"),
        t("last week", "上周", 1, "time-past"), t("last month", "上个月", 2, "time-past"),
        t("last year", "去年", 1, "time-past"), t("two days ago", "两天前", 2, "time-past"),
        t("an hour ago", "一小时前", 2, "time-past"),
        t("two hours", "两个小时", 1, "time-dur"), t("ten minutes", "十分钟", 2, "time-dur"),
        t("three days", "三天", 1, "time-dur"), t("half an hour", "半小时", 2, "time-dur"),
        t("a week", "一周", 1, "time-dur"), t("two years", "两年", 2, "time-dur"),
        t("at eight o'clock", "在八点", 1, "time-at"), t("at noon", "在中午", 1, "time-at"),
        t("at midnight", "在午夜", 2, "time-at"), t("at nine o'clock", "在九点", 1, "time-at"),
        t("on Monday", "在周一", 1, "time-at"), t("on Friday", "在周五", 1, "time-at"),
        t("on Sunday", "在周日", 1, "time-at"), t("on Wednesday", "在周三", 2, "time-at"),
        t("before ten o'clock", "在十点前", 2, "time-at"), t("by tomorrow", "最迟明天", 2, "time-at"),
    )

    // ---------------------------------------------------------------- 地点状语
    private val places = listOf(
        pl("at the airport", "在机场", 1, "airport"), pl("at the gate", "在登机口", 2, "airport"),
        pl("at the counter", "在柜台", 2, "airport", "hotel", "bank", "restaurant"),
        pl("at the hotel", "在酒店", 1, "hotel"), pl("at the front desk", "在前台", 2, "hotel"),
        pl("at the restaurant", "在餐厅", 1, "restaurant"), pl("at the table", "在餐桌旁", 2, "restaurant"),
        pl("at the shop", "在商店", 1, "shopping"), pl("at the market", "在市场", 1, "shopping", "food"),
        pl("at the hospital", "在医院", 1, "health"), pl("at the pharmacy", "在药店", 2, "health"),
        pl("at the bank", "在银行", 1, "bank"), pl("at the office", "在办公室", 1, "work"),
        pl("at school", "在学校", 1, "study"), pl("at the library", "在图书馆", 2, "study"),
        pl("at home", "在家", 1, "home"), pl("at the bus stop", "在公交站", 1, "city", "transport"),
        pl("at the station", "在车站", 1, "transport", "city"), pl("in the city", "在城里", 1, "city"),
        pl("on the street", "在街上", 2, "city"), pl("at the gym", "在健身房", 1, "gym", "sport"),
        pl("at the café", "在咖啡馆", 1, "cafe", "food"), pl("at the party", "在聚会上", 1, "party", "social"),
    )

    // ---------------------------------------------------------------- 人物
    private val people = listOf(
        per("my friend", "我的朋友", 1, "social"), per("my manager", "我的经理", 2, "work"),
        per("the doctor", "医生", 1, "health"), per("the waiter", "服务员", 1, "restaurant", "cafe"),
        per("my teacher", "我的老师", 1, "study"), per("my roommate", "我的室友", 1, "home", "study"),
        per("the driver", "司机", 1, "transport", "airport"), per("the customer", "顾客", 2, "service", "shopping"),
        per("the nurse", "护士", 2, "health"), per("my neighbour", "我的邻居", 2, "home", "city"),
        per("the receptionist", "前台接待", 2, "hotel", "service"),
        per("my colleague", "我的同事", 2, "work"), per("the officer", "工作人员", 2, "airport", "bank"),
        per("a stranger", "一位陌生人", 2, "city", "social"), per("the coach", "教练", 2, "gym", "sport"),
        per("the customer service agent", "客服专员", 3, "service", "phone"),
        per("the landlord", "房东", 3, "home", "city"), per("the interviewer", "面试官", 2, "work"),
    )

    // ---------------------------------------------------------------- 场景专用名词
    // 这些词只在特定场景里说得通，闭集槽位（FOOD / MEDICINE / SERVICE…）从这里取词，
    // 从根上避免生成「Please take two seats to London」这种搭配错误。
    private val scoped = listOf(
        // 食物饮品
        n("pizza", "披萨", 1, "food", "restaurant"), n("salad", "沙拉", 1, "food", "restaurant", "gym"),
        n("sandwich", "三明治", 1, "food", "restaurant"), n("soup", "汤", 1, "food", "restaurant"),
        n("steak", "牛排", 2, "food", "restaurant"), n("rice", "米饭", 1, "food", "restaurant"),
        n("noodles", "面条", 1, "food", "restaurant"), n("bread", "面包", 1, "food", "restaurant"),
        n("fruit", "水果", 1, "food"), n("dessert", "甜点", 1, "food", "restaurant"),
        n("coffee", "咖啡", 1, "food", "cafe", "work"), n("tea", "茶", 1, "food", "cafe", "health"),
        n("juice", "果汁", 1, "food"), n("beer", "啤酒", 1, "food", "restaurant", "party"),
        n("breakfast", "早餐", 1, "food", "hotel", "restaurant"), n("lunch", "午餐", 1, "food", "restaurant"),
        n("dinner", "晚餐", 1, "food", "restaurant"),

        // 医疗
        n("headache", "头痛", 2, "health"), n("cold", "感冒", 1, "health"),
        n("cough", "咳嗽", 2, "health"), n("stomach ache", "胃痛", 2, "health"),
        n("back pain", "背痛", 2, "health"), n("allergy", "过敏", 3, "health"),
        n("infection", "感染", 3, "health"), n("insurance card", "医保卡", 2, "health", "bank"),
        n("medicine", "药", 2, "health"), n("prescription", "处方", 3, "health"),
        n("thermometer", "体温计", 2, "health"),

        // 酒店服务
        n("towel", "毛巾", 2, "hotel"), n("blanket", "毯子", 2, "hotel"),
        n("extra pillow", "额外的枕头", 2, "hotel"), n("wifi", "无线网", 1, "hotel", "cafe", "tech"),
        n("key card", "房卡", 2, "hotel"), n("luggage storage", "行李寄存", 3, "hotel", "airport"),
        n("room service", "客房服务", 3, "hotel"), n("laundry", "洗衣服务", 3, "hotel"),

        // 机场出行
        n("boarding pass", "登机牌", 2, "airport"), n("passport", "护照", 2, "airport"),
        n("suitcase", "行李箱", 1, "airport", "hotel"), n("hand luggage", "手提行李", 3, "airport"),
        n("business class", "商务舱", 2, "airport"), n("economy class", "经济舱", 2, "airport"),
        n("connecting flight", "转机航班", 3, "airport"), n("shuttle bus", "接驳车", 3, "airport", "hotel"),

        // 职场
        n("meeting", "会议", 2, "work"), n("report", "报告", 2, "work"),
        n("project", "项目", 2, "work"), n("salary", "薪水", 3, "work"),
        n("deadline", "截止日期", 3, "work"), n("schedule", "日程", 2, "work"),
        n("teamwork", "团队合作", 3, "work"), n("experience", "经验", 2, "work"),
        n("skill", "技能", 2, "work", "study"), n("interview", "面试", 2, "work"),
        n("training", "培训", 2, "work"), n("colleague", "同事", 2, "work"),

        // 城市生活
        n("bus stop", "公交站", 1, "city", "transport"), n("subway station", "地铁站", 1, "city", "transport"),
        n("supermarket", "超市", 1, "city", "shopping", "food"), n("bakery", "面包店", 2, "city", "food"),
        n("post office", "邮局", 1, "city"), n("library", "图书馆", 1, "city", "study"),
        n("museum", "博物馆", 1, "city", "social"), n("cinema", "电影院", 1, "city", "social"),

        // 运动健身
        n("gym", "健身房", 1, "sport"), n("yoga class", "瑜伽课", 2, "sport"),
        n("running shoes", "跑鞋", 2, "sport", "shopping"), n("treadmill", "跑步机", 2, "sport"),
        n("membership", "会员卡", 2, "sport", "gym"), n("workout", "锻炼", 2, "sport"),

        // 购物
        n("jacket", "外套", 1, "shopping"), n("shoes", "鞋", 1, "shopping"),
        n("shirt", "衬衫", 1, "shopping"), n("hat", "帽子", 1, "shopping"),
        n("bag", "包", 1, "shopping"), n("watch", "手表", 1, "shopping"),
        n("discount", "折扣", 2, "shopping", "money"), n("receipt", "收据", 2, "shopping"),
        n("change", "零钱", 2, "shopping", "money"), n("card", "银行卡", 1, "shopping", "money"),
    )

    // ---------------------------------------------------------------- 天气形容词
    private val weatherAdjectives = listOf(
        adj("sunny", "晴朗的", 1, "weather", "weatheradj"), adj("rainy", "下雨的", 1, "weather", "weatheradj"),
        adj("cloudy", "多云的", 2, "weather", "weatheradj"), adj("windy", "有风的", 2, "weather", "weatheradj"),
        adj("snowy", "下雪的", 2, "weather", "weatheradj"), adj("stormy", "暴风雨的", 3, "weather", "weatheradj"),
        adj("foggy", "有雾的", 3, "weather", "weatheradj"),
    )

    // ---------------------------------------------------------------- 专有名词 / 数字 / 金额
    private val proper = listOf(
        n("Li Ming", "李明", 1, "name"), n("Anna", "安娜", 1, "name"),
        n("David", "大卫", 1, "name"), n("Sarah", "莎拉", 1, "name"),
        n("Tom", "汤姆", 1, "name"), n("Lucy", "露西", 1, "name"),
    )

    private val numbers = listOf(
        n("12", "12", 1, "number", "airport"), n("23", "23", 1, "number", "airport"),
        n("305", "305", 2, "number", "hotel"), n("412", "412", 2, "number", "hotel"),
        n("108", "108", 2, "number", "hotel"), n("B7", "B7", 1, "number", "airport"),
    )

    private val prices = listOf(
        n("twelve dollars", "12美元", 1, "price", "money"), n("thirty dollars", "30美元", 1, "price", "money"),
        n("forty-five dollars", "45美元", 2, "price", "money"), n("sixty dollars", "60美元", 2, "price", "money"),
        n("eighty yuan", "80元", 1, "price", "money"), n("two hundred yuan", "200元", 2, "price", "money"),
        n("three hundred yuan", "300元", 2, "price", "money"),
    )

    private val discountPhrases = listOf(
        n("ten percent off", "打九折", 2, "discount", "money"), n("twenty percent off", "打八折", 2, "discount", "money"),
        n("half price", "半价", 1, "discount", "money"), n("a big discount", "很大的折扣", 2, "discount", "money"),
    )

    /**
     * 闭集槽位所需的细粒度标签。
     * 放在这里集中维护，避免为了一个标签去改几十行词条定义。
     */
    private val extraTags = mapOf(
        "never" to setOf("freqneg"),
        // 可以直接作人称表语的形容词，用于 It's … / he will be …
        "tired" to setOf("stateadj"), "happy" to setOf("stateadj"), "sad" to setOf("stateadj"),
        "busy" to setOf("stateadj"), "free" to setOf("stateadj"), "ready" to setOf("stateadj"),
        "hungry" to setOf("stateadj"), "comfortable" to setOf("stateadj"),
        "warm" to setOf("stateadj"), "cool" to setOf("stateadj"), "polite" to setOf("stateadj"),
        // 心理动词，可引导宾语从句
        "think" to setOf("vthink"), "believe" to setOf("vthink"), "know" to setOf("vthink"),
        "feel" to setOf("vthink"), "hope" to setOf("vthink"), "remember" to setOf("vthink"),
        "understand" to setOf("vthink"),
        "want" to setOf("vhope"), "plan" to setOf("vhope"), "decide" to setOf("vhope"),
        "agree" to setOf("vhope"),
        // 适合构成被动语态的动词
        "send" to setOf("passive"), "take" to setOf("passive"), "arrive" to setOf("passive"),
        "book" to setOf("passive"), "check" to setOf("passive"), "pay" to setOf("passive"),
        "sign" to setOf("passive"), "print" to setOf("passive"), "share" to setOf("passive"),
        "bring" to setOf("passive"), "receive" to setOf("passive"), "open" to setOf("passive"),
        "close" to setOf("passive"), "clean" to setOf("passive"), "fix" to setOf("passive"),
        "wear" to setOf("passive"), "make" to setOf("passive"), "give" to setOf("passive"),

        "the doctor" to setOf("role"), "the waiter" to setOf("role"), "the driver" to setOf("role"),
        "the nurse" to setOf("role"), "the receptionist" to setOf("role"), "the coach" to setOf("role"),
        "the customer service agent" to setOf("role"), "the landlord" to setOf("role"),
        "the interviewer" to setOf("role"), "the customer" to setOf("role"),
        "the officer" to setOf("role"), "my teacher" to setOf("role"),
        "my manager" to setOf("role"), "my roommate" to setOf("role"), "my neighbour" to setOf("role"),
        "medicine" to setOf("medicine"), "prescription" to setOf("medicine"),
        "thermometer" to setOf("medicine"),
        "headache" to setOf("symptom"), "cold" to setOf("symptom"), "cough" to setOf("symptom"),
        "stomach ache" to setOf("symptom"), "back pain" to setOf("symptom"),
        "fever" to setOf("symptom"), "allergy" to setOf("symptom"), "infection" to setOf("symptom"),
        "water" to setOf("drink"), "tea" to setOf("drink"), "juice" to setOf("drink"),
        "coffee" to setOf("drink"), "beer" to setOf("drink"),
        "name" to setOf("name"), "number" to setOf("number"),
        "skill" to setOf("skill"), "teamwork" to setOf("skill"), "training" to setOf("skill"),
        "jacket" to setOf("item"), "shoes" to setOf("item"), "shirt" to setOf("item"),
        "hat" to setOf("item"), "bag" to setOf("item"), "watch" to setOf("item"),
        "running shoes" to setOf("item"),
        "towel" to setOf("amenity"), "blanket" to setOf("amenity"), "extra pillow" to setOf("amenity"),
        "wifi" to setOf("amenity"), "key card" to setOf("amenity"), "laundry" to setOf("amenity"),
        "luggage storage" to setOf("amenity"), "room service" to setOf("amenity"),
        "boarding pass" to setOf("luggage"), "passport" to setOf("luggage"),
        "suitcase" to setOf("luggage"), "hand luggage" to setOf("luggage"),
        "business class" to setOf("luggage"), "economy class" to setOf("luggage"),
    )

    // ---------------------------------------------------------------- 城市与机构
    private val cities = listOf(
        n("Shanghai", "上海", 1, "city"), n("Beijing", "北京", 1, "city"),
        n("Tokyo", "东京", 1, "city", "travel"), n("London", "伦敦", 1, "city", "travel"),
        n("New York", "纽约", 1, "city", "travel"), n("Paris", "巴黎", 1, "city", "travel"),
        n("Sydney", "悉尼", 2, "city", "travel"),
    )

    private val orgs = listOf(
        n("a tech company", "一家科技公司", 2, "org", "work"),
        n("a small company", "一家小公司", 1, "org", "work"),
        n("our company", "我们公司", 1, "org", "work"),
        n("a design studio", "一家设计工作室", 3, "org", "work"),
        n("this university", "这所大学", 1, "org", "study"),
        n("a big hospital", "一家大医院", 2, "org", "health"),
        n("this hotel", "这家酒店", 1, "org", "hotel", "travel"),
        n("a busy restaurant", "一家忙碌的餐厅", 2, "org", "restaurant", "food"),
        n("a popular cafe", "一家很受欢迎的咖啡馆", 2, "org", "cafe", "food"),
        n("a modern gym", "一家现代化健身房", 2, "org", "gym", "sport"),
        n("the main bank", "这家主要银行", 2, "org", "bank", "money"),
    )

    /**
     * 不及物动词：这些词不能直接带宾语，模板必须用 {VINT} 而非 {VERB} 取它们，
     * 否则会造出 “May I park gate?” 这种句子。
     */
    private val intransitiveOnly = setOf(
        "work", "wait", "arrive", "leave", "come", "go", "travel", "relax", "hurry",
        "agree", "complain", "apologize", "happen", "walk", "run", "stay", "grow",
        "exercise", "sit", "stand", "sleep",
    )

    /** 不可数名词：不能加冠词、不能变复数，{CNOUN}/{NOUNS} 取词时会排除。 */
    private val massNouns = setOf(
        "information", "advice", "luggage", "news", "money", "work", "homework", "progress",
        "traffic", "weather", "furniture", "equipment", "food", "help", "time", "water",
        "coffee", "tea", "juice", "beer", "rice", "bread", "fruit", "teamwork",
        "business class", "luggage storage", "room service", "laundry", "wifi", "research",
    )

    /**
     * 专有名词与固定短语：不能加冠词、也不能变复数。
     *
     * 这些词一旦被自动标上 `count`，就会混进 {CNOUN}/{NOUNS} 槽位，
     * 造出 "He can sell the Tokyo." / "I want the Anna." 这种句子。
     *
     * 这里按**词条清单**排除，而不是按标签排除：
     * "city" 标签同时被 street / bus / museum / park 当作话题标签使用，
     * 按标签过滤会把这些普通名词一起误伤，而它们恰恰需要可数。
     */
    private val notCountable: Set<String> =
        (cities + orgs + proper + numbers + prices + discountPhrases).map { it.en }.toSet()

    /**
     * 不能直接加冠词的名词 = 不可数名词 + 专有名词。
     * 「The Tokyo」「the luggage」都属于这一类，暴露出来给测试与校验用。
     */
    val nonArticleNouns: Set<String> get() = massNouns + notCountable

    /** 全部词条。 */
    val words: List<Word> = (verbs + nouns + adjectives + adverbs + times + places + people +
        cities + orgs + scoped + proper + numbers + prices + discountPhrases + weatherAdjectives)
        .map { it.copy(tags = it.tags + extraTags[it.en].orEmpty()) }
        .map { w ->
            val extra = when {
                // 动词及物性：默认及物+不及物兼用，明确不及物的只留 i
                w.pos == Pos.VERB && w.en in intransitiveOnly -> setOf("i")
                w.pos == Pos.VERB -> setOf("t", "i")
                // 可数名词才允许加冠词 / 变复数
                // 排除不可数名词（information、luggage…）与专有名词（Tokyo、Anna…）
                w.pos == Pos.NOUN && w.en !in massNouns && w.en !in notCountable -> setOf("count")
                else -> emptySet()
            }
            w.copy(tags = w.tags + extra)
        }
        .distinctBy { it.en to it.pos }

    /** 主题词库：按场景标签聚合，供生成器快速取词。 */
    fun byTags(tags: Set<String>): List<Word> =
        words.filter { w -> w.tags.any { it != G && it in tags } }

    fun byPos(pos: com.eama.english.model.Pos): List<Word> = words.filter { it.pos == pos }
}