package com.eama.english.engine

import com.eama.english.model.Move
import com.eama.english.model.Role
import com.eama.english.model.Scene
import com.eama.english.model.Template

/**
 * 场景剧本库。每个场景 = 角色 + 按语篇顺序排列的话轮（Move），
 * 话轮里的句式变体保证同一场景每次生成的说法都不完全一样。
 */
object Scenes {

    private fun tpl(
        id: String,
        en: String,
        zh: String,
        grammar: String,
        cefr: Int,
        politeness: Int = 1,
        key: Boolean = false,
    ): Template {
        val tags = if (key) setOf("key") else emptySet()
        return Template(id, en, zh, grammar, cefr, tags, politeness)
    }

    private fun key(
        id: String,
        en: String,
        zh: String,
        grammar: String,
        cefr: Int,
        politeness: Int = 1,
    ) = tpl(id, en, zh, grammar, cefr, politeness, key = true)

    private fun role(zh: String, en: String) = Role(zh, en)

    // ------------------------------------------------------------------ 机场
    private val airport = Scene(
        id = "airport",
        zh = "机场值机",
        en = "At the Airport",
        emoji = "✈️",
        cefr = 2,
        politeness = 2,
        tags = setOf("airport", "travel", "transport"),
        roles = listOf(role("旅客", "Passenger"), role("值机员", "Agent")),
        keyPhrases = listOf(
            key("ap_k1", "I'd like to check in for my flight.", "我想办理登机手续。", "请求", 2, 2),
            key("ap_k2", "Could I have a window seat?", "可以要一个靠窗的座位吗？", "请求", 2, 2),
            key("ap_k3", "Is this flight on time?", "这趟航班准点吗？", "询问", 2, 2),
        ),
        moves = listOf(
            Move(
                1, "打招呼",
                listOf(
                    tpl("ap_m1a", "Good morning. Where are you flying today?", "早上好。您今天飞往哪里？", "寒暄", 2, 2),
                    tpl("ap_m1b", "Good afternoon. May I see your passport, please?", "下午好。可以看一下您的护照吗？", "寒暄", 2, 2),
                ),
            ),
            Move(
                0, "说明来意",
                listOf(
                    key("ap_m2", "I'd like to check in for my flight to {CITY}.", "我想办理飞往{CITY}的航班登机。", "请求", 2, 2),
                    tpl("ap_m2b", "Hello, I'm here to check in for my flight.", "你好，我来办理登机手续。", "寒暄", 1, 2),
                ),
            ),
            Move(
                1, "核对信息",
                listOf(
                    tpl("ap_m3a", "Could I have your passport and ticket, please?", "可以给我您的护照和机票吗？", "请求", 2, 2),
                    tpl("ap_m3b", "May I see your booking reference?", "可以看一下您的预订编号吗？", "请求", 2, 2),
                ),
            ),
            Move(
                0, "提供信息",
                listOf(
                    tpl("ap_m4a", "Here you are.", "给您。", "应答", 1, 1),
                    tpl("ap_m4b", "Sure, here it is.", "好的，在这里。", "应答", 1, 1),
                ),
            ),
            Move(
                1, "分配座位",
                listOf(
                    tpl("ap_m5a", "Would you prefer a window seat or an aisle seat?", "您想要靠窗还是靠过道的座位？", "询问", 2, 2),
                    tpl("ap_m5b", "Do you have any preference for your seat?", "您对座位有什么偏好吗？", "询问", 2, 2),
                ),
            ),
            Move(
                0, "提出偏好",
                listOf(
                    key("ap_m6", "Could I have a window seat, please?", "可以要一个靠窗的座位吗？", "请求", 2, 2),
                    tpl("ap_m6b", "An aisle seat is fine, thank you.", "靠过道的座位就好，谢谢。", "应答", 2, 2),
                ),
            ),
            Move(
                1, "告知登机信息",
                listOf(
                    tpl("ap_m7a", "You're at gate {NUMBER}. Boarding starts at {TIMEAT}.", "您在{NUMBER}登机口，登机在{TIMEAT}开始。", "信息告知", 2, 2),
                    tpl("ap_m7b", "Here's your boarding pass. Please be at the gate by {TIME}.", "这是您的登机牌，请{TIME}前到达登机口。", "信息告知", 2, 2),
                ),
            ),
            Move(
                0, "询问行李",
                listOf(
                    key("ap_m8", "How many bags are you checking in today?", "您今天托运几件行李？", "询问", 1, 2),
                    tpl("ap_m8b", "Are you checking any luggage today?", "您今天有行李要托运吗？", "询问", 2, 2),
                ),
            ),
            Move(
                0, "礼貌结束",
                listOf(
                    tpl("ap_m9a", "Thank you very much.", "非常感谢。", "致谢", 1, 2),
                    tpl("ap_m9b", "Thanks for your help.", "谢谢您的帮助。", "致谢", 1, 2),
                ),
                optional = true,
            ),
            Move(
                1, "礼貌结束",
                listOf(
                    tpl("ap_m10a", "You're welcome. Have a pleasant flight.", "不客气，祝您旅途愉快。", "祝愿", 2, 2),
                    tpl("ap_m10b", "My pleasure. Safe travels!", "很高兴为您服务，祝您一路平安！", "祝愿", 2, 2),
                ),
            ),
        ),
        tips = listOf(
            "值机柜台常用敬语：Could I… / May I… 比 Can I 更礼貌",
            "托运行李用 check in，领取行李用 collect / pick up",
            "boarding pass = 登机牌，gate = 登机口，terminal = 航站楼",
        ),
    )

    // ------------------------------------------------------------------ 餐厅
    private val restaurant = Scene(
        id = "restaurant",
        zh = "餐厅点餐",
        en = "At the Restaurant",
        emoji = "🍽️",
        cefr = 1,
        politeness = 1,
        tags = setOf("restaurant", "food", "cafe"),
        roles = listOf(role("顾客", "Customer"), role("服务员", "Waiter")),
        keyPhrases = listOf(
            key("re_k1", "Could I see the menu, please?", "可以看一下菜单吗？", "请求", 1, 1),
            key("re_k2", "What would you recommend?", "你推荐什么？", "询问", 2, 1),
        ),
        moves = listOf(
            Move(
                1, "招呼客人",
                listOf(
                    tpl("re_m1a", "Good evening. Do you have a reservation?", "晚上好，您有预订吗？", "寒暄", 1, 1),
                    tpl("re_m1b", "Hello, welcome! How many people are with you?", "您好，欢迎光临！几位一起？", "寒暄", 1, 1),
                ),
            ),
            Move(
                0, "回应并入座",
                listOf(
                    tpl("re_m2a", "Just one, thank you.", "就一位，谢谢。", "应答", 1, 1),
                    tpl("re_m2b", "Yes, I have a reservation.", "是的，我有预订。", "应答", 1, 1),
                ),
            ),
            Move(
                1, "递菜单",
                listOf(
                    key("re_m3", "Could I see the menu, please?", "可以给我菜单吗？", "请求", 1, 1),
                    tpl("re_m3b", "Here is the menu. Can I get you anything to drink?", "这是菜单，需要点喝的吗？", "服务", 2, 1),
                ),
            ),
            Move(
                0, "点餐",
                listOf(
                    key("re_m4", "I'd like to order the {ADJ} {FOOD}, please.", "我想要一份{ADJ}的{FOOD}。", "点单", 2, 1),
                    tpl("re_m4b", "Could I have the {ADJ} {FOOD}?", "可以给我{ADJ}的{FOOD}吗？", "点单", 2, 1),
                ),
            ),
            Move(
                1, "确认并推荐",
                listOf(
                    tpl("re_m5a", "Excellent choice. Anything to drink?", "很好的选择。喝点什么吗？", "服务", 1, 1),
                    tpl("re_m5b", "Our {FOOD} is very popular. Would you like to try it?", "我们的{FOOD}很受欢迎，要试试吗？", "推荐", 2, 1),
                ),
            ),
            Move(
                0, "回应",
                listOf(
                    tpl("re_m6a", "Just some water, please.", "只要一些水，谢谢。", "应答", 1, 1),
                    tpl("re_m6b", "Yes, I'd like to try it.", "好的，我想试试。", "应答", 1, 1),
                ),
                optional = true,
            ),
            Move(
                1, "上菜询问",
                listOf(
                    tpl("re_m7a", "How is everything?", "菜还合口味吗？", "服务", 2, 1),
                    tpl("re_m7b", "Is everything all right?", "一切都还好吗？", "服务", 2, 1),
                ),
            ),
            Move(
                0, "结账",
                listOf(
                    key("re_m8", "Could I have the bill, please?", "可以买单吗？", "请求", 2, 1),
                    tpl("re_m8b", "Excuse me, could we have the check?", "打扰一下，可以结账吗？", "请求", 2, 1),
                ),
            ),
            Move(
                1, "礼貌结束",
                listOf(
                    tpl("re_m9", "Thank you. Have a nice evening!", "谢谢，祝您有个愉快的夜晚！", "祝愿", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "点餐句型：I'd like to order… / Could I have…",
            "买单用 bill（英式）或 check（美式），比 pay 更自然",
            "常点饮品：a table for two, the set menu, non-alcoholic drinks",
        ),
    )

    // ------------------------------------------------------------------ 求职面试
    private val interview = Scene(
        id = "interview",
        zh = "求职面试",
        en = "Job Interview",
        emoji = "💼",
        cefr = 3,
        politeness = 2,
        tags = setOf("work", "job", "study"),
        roles = listOf(role("求职者", "Candidate"), role("面试官", "Interviewer")),
        keyPhrases = listOf(
            key("iv_k1", "Tell me about yourself.", "请介绍一下你自己。", "开场", 2, 2),
            key("iv_k2", "What are your strengths?", "你的优势是什么？", "开放问答", 2, 2),
        ),
        moves = listOf(
            Move(
                1, "开场寒暄",
                listOf(
                    tpl("iv_m1a", "Good morning, thank you for coming.", "早上好，谢谢你来。", "寒暄", 1, 2),
                    tpl("iv_m1b", "Thanks for having me. Please have a seat.", "谢谢您邀请我，请坐。", "寒暄", 2, 2),
                ),
            ),
            Move(
                0, "自我介绍",
                listOf(
                    key("iv_m2", "I'm {ROLE}. I {VERB} the {WORKITEM} {TIME}.", "我是{ROLE}。我{TIME}{V}{WORKITEM}。", "自我介绍", 3, 2),
                    tpl("iv_m2b", "Let me introduce myself. I'm {ROLE} with {ADJ} {WORKITEM}.", "让我介绍一下自己，我是{ROLE}，有{ADJ}的{WORKITEM}。", "自我介绍", 3, 2),
                ),
            ),
            Move(
                1, "询问经历",
                listOf(
                    key("iv_m3", "What {WORKITEM} do you have?", "你有哪些{WORKITEM}？", "开放问答", 2, 2),
                    tpl("iv_m3b", "Could you tell me about your experience?", "能谈谈你的经历吗？", "开放问答", 2, 2),
                ),
            ),
            Move(
                0, "举例说明",
                listOf(
                    tpl("iv_m4a", "I {VERB} the {WORKITEM} {TIME}.", "我{TIME}{V}{WORKITEM}。", "举例", 2, 2),
                    tpl("iv_m4b", "I {BEI} quite {ADJ} at {WORKITEM}.", "我的{WORKITEM}相当{ADJ}。", "举例", 3, 2),
                ),
            ),
            Move(
                1, "追问弱点",
                listOf(
                    tpl("iv_m5a", "What is your biggest weakness?", "你最大的缺点是什么？", "开放问答", 3, 2),
                    tpl("iv_m5b", "Where do you want to be in five years?", "五年后你希望做到什么位置？", "开放问答", 3, 2),
                ),
            ),
            Move(
                0, "委婉作答",
                listOf(
                    tpl("iv_m6a", "I'm working on it, and I'm getting better.", "我正在改进，而且越来越好了。", "委婉表达", 3, 2),
                    tpl("iv_m6b", "I hope to be {ADJ} at {WORKITEM} in the future.", "我希望在{WORKITEM}上更加{ADJ}。", "委婉表达", 3, 2),
                ),
            ),
            Move(
                1, "提问环节",
                listOf(
                    tpl("iv_m7a", "Do you have any questions for us?", "你有什么想问我们的吗？", "开放问答", 2, 2),
                    tpl("iv_m7b", "What questions do you have for me?", "你有什么想问我的？", "开放问答", 2, 2),
                ),
            ),
            Move(
                0, "礼貌收尾",
                listOf(
                    tpl("iv_m8a", "Yes. When can I expect to hear from you?", "有的。什么时候能收到您的回复？", "跟进", 3, 2),
                    tpl("iv_m8b", "No, thank you. Thank you for your time.", "暂时没有，谢谢您的时间。", "致谢", 2, 2),
                ),
            ),
        ),
        tips = listOf(
            "自我介绍用「现在经历 + 过去成绩 + 未来目标」三段式",
            "谈缺点要真实但可改进：I'm working on…",
            "结尾主动跟进：When can I expect to hear from you?",
        ),
    )

    // ------------------------------------------------------------------ 看医生
    private val doctor = Scene(
        id = "doctor",
        zh = "看医生",
        en = "At the Doctor's",
        emoji = "🏥",
        cefr = 2,
        politeness = 1,
        tags = setOf("health", "city"),
        roles = listOf(role("病人", "Patient"), role("医生", "Doctor")),
        keyPhrases = listOf(
            key("dc_k1", "I've had a {SYMPTOM} since {TIME}.", "我从{TIME}开始{SYMPTOM}。", "陈述症状", 2, 1),
            key("dc_k2", "How long have you had this problem?", "这个情况持续多久了？", "问诊", 2, 1),
        ),
        moves = listOf(
            Move(
                1, "问诊开场",
                listOf(
                    key("dc_m1", "How long have you had this problem?", "这个情况持续多久了？", "问诊", 2, 1),
                    tpl("dc_m1b", "What seems to be the problem?", "哪里不舒服？", "问诊", 2, 1),
                ),
            ),
            Move(
                0, "陈述症状",
                listOf(
                    key("dc_m2", "I've had a {SYMPTOM} since {TIME}.", "我从{TIME}开始{SYMPTOM}。", "陈述症状", 2, 1),
                    tpl("dc_m2b", "I feel {ADJ} and I can't {VINT} well.", "我感到{ADJ}，而且没法好好{V}。", "陈述症状", 2, 1),
                ),
            ),
            Move(
                1, "进一步询问",
                listOf(
                    tpl("dc_m3a", "Are you allergic to any medicine?", "您对什么药过敏吗？", "问诊", 3, 1),
                    tpl("dc_m3b", "Is the pain {ADJ} or {ADJ}?", "疼痛是{ADJ}还是{ADJ}？", "问诊", 2, 1),
                ),
            ),
            Move(
                0, "回答",
                listOf(
                    tpl("dc_m4a", "No, I'm not allergic to anything.", "不，我对什么都不过敏。", "应答", 2, 1),
                    tpl("dc_m4b", "Yes, I take {MEDICINE} every day.", "是的，我每天服{MEDICINE}。", "应答", 2, 1),
                ),
                optional = true,
            ),
            Move(
                1, "给出建议",
                listOf(
                    tpl("dc_m5a", "Take this {MEDICINE} twice a day and drink more {LIQUID}.", "这个{MEDICINE}一天吃两次，多喝{LIQUID}。", "医嘱", 2, 1),
                    tpl("dc_m5b", "You should rest and come back in three days.", "您应该休息，三天后来复诊。", "医嘱", 2, 1),
                ),
            ),
            Move(
                0, "确认并致谢",
                listOf(
                    tpl("dc_m6a", "Thank you, doctor. I'll do that.", "好的医生，我会照做的。", "致谢", 1, 1),
                    tpl("dc_m6b", "How much do I need to pay?", "我需要付多少钱？", "询问", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "描述症状三要素：症状 + 持续时间 + 诱因",
            "常见症状词：headache, fever, cough, pain, dizzy",
            "英语问诊常用现在完成时：I've had… since…",
        ),
    )

    // ------------------------------------------------------------------ 酒店入住
    private val hotel = Scene(
        id = "hotel",
        zh = "酒店入住",
        en = "At the Hotel",
        emoji = "🏨",
        cefr = 2,
        politeness = 1,
        tags = setOf("hotel", "travel", "city"),
        roles = listOf(role("客人", "Guest"), role("前台", "Receptionist")),
        keyPhrases = listOf(
            key("ht_k1", "I booked a room under the name {NAME}.", "我用{NAME}这个名字订了房间。", "信息核对", 2, 1),
            key("ht_k2", "What time is breakfast?", "早餐几点开始？", "询问", 1, 1),
        ),
        moves = listOf(
            Move(
                0, "说明预订",
                listOf(
                    key("ht_m1", "Hi, I booked a room under the name {NAME}.", "你好，我用{NAME}这个名字订了房间。", "信息核对", 2, 1),
                    tpl("ht_m1b", "Hello. I'd like to check in, please.", "你好，我想办理入住。", "寒暄", 1, 1),
                ),
            ),
            Move(
                1, "核对信息",
                listOf(
                    tpl("ht_m2a", "May I see your passport, please?", "可以看一下您的护照吗？", "请求", 2, 1),
                    tpl("ht_m2b", "Could you spell your last name for me?", "您能拼一下您的姓吗？", "请求", 2, 1),
                ),
            ),
            Move(
                0, "确认房间",
                listOf(
                    tpl("ht_m3a", "Yes, that's right.", "对，没错。", "确认", 1, 1),
                    tpl("ht_m3b", "You're in room {NUMBER}. Here is your {SERVICE}.", "您在{NUMBER}号房，这是您的{SERVICE}。", "信息告知", 2, 1),
                ),
            ),
            Move(
                0, "询问服务",
                listOf(
                    key("ht_m4", "What time is breakfast?", "早餐几点开始？", "询问", 1, 1),
                    tpl("ht_m4b", "Is {SERVICE} included in the room price?", "{SERVICE}包含在房费里吗？", "询问", 2, 1),
                ),
            ),
            Move(
                1, "回答",
                listOf(
                    tpl("ht_m5a", "Breakfast is from {TIMEAT} to {TIMEAT} {PLACE}.", "早餐在{TIMEAT}到{TIMEAT}，{PLACE}。", "信息告知", 2, 1),
                    tpl("ht_m5b", "Yes, it's included. The key card is on the desk.", "是的，包含在内。房卡在前台。", "信息告知", 2, 1),
                ),
            ),
            Move(
                0, "提出需求",
                listOf(
                    tpl("ht_m6a", "Could I have the {ADJ} room, please?", "可以给我那间{ADJ}的房间吗？", "请求", 2, 1),
                    tpl("ht_m6b", "Does the hotel offer {SERVICE}?", "酒店提供{SERVICE}吗？", "询问", 2, 1),
                ),
                optional = true,
            ),
            Move(
                1, "礼貌结束",
                listOf(
                    tpl("ht_m7", "You're welcome. Enjoy your stay.", "不客气，祝您住得愉快。", "祝愿", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "check in 入住 / check out 退房",
            "房间设施：single room, double room, breakfast, Wi-Fi, air conditioning",
            "提出需求用 Could I have… 比 I want… 礼貌得多",
        ),
    )

    // ------------------------------------------------------------------ 购物
    private val shopping = Scene(
        id = "shopping",
        zh = "商店购物",
        en = "Shopping",
        emoji = "🛍️",
        cefr = 1,
        politeness = 1,
        tags = setOf("shopping", "money", "city"),
        roles = listOf(role("顾客", "Shopper"), role("店员", "Staff")),
        keyPhrases = listOf(
            key("sh_k1", "How much is this?", "这个多少钱？", "询问价格", 1, 1),
            key("sh_k2", "Can I try it on?", "我可以试穿吗？", "请求", 2, 1),
        ),
        moves = listOf(
            Move(
                1, "招呼",
                listOf(
                    tpl("sh_m1a", "Hello! Can I help you find anything?", "您好！需要我帮您找什么吗？", "寒暄", 2, 1),
                    tpl("sh_m1b", "Hi there. Let me know if you need anything.", "您好，需要帮忙随时说。", "寒暄", 2, 1),
                ),
            ),
            Move(
                0, "说明需求",
                listOf(
                    tpl("sh_m2a", "I'm looking for the {ADJ} {ITEM}.", "我在找那件{ADJ}的{ITEM}。", "需求表达", 1, 1),
                    key("sh_m2b", "Can I try on this {ADJ} {ITEM}?", "我可以试试这件{ADJ}的{ITEM}吗？", "请求", 2, 1),
                ),
            ),
            Move(
                1, "协助或建议",
                listOf(
                    tpl("sh_m3a", "This one is very {ADJ}. Would you like to try it?", "这件非常{ADJ}，要试试吗？", "推荐", 2, 1),
                    tpl("sh_m3b", "The fitting room is over there, on the left.", "试衣间在那边左边。", "指引", 2, 1),
                ),
            ),
            Move(
                0, "询价",
                listOf(
                    key("sh_m4", "How much is this {ITEM}?", "这件{ITEM}多少钱？", "询问价格", 1, 1),
                    tpl("sh_m4b", "Is this {ITEM} on sale?", "这件{ITEM}在打折吗？", "询问价格", 2, 1),
                ),
            ),
            Move(
                1, "报价与结账",
                listOf(
                    tpl("sh_m5a", "It comes to {PRICE}, and there's {DISCOUNT} today.", "一共{PRICE}，而且今天{DISCOUNT}。", "信息告知", 2, 1),
                    tpl("sh_m5b", "That'll be {PRICE} in total.", "一共是{PRICE}。", "信息告知", 1, 1),
                ),
            ),
            Move(
                0, "决定",
                listOf(
                    tpl("sh_m6a", "I'll take it, thank you.", "我要了，谢谢。", "决定", 1, 1),
                    tpl("sh_m6b", "It's a little expensive. Can I think about it?", "有点贵，我能再想想吗？", "委婉拒绝", 2, 1),
                ),
            ),
        ),
        tips = listOf(
            "询价：How much is…? / What does it cost?",
            "试穿试戴用 try on，试鞋用 try on shoes，试戴戒指 wear / try on",
            "决定购买：I'll take it. 放弃购买：I'll think about it.",
        ),
    )

    // ------------------------------------------------------------------ 银行
    private val bank = Scene(
        id = "bank",
        zh = "银行开户",
        en = "At the Bank",
        emoji = "🏦",
        cefr = 2,
        politeness = 2,
        tags = setOf("bank", "money"),
        roles = listOf(role("客户", "Customer"), role("柜员", "Teller")),
        keyPhrases = listOf(
            key("bk_k1", "I'd like to open an account.", "我想开个账户。", "请求", 1, 2),
            key("bk_k2", "Could you tell me the fees?", "能告诉我手续费吗？", "询问", 2, 2),
            key("bk_k3", "I need to change some cash.", "我需要换一些现金。", "请求", 1, 1),
        ),
        moves = listOf(
            Move(
                0, "说明来意",
                listOf(
                    key("bk_m1a", "I'd like to open an account, please.", "我想开个账户。", "请求", 1, 2),
                    tpl("bk_m1b", "Hello, I want to open a bank account.", "你好，我想开个银行账户。", "寒暄", 1, 2),
                ),
            ),
            Move(
                1, "询问需求",
                listOf(
                    tpl("bk_m2a", "Would you like a current account or a savings account?", "您要活期账户还是储蓄账户？", "询问", 2, 2),
                    tpl("bk_m2b", "Do you want to save money or just keep it here?", "您是想存钱还是只是放在这里？", "询问", 2, 2),
                ),
            ),
            Move(
                0, "作出选择",
                listOf(
                    tpl("bk_m3a", "A savings account, please.", "请给我开储蓄账户。", "应答", 1, 1),
                    tpl("bk_m3b", "Just a current account is fine.", "活期账户就行。", "应答", 2, 1),
                ),
            ),
            Move(
                1, "核对身份",
                listOf(
                    tpl("bk_m4a", "Could I see your ID card?", "可以看一下您的身份证吗？", "请求", 1, 2),
                    tpl("bk_m4b", "May I have your passport for a moment?", "可以借用一下您的护照吗？", "请求", 2, 2),
                ),
            ),
            Move(
                0, "递交材料",
                listOf(
                    tpl("bk_m5a", "Here you are.", "给您。", "应答", 1, 1),
                    tpl("bk_m5b", "Sure, here it is.", "好的，在这里。", "应答", 1, 1),
                ),
            ),
            Move(
                1, "确认账户信息",
                listOf(
                    tpl("bk_m6a", "Your account number is on this card.", "您的账号在这张卡上。", "告知", 2, 2),
                    tpl("bk_m6b", "Please keep your card safe.", "请保管好您的卡。", "提醒", 1, 2),
                ),
            ),
            Move(
                0, "道谢收尾",
                listOf(
                    tpl("bk_m7a", "Thank you very much.", "非常感谢。", "致谢", 1, 1),
                    tpl("bk_m7b", "Thanks for your help.", "谢谢您的帮助。", "致谢", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "开户：open an account；销户：close an account",
            "活期 current account / 储蓄 savings account",
            "换汇：change money / exchange some cash；手续费 fee",
        ),
    )

    // ------------------------------------------------------------------ 健身房
    private val gym = Scene(
        id = "gym",
        zh = "健身房办卡",
        en = "At the Gym",
        emoji = "🏋️",
        cefr = 2,
        politeness = 1,
        tags = setOf("gym", "sport", "health"),
        roles = listOf(role("会员", "Member"), role("前台", "Receptionist")),
        keyPhrases = listOf(
            key("gy_k1", "How much is the membership?", "会员费多少钱？", "询问", 1, 1),
            key("gy_k2", "Are there any classes for beginners?", "有适合初学者的课程吗？", "询问", 2, 1),
            key("gy_k3", "I'd like to sign up for a monthly pass.", "我想办个月卡。", "请求", 2, 1),
        ),
        moves = listOf(
            Move(
                0, "咨询价格",
                listOf(
                    key("gy_m1a", "How much is the monthly membership?", "月卡多少钱？", "询问", 1, 1),
                    tpl("gy_m1b", "What does a year cost?", "年卡多少钱？", "询问", 1, 1),
                ),
            ),
            Move(
                1, "介绍套餐",
                listOf(
                    tpl("gy_m2a", "A monthly pass is two hundred yuan.", "月卡两百元。", "告知", 2, 1),
                    tpl("gy_m2b", "The first month is free for new members.", "新会员首月免费。", "告知", 2, 1),
                ),
            ),
            Move(
                0, "追问课程",
                listOf(
                    key("gy_m3a", "Do you have any classes for beginners?", "有适合初学者的课程吗？", "询问", 2, 1),
                    tpl("gy_m3b", "Is there a coach who can help me?", "有教练能帮我吗？", "询问", 2, 1),
                ),
            ),
            Move(
                1, "回应并推荐",
                listOf(
                    tpl("gy_m4a", "Yes, we have yoga and swimming classes.", "我们有瑜伽和游泳课。", "应答", 2, 1),
                    tpl("gy_m4b", "Our coach can show you the basics.", "我们的教练可以教您基础动作。", "应答", 2, 1),
                ),
            ),
            Move(
                0, "决定办卡",
                listOf(
                    tpl("gy_m5a", "I'd like to sign up for a monthly pass.", "我想办个月卡。", "请求", 2, 1),
                    tpl("gy_m5b", "Okay, I'll take the monthly one.", "好，我选月卡。", "决定", 2, 1),
                ),
            ),
            Move(
                1, "办理登记",
                listOf(
                    tpl("gy_m6a", "Could I have your name and phone number?", "可以告诉我您的姓名和电话吗？", "请求", 1, 1),
                    tpl("gy_m6b", "Please fill in this form.", "请填一下这张表。", "请求", 1, 1),
                ),
            ),
            Move(
                0, "确认完成",
                listOf(
                    tpl("gy_m7a", "Here you are.", "给您。", "应答", 1, 1),
                    tpl("gy_m7b", "That's all, thank you.", "就这些，谢谢。", "致谢", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "办卡：sign up for a pass / get a membership",
            "教练 coach；课程 class；年卡 annual pass",
            "用 I take / I'll go with 表达选定，比 I want 更自然",
        ),
    )

    // ------------------------------------------------------------------ 打车
    private val taxi = Scene(
        id = "taxi",
        zh = "打车出行",
        en = "Taking a Taxi",
        emoji = "🚕",
        cefr = 1,
        politeness = 1,
        tags = setOf("transport", "city", "travel"),
        roles = listOf(role("乘客", "Passenger"), role("司机", "Driver")),
        keyPhrases = listOf(
            key("tx_k1", "Could you take me to the station, please?", "能送我到车站吗？", "请求", 1, 1),
            key("tx_k2", "How much is the fare to the airport?", "到机场多少钱车费？", "询问", 2, 1),
            key("tx_k3", "Please stop here, thank you.", "请在这里停，谢谢。", "要求", 1, 1),
        ),
        moves = listOf(
            Move(
                1, "招呼上车",
                listOf(
                    tpl("tx_m1a", "Where are you going?", "您要去哪儿？", "询问", 1, 1),
                    tpl("tx_m1b", "Hello, where can I take you?", "您好，我去哪儿接您？", "询问", 1, 1),
                ),
            ),
            Move(
                0, "说明目的地",
                listOf(
                    key("tx_m2a", "Could you take me to the station, please?", "能送我到车站吗？", "请求", 1, 1),
                    tpl("tx_m2b", "I want to go to {PLACE}, please.", "我想去{PLACE}。", "请求", 1, 1),
                ),
            ),
            Move(
                1, "确认路线",
                listOf(
                    tpl("tx_m3a", "Sure, we can take the main road.", "好的，我们走主路。", "应答", 2, 1),
                    tpl("tx_m3b", "That's about twenty minutes.", "大概二十分钟。", "告知", 2, 1),
                ),
            ),
            Move(
                0, "途中询问",
                listOf(
                    key("tx_m4a", "How much is the fare to the airport?", "到机场车费多少？", "询问", 2, 1),
                    tpl("tx_m4b", "Can I pay by card?", "可以刷卡吗？", "询问", 2, 1),
                ),
            ),
            Move(
                1, "回应",
                listOf(
                    tpl("tx_m5a", "It's about forty yuan.", "大约四十元。", "应答", 1, 1),
                    tpl("tx_m5b", "Of course, you can pay by card.", "当然可以刷卡。", "应答", 2, 1),
                ),
            ),
            Move(
                1, "到达提醒",
                listOf(
                    tpl("tx_m6a", "We're almost there.", "我们快到了。", "告知", 1, 1),
                    tpl("tx_m6b", "Here is your stop.", "到站了。", "告知", 1, 1),
                ),
            ),
            Move(
                0, "要求停车",
                listOf(
                    key("tx_m7a", "Please stop here, thank you.", "请在这里停，谢谢。", "要求", 1, 1),
                    tpl("tx_m7b", "You can stop here, thanks.", "您可以在这里停，谢谢。", "要求", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "打车说 take me to… 或 drop me off at…",
            "车费 fare；刷卡 pay by card；找零 change",
            "主动要求停车用 Please stop here，比 Stop 更礼貌",
        ),
    )

    // ------------------------------------------------------------------ 邮局
    private val postOffice = Scene(
        id = "post",
        zh = "邮局寄件",
        en = "At the Post Office",
        emoji = "📮",
        cefr = 2,
        politeness = 1,
        tags = setOf("shipping", "city", "service"),
        roles = listOf(role("寄件人", "Sender"), role("职员", "Clerk")),
        keyPhrases = listOf(
            key("ps_k1", "I'd like to send this parcel to Shanghai.", "我想把这个包裹寄到上海。", "请求", 2, 1),
            key("ps_k2", "How long does it take?", "要多久能到？", "询问", 2, 1),
            key("ps_k3", "Do you have a bigger box?", "有更大的盒子吗？", "询问", 2, 1),
        ),
        moves = listOf(
            Move(
                0, "说明来意",
                listOf(
                    key("ps_m1a", "I'd like to send this parcel to Shanghai.", "我想把这个包裹寄到上海。", "请求", 2, 1),
                    tpl("ps_m1b", "I want to post a letter, please.", "我想寄一封信。", "请求", 1, 1),
                ),
            ),
            Move(
                1, "询问细节",
                listOf(
                    tpl("ps_m2a", "Is there anything inside that needs special care?", "里面有需要小心处理的东西吗？", "询问", 3, 1),
                    tpl("ps_m2b", "Do you have a bigger box?", "有更大的盒子吗？", "询问", 2, 1),
                ),
            ),
            Move(
                0, "补充说明",
                listOf(
                    tpl("ps_m3a", "Just some books, nothing fragile.", "只是一些书，没有易碎品。", "应答", 2, 1),
                    tpl("ps_m3b", "It's a small box.", "是个小盒子。", "应答", 1, 1),
                ),
            ),
            Move(
                1, "报价并说明时效",
                listOf(
                    tpl("ps_m4a", "The fee is thirty yuan.", "运费三十元。", "告知", 1, 1),
                    key("ps_m4b", "It usually takes three days.", "通常需要三天。", "告知", 2, 1),
                ),
            ),
            Move(
                0, "追问时效",
                listOf(
                    key("ps_m5a", "How long does it take?", "要多久能到？", "询问", 2, 1),
                    tpl("ps_m5b", "Can you send it to my office?", "可以寄到我办公室吗？", "请求", 2, 1),
                ),
            ),
            Move(
                1, "确认并交付",
                listOf(
                    tpl("ps_m6a", "Yes, of course. Here's your receipt.", "当然可以。这是您的收据。", "应答", 1, 1),
                    tpl("ps_m6b", "Please keep this receipt.", "请保留这张收据。", "提醒", 2, 1),
                ),
            ),
            Move(
                0, "致谢收尾",
                listOf(
                    tpl("ps_m7a", "Thank you very much.", "非常感谢。", "致谢", 1, 1),
                    tpl("ps_m7b", "Thanks, that's all.", "谢谢，就这样。", "致谢", 1, 1),
                ),
            ),
        ),
        tips = listOf(
            "寄件 send / post；包裹 parcel；收据 receipt",
            "易碎品 fragile；时效 it takes three days",
            "How long does it take…? 是问时长的固定句式",
        ),
    )

    val all: List<Scene> = listOf(
        airport, restaurant, interview, doctor, hotel, shopping,
        bank, gym, taxi, postOffice,
    )

    fun byId(id: String): Scene? = all.firstOrNull { it.id == id }

    val default: Scene = airport
}