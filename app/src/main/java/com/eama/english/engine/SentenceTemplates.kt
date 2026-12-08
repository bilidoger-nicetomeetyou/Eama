package com.eama.english.engine

import com.eama.english.model.Template

/**
 * 句型模板库。每条模板同时给出英文与中文骨架，槽位用 `{NAME}` 表示，
 * 中文模板不带空格，保证中英渲染结果可逐词对应。
 *
 * 覆盖 A1–B2 常见语法点。写模板时遵守三条约定，生成结果才不会出语法错误：
 * 1. 及物动词槽位（{VERB}/{VERBS}/{VERBP}/{VERBING}/{VERBPP}）后面必须跟宾语；
 *    不及物用 {VINT}，且后面不再加宾语。
 * 2. 需要宾语的句型在名词前显式写出冠词 `the`，可数名词集合用 {CNOUN}/{NOUNS}。
 * 3. 时间状语按位置取槽：动词后用 {TIME}，过去语境用 {TIMEPAST}，
 *    介词后用 {TIMEAT}，for/since 后用 {TIMEDUR}。
 */
object SentenceTemplates {

    private fun t(
        id: String,
        en: String,
        zh: String,
        grammar: String,
        cefr: Int,
        vararg tags: String,
    ) = Template(id, en, zh, grammar, cefr, tags.toSet())

    val all: List<Template> = listOf(
        // ---------------------------------------------------------- 一般现在时
        t("sp_01", "{SUBJ} {BE} {STATEADJ} {TIME}.", "{SUBJ}{TIME}{BE}{STATEADJ}。", "一般现在时", 1),
        t("sp_02", "{SUBJ} {VERBS} the {CNOUN} {TIME}.", "{SUBJ}{TIME}{V}{CNOUN}。", "一般现在时", 1),
        t("sp_03", "{SUBJ} {FREQ} {VERBS} the {CNOUN}.", "{SUBJ}{FREQ}{V}{CNOUN}。", "一般现在时", 1),
        t("sp_04", "{SUBJ} {NEVER} {V3} the {CNOUN}.", "{SUBJ}{NEVER}{V}{CNOUN}。", "一般现在时", 2),
        t("sp_05", "{SUBJ} {VERBS} {PLACE} {TIME}.", "{SUBJ}{TIME}{PLACE}{V}。", "一般现在时", 1),
        t("sp_06", "{SUBJ} {V3I} in {CITY}.", "{SUBJ}在{CITY}{V}。", "一般现在时", 1),
        t("sp_07", "{SUBJ} {V3I} at {ORG} {TIME}.", "{SUBJ}{TIME}在{ORG}{V}。", "一般现在时", 2),
        t("sp_08", "{SUBJ} {LIKE} the {ADJ} {FOOD}.", "{SUBJ}喜欢{ADJ}的{FOOD}。", "一般现在时", 1, "food"),

        // ---------------------------------------------------------- 一般过去时
        t("pa_01", "{SUBJ} {VERBP} {TIMEPAST}.", "{SUBJ}{TIMEPAST}{V}。", "一般过去时", 1),
        t("pa_02", "{SUBJ} {VERBP} the {CNOUN} {TIMEPAST}.", "{SUBJ}{TIMEPAST}{V}{CNOUN}。", "一般过去时", 1),
        t("pa_03", "{SUBJ} {BEPAST} {ADJ} {TIMEPAST}.", "{SUBJ}{TIMEPAST}{BEPAST}{ADJ}。", "一般过去时", 1),
        t("pa_04", "{SUBJ} {BEPAST} {PLACE} {TIMEPAST}.", "{SUBJ}{TIMEPAST}{PLACE}。", "一般过去时", 1),
        t("pa_05", "{SUBJ} {VERBP} {PLACE} {TIMEPAST}.", "{SUBJ}{TIMEPAST}{PLACE}{V}。", "一般过去时", 1),
        t("pa_06", "We {VERBP} {TIMEPAST}.", "我们{TIMEPAST}{V}。", "一般过去时", 1),

        // ---------------------------------------------------------- 现在进行时
        t("pr_01", "{SUBJ} {BE} {VERBING} the {CNOUN} {TIME}.", "{SUBJ}{TIME}{BE}{VERBING}{CNOUN}。", "现在进行时", 1),
        t("pr_02", "{SUBJ} {BE} {VERBING} {PLACE}.", "{SUBJ}{PLACE}{BE}{VERBING}。", "现在进行时", 2),
        t("pr_03", "{PLACE}, {SUBJ} {BE} {VERBING} the {CNOUN}.", "{SUBJ}{PLACE}{BE}{VERBING}{CNOUN}。", "现在进行时", 2),
        t("pr_04", "{SUBJ} {BE} {VERBING} right now.", "{SUBJ}现在正{BE}{VERBING}。", "现在进行时", 1),

        // ---------------------------------------------------------- 现在完成时
        t("pc_01", "I have {VERBPP} the {CNOUN} for {TIMEDUR}.", "我一直{VPP}{CNOUN}，已有{TIMEDUR}了。", "现在完成时", 2),
        t("pc_02", "I have never {VERBPP} the {CNOUN}.", "我从来没{VPP}{CNOUN}。", "现在完成时", 2),
        t("pc_03", "I have {VERBPP} the {CNOUN} since {TIMEAT}.", "我从{TIMEAT}起{VPP}{CNOUN}。", "现在完成时", 3),

        // ---------------------------------------------------------- 一般将来时
        t("fu_01", "{SUBJ} will {VERB} the {CNOUN} {TIME}.", "{SUBJ}{TIME}会{V}{CNOUN}。", "一般将来时", 1),
        t("fu_02", "We are going to {VERB} {PLACE} {TIME}.", "我们{TIME}打算{V}{PLACE}。", "一般将来时", 1),
        t("fu_03", "{SUBJ} {VERBS} to {VERB} the {CNOUN}.", "{SUBJ}想要{V}{CNOUN}。", "一般将来时", 1),
        t("fu_04", "{SUBJ} will {BEBE} {PLACE} {TIME}.", "{SUBJ}{TIME}会{PLACE}{BEBE}。", "一般将来时", 2),

        // ---------------------------------------------------------- 情态动词
        t("md_01", "{SUBJ} can {VERB} the {CNOUN}.", "{SUBJ}能{V}{CNOUN}。", "情态动词 can", 1),
        t("md_02", "{SUBJ} should {VERB} {TIME}.", "{SUBJ}应该{TIME}{V}。", "情态动词 should", 1),
        t("md_03", "{SUBJ} must {VERB} the {CNOUN} {TIME}.", "{SUBJ}{TIME}必须{V}{CNOUN}。", "情态动词 must", 1),
        t("md_04", "May I {VERB} the {CNOUN}?", "我可以{V}{CNOUN}吗？", "情态动词 may", 2),
        t("md_05", "Could I {VERB} the {CNOUN}, please?", "我可以{V}{CNOUN}吗？", "情态动词 could", 2, "service", "shopping", "cafe", "restaurant"),
        t("md_06", "You should {VERB} {PLACE}.", "你应该{V}{PLACE}。", "情态动词 should", 2, "travel", "city"),
        t("md_07", "{SUBJ} would like to {VERB} the {CNOUN}.", "{SUBJ}想要{V}{CNOUN}。", "情态动词 would like", 2, "restaurant", "service", "shopping"),
        t("md_08", "You don't have to {VERB} {TIME}.", "你不必{TIME}{V}。", "情态动词 have to", 2),
        t("md_09", "{SUBJ} may {VERB} the {CNOUN} {TIME}.", "{SUBJ}{TIME}可以{V}{CNOUN}。", "情态动词 may", 2),

        // ---------------------------------------------------------- 比较与最高级
        t("cm_01", "This {NOUN} is {ADJC} than that one.", "这个{NOUN}比那个更{ADJC}。", "比较级", 2),
        t("cm_02", "My {NOUN} is {ADJC} than yours.", "我的{NOUN}比你的更{ADJC}。", "比较级", 2),
        t("cm_03", "This is the {ADJS} {NOUN} in {CITY}.", "这是{CITY}最{ADJS}的{NOUN}。", "最高级", 3),
        t("cm_04", "The {ADJ} {CNOUN} is {ADJC} than the {ADJ2} {CNOUN2}.",
            "{ADJ}的{CNOUN}比{ADJ2}的{CNOUN2}更{ADJC}。", "比较级", 2),

        // ---------------------------------------------------------- There be 与地点
        t("tb_01", "There is some {FOOD} on the menu.", "菜单上有一些{FOOD}。", "There be", 1, "food", "restaurant", "cafe"),
        t("tb_02", "There {BEIS} {CNOUNS} {PLACE}.", "{PLACE}{BEIS}{CNOUNS}。", "There be", 1),
        t("tb_03", "There {BEIS} no {CNOUNS} {PLACE}.", "{PLACE}没有{CNOUNS}。", "There be", 2),
        t("tb_04", "There {BEIT} {PERSON} {PLACE} {TIME}.", "{TIME}{PLACE}{BEIT}{PERSON}。", "There be", 2, "service", "hotel", "bank", "restaurant", "airport"),

        // ---------------------------------------------------------- 被动语态
        t("pv_01", "The {CNOUN} was {VPPPASS} {TIMEPAST}.", "{TIMEPAST}{CNOUN}被{VPP}。", "被动语态", 2),
        t("pv_02", "The {CNOUN} was {VPPPASS} by {PERSON} {TIMEPAST}.", "{TIMEPAST}{CNOUN}被{PERSON}{VPP}。", "被动语态", 3),
        t("pv_03", "This {NOUN} can be {VPPPASS} {PLACE}.", "{PLACE}这个{NOUN}可以被{VPP}。", "被动语态", 3),

        // ---------------------------------------------------------- 疑问句
        t("qu_01", "Where {BEIT} the {CNOUN}?", "{CNOUN}在哪里？", "特殊疑问句", 1),
        t("qu_02", "How much {BEIT} the {CNOUN}?", "{CNOUN}多少钱？", "特殊疑问句", 1, "shopping", "restaurant", "service"),
        t("qu_03", "Why do you {VERB} the {CNOUN} {TIMEPAST}?", "你为什么{TIMEPAST}{V}{CNOUN}？", "特殊疑问句", 1),
        t("qu_04", "Do you {VERB} the {CNOUN} {TIME}?", "你{TIME}{V}{CNOUN}吗？", "一般疑问句", 1),
        t("qu_05", "Can I {VERB} the {CNOUN} {TIME}?", "我{TIME}能{V}{CNOUN}吗？", "一般疑问句", 1, "service", "shopping"),
        t("qu_06", "Do you have {CNOUNS} {PLACE}?", "{PLACE}有{CNOUNS}吗？", "一般疑问句", 2, "hotel", "service", "shopping", "city"),
        t("qu_07", "Who {BEIT} {PERSON}?", "{PERSON}是谁？", "特殊疑问句", 1),

        // ---------------------------------------------------------- 祈使句
        t("im_01", "Please {VERB} the {CNOUN} {TIME}.", "请{TIME}{V}{CNOUN}。", "祈使句", 1),
        t("im_02", "Please don't {VERB} the {CNOUN} {TIME}.", "请不要{TIME}{V}{CNOUN}。", "祈使句", 2),
        t("im_03", "Let me {VERB} the {CNOUN}.", "让我{V}{CNOUN}。", "祈使句", 2),

        // ---------------------------------------------------------- 条件句
        t("cd_01", "If you {VERB} the {CNOUN} {TIME}, {SUBJ} will {BEBE} {STATEADJ}.",
            "如果你{TIME}{V}{CNOUN}，{SUBJ}会{BEBE}{STATEADJ}。", "条件句", 2),
        t("cd_02", "If {SUBJ} {VCOND} the {CNOUN} {TIME}, {SUBJ} will {BEBE} {STATEADJ}.",
            "如果{SUBJ}{TIME}{V}{CNOUN}，{SUBJ}会{BEBE}{STATEADJ}。", "条件句", 2),
        t("cd_03", "If it {BEIT} {WEATHERADJ}, {SUBJ} will {BEBE} {STATEADJ}.",
            "如果天气{WEATHERADJ}，{SUBJ}会{BEBE}{STATEADJ}。", "条件句", 2),

        // ---------------------------------------------------------- 宾语从句
        t("ob_01", "{SUBJ} {VTHINK} {SUBJ} {BE} {STATEADJ}.", "{SUBJ}认为{SUBJ}{BE}{STATEADJ}。", "宾语从句", 2),
        t("ob_02", "I don't know why I {BEPAST} {STATEADJ} {TIMEPAST}.",
            "我不知道自己{TIMEPAST}{BEPAST}{STATEADJ}的原因。", "宾语从句", 3),
        t("ob_03", "{SUBJ} {VHOPE} {SUBJ} can {VERB} the {CNOUN} {TIME}.",
            "{SUBJ}希望{SUBJ}{TIME}能{V}{CNOUN}。", "宾语从句", 2),

        // ---------------------------------------------------------- 常用交际句（无槽位）
        t("so_01", "I'm afraid I can't help you right now.", "恐怕我现在帮不了你。", "交际功能句", 2),
        t("so_02", "Sorry, I didn't catch that.", "抱歉，我没听清。", "交际功能句", 2),
        t("so_03", "How may I help you?", "有什么可以帮您？", "交际功能句", 1, "service"),
        t("so_04", "Would you mind waiting a moment?", "请稍等一下好吗？", "交际功能句", 2, "service", "work"),
        t("so_05", "I'm just looking, thanks.", "我随便看看，谢谢。", "交际功能句", 1, "shopping"),
        t("so_06", "That sounds like a good idea.", "听起来是个好主意。", "交际功能句", 2, "social", "work"),
    )

    /** 按难度分层的语法点清单，供 UI 展示「这一批覆盖了哪些语法」。 */
    fun grammarPoints(level: Int): List<String> =
        all.filter { it.cefr <= level }.map { it.grammar }.distinct()
}