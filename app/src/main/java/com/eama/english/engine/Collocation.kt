package com.eama.english.engine

/**
 * 动宾搭配约束。
 *
 * 离线生成最容易被诟病的地方就是「动词 + 宾语」乱配：
 * `drive the holiday` / `park the gate` / `eat the passport` 语法没错，
 * 但没人这么说。根因是 {VERB} 与 {CNOUN} 各自独立取词，彼此不知道对方。
 *
 * 这里给动词标注「允许的宾语语义标签」，生成时用宾语标签反向约束名词槽位：
 * 先定动词，再按它的搭配表挑名词。
 *
 * 设计取舍：
 * - **只约束有明确搭配限制的动词**。like / want / have / love 这类接受
 *   几乎任何宾语的动词不进表，否则反而会限制表达力。
 * - **未列入的动词一律不限制**，保证覆盖率不下降。
 * - 标签复用词库里已有的语义类（transport / food / tech …），不新增体系。
 * - 收窄后若候选为空会退回全量，宁可偶尔不讲究也不能造不出句子。
 */
object Collocation {

    /** 动词原形 → 允许的宾语语义标签（与 Lexicon 中的标签同名）。 */
    private val VERB_OBJECTS: Map<String, Set<String>> = mapOf(
        // ---- 交通出行
        "drive" to setOf("transport"),
        "park" to setOf("transport"),
        "catch" to setOf("transport"),
        "miss" to setOf("transport", "airport"),
        "change" to setOf("money", "transport"),
        "book" to setOf("airport", "travel", "hotel", "restaurant", "service", "amenity"),
        "cancel" to setOf("service", "travel", "airport", "work"),

        // ---- 消费金钱
        "buy" to setOf("shopping", "item", "food", "drink", "amenity", "tech", "party"),
        "sell" to setOf("shopping", "item", "food", "drink", "amenity", "tech", "party"),
        "order" to setOf("food", "drink", "restaurant", "cafe"),
        "pay" to setOf("money", "price", "bank", "shopping"),
        "spend" to setOf("money", "price"),
        "save" to setOf("money", "price"),
        "afford" to setOf("money", "price", "item", "shopping"),

        // ---- 饮食
        "eat" to setOf("food", "restaurant", "cafe"),
        "cook" to setOf("food"),
        "try" to setOf("food", "drink", "restaurant", "cafe", "item"),
        "order" to setOf("food", "drink", "restaurant", "cafe"),

        // ---- 起居
        "clean" to setOf("home", "hotel", "amenity", "city", "restaurant"),
        "open" to setOf("home", "tech", "amenity", "hotel", "bank", "service"),
        "close" to setOf("home", "tech", "amenity", "hotel", "bank", "service"),
        "fix" to setOf("tech", "home", "amenity", "hotel"),
        "wear" to setOf("cloth"),
        "wash" to setOf("home", "cloth", "item"),

        // ---- 文档与设备
        "read" to setOf("study", "tech", "work"),
        "write" to setOf("study", "tech", "work"),
        "print" to setOf("tech", "work", "study", "shopping"),
        "send" to setOf("tech", "work", "social"),
        "share" to setOf("tech", "work", "social"),
        "check" to setOf("service", "tech", "airport", "bank", "health", "amenity", "travel"),
        "call" to setOf("phone", "tech"),
        "answer" to setOf("phone", "tech", "work"),

        // ---- 人际与出行安排
        "visit" to setOf("city", "social", "travel", "study"),
        "meet" to setOf("work", "social"),
        "invite" to setOf("person", "social", "party", "role", "people"),
        "join" to setOf("party", "work", "sport", "gym", "study"),
    )

    /**
     * 逐项搭配表：动词 → 允许的宾语**具体词**（而不是语义类）。
     *
     * 语义类粒度太粗：`drive` 允许 transport，于是会造出
     * "Let me park the plane."——飞机也是 transport，但显然不该被"停"。
     * 这里直接写死能搭配的具体名词，把这一类问题彻底堵死。
     *
     * 优先级高于 [VERB_OBJECTS]：动词同时出现在两张表里时以本表为准。
     */
    private val VERB_ALLOWED_NOUNS: Map<String, Set<String>> = mapOf(
        // ---- 交通：能开 / 能停 / 能坐 / 能赶的对象各不相同
        "drive" to setOf("car", "bus", "taxi", "bike"),
        "park" to setOf("car", "bus", "taxi", "bike"),
        "ride" to setOf("bus", "train", "taxi", "bike", "plane", "subway station"),
        "catch" to setOf("bus", "train", "taxi", "plane", "flight", "subway station", "shuttle bus"),
        "miss" to setOf("bus", "train", "taxi", "plane", "flight", "meeting", "class"),
        "book" to setOf("ticket", "room", "seat", "flight", "lesson", "course", "table"),
        "cancel" to setOf("ticket", "flight", "meeting", "class", "lesson", "order", "appointment"),

        // ---- 钱
        "pay" to setOf("price", "money", "bill", "fee", "rent"),
        // 注意：只列可数名词。{CNOUN} 是「可数名词」槽位，不可数名词（money/time）
        // 永远填不进去——若表里全是不可数名词，这条约束会静默失效并退回到语义类表。
        "spend" to setOf("cash", "price", "bill", "money", "time"),
        "save" to setOf("money", "file", "photo", "email", "time"),
        "afford" to setOf("price", "money", "house", "car", "ticket", "bill"),
        "change" to setOf("cash", "money", "ticket", "seat", "flight"),

        // ---- 吃喝
        "eat" to setOf(
            "pizza", "salad", "sandwich", "soup", "steak", "rice", "noodles", "bread",
            "fruit", "dessert", "breakfast", "lunch", "dinner", "apple", "cake",
            "cheese", "fish", "egg", "meal",
        ),
        "cook" to setOf("food", "breakfast", "lunch", "dinner", "meal", "soup", "rice", "fish"),
        "drink" to setOf("water", "coffee", "tea", "juice", "beer", "wine", "milk", "lemonade", "smoothie"),
        "order" to setOf(
            "pizza", "salad", "soup", "steak", "rice", "noodles", "coffee", "tea",
            "juice", "beer", "breakfast", "lunch", "dinner", "meal", "dessert", "cake",
        ),

        // ---- 居家
        "clean" to setOf("room", "house", "home", "window", "car", "table"),
        "open" to setOf("app", "door", "window", "account", "screen", "file", "email", "shop"),
        "close" to setOf("app", "door", "window", "account", "file", "shop"),
        "fix" to setOf("phone", "computer", "screen", "battery", "file", "app", "bike", "car"),
        "wear" to setOf("clothes", "shirt", "jacket", "dress", "hat", "shoes", "scarf", "watch"),
        "wash" to setOf("clothes", "shirt", "shoes", "towel", "car", "apple", "fruit"),

        // ---- 文档设备
        "read" to setOf("book", "report", "email", "message", "file", "story", "exam", "homework", "map"),
        "write" to setOf("email", "message", "file", "report", "letter", "note", "exam"),
        "print" to setOf("file", "report", "ticket", "photo", "email", "note"),
        "send" to setOf("email", "message", "file", "photo", "report", "letter", "note"),
        "share" to setOf("file", "photo", "email", "message", "report", "screen", "app"),
        "check" to setOf(
            "passport", "ticket", "card", "account", "gate", "appointment", "screen",
            "schedule", "bill", "receipt", "report", "file",
        ),
        "call" to setOf("phone", "friend", "family", "manager", "colleague"),
        "answer" to setOf("phone", "email", "message", "question"),

        // ---- 人际
        "visit" to setOf(
            "museum", "park", "city", "library", "hospital", "bank", "friend",
            "family", "shop", "supermarket", "bakery", "cinema", "post office",
        ),
        "meet" to setOf("friend", "family", "colleague", "team", "manager", "teacher", "coach", "guest"),
        "invite" to setOf("friend", "family", "guest", "colleague", "manager", "guest"),
        "join" to setOf("class", "course", "meeting", "party", "team", "training"),
    )

    /** 逐项搭配优先：动词出现在本表时返回具体词表，否则返回 null。 */
    fun allowedNouns(verbBase: String): Set<String>? =
        VERB_ALLOWED_NOUNS[verbBase.lowercase()]

    /**
     * 逐项搭配表本身的只读视图，**不受任何开关影响**。
     *
     * 离线校验必须用这一份来判定对错：如果用 [allowedNouns]，
     * 一旦把逐项表关掉，校验就会自动改用宽松的语义类规则，
     * 于是「关掉逐项表」和「开着逐项表」测出来同样是 0%——
     * 指标失去分辨力，回归就抓不住了。
     */
    fun expectedNouns(verbBase: String): Set<String>? =
        VERB_ALLOWED_NOUNS[verbBase.lowercase()]

    /**
     * 取某个动词允许的宾语标签；返回 null 表示该动词不做搭配限制。
     *
     * @param verbBase 动词原形（如 drive、Book、BOOKS 传原形更稳）
     */
    fun allowedObjectTags(verbBase: String): Set<String>? =
        VERB_OBJECTS[verbBase.lowercase()]

    /** 判断动词是否会限制宾语，用于决定是否启用反向约束。 */
    fun constrains(verbBase: String): Boolean = allowedObjectTags(verbBase) != null
}