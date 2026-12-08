package com.eama.english.engine

import com.eama.english.model.Pos

/**
 * 槽位（slot）定义。模板里出现的 `{NAME}` 会在此登记它需要什么词性、
 * 需要哪种词形，生成引擎据此从 [Lexicon] 中选词。
 *
 * 设计要点：
 * - `closed = true` 表示候选词必须命中 `tagHint`，用于「副词小类 / 场景实物」这类封闭集合，
 *   这是本项目能离线产出通顺英文的关键：词与槽位在语义上强绑定。
 * - 动词槽位区分及物（{VERB}）与不及物（{VINT}），避免造出 “May I park gate?”。
 * - be 动词按语法位置拆成五个槽位，中文渲染时有的省略、有的译作「是」。
 */
data class SlotSpec(
    val name: String,
    val pos: Set<Pos>,
    val inflect: Inflection = Inflection.BASE,
    /** 优先话题标签；closed 时同时充当封闭标签 */
    val tagHint: Set<String> = emptySet(),
    val closed: Boolean = false,
    /** 中文模板里的取值，为空表示中文里省略这个成分 */
    val zhValue: String = "",
    /** true 表示词形要随主语人称变化：he/she/it 后用第三人称单数 */
    val subjectAgree: Boolean = false,
)

/** 人称代词池：中文主语在英语里必须与 be 动词一致，故单独管理。 */
data class Pronoun(val en: String, val zh: String, val tags: Set<String>)

object Slots {

    // ------------------------------------------------------------ 短别名
    // 中文模板里习惯把动词写成 {V}，与英文侧的 {VERB} 共用同一个取值。
    private val alias = mapOf(
        "V" to "VERB", "VS" to "VERBS", "VP" to "VERBP", "ING" to "VERBING", "VPP" to "VERBPP",
        "N" to "NOUN", "NS" to "NOUNS", "CNOUNS" to "NOUNS",
    )

    /** 把别名解析为规范槽位名。 */
    fun canonical(name: String): String = alias[name] ?: name

    /** 别名 → 规范名的反查表，用于把取值同步给中文模板。 */
    val aliasOf: Map<String, String> = alias.entries.associate { (short, full) -> full to short }

    // ------------------------------------------------------------ 名词
    val NOUN = SlotSpec("NOUN", setOf(Pos.NOUN))
    val CNOUN = SlotSpec("CNOUN", setOf(Pos.NOUN), Inflection.BASE, setOf("count"), closed = true)
    /** 与主槽位取值联动、但语义可独立成句的可数名词（避免同句重复）。 */
    val CNOUN2 = SlotSpec("CNOUN2", setOf(Pos.NOUN), Inflection.BASE, setOf("count"), closed = true)
    val NOUNS = SlotSpec("NOUNS", setOf(Pos.NOUN), Inflection.PLURAL, setOf("count"), closed = true)

    // ------------------------------------------------------------ 动词
    val VERB = SlotSpec("VERB", setOf(Pos.VERB), Inflection.BASE, setOf("t"), closed = true)

    /** 条件句里的动词：主语是第三人称单数时自动变位。 */
    val VCOND = SlotSpec("VCOND", setOf(Pos.VERB), Inflection.BASE, setOf("t"), closed = true, subjectAgree = true)

    /**
     * 主语谓语动词（及物）：直接跟在 {SUBJ} 后面当谓语，
     * 主语是 he/she/it 时必须加 -s（He likes…，不能是 He like…）。
     *
     * 与 {VCOND}/{VTHINK}/{VHOPE} 的区别：那三个是「从句里的动词」，
     * 这三个是「句子谓语」。情态动词与不定式后面仍用 {VERB} 基形。
     */
    val V3 = SlotSpec("V3", setOf(Pos.VERB), Inflection.BASE, setOf("t"), closed = true, subjectAgree = true)

    /** [V3] 的不及物版本（{SUBJ} {V3I} in {CITY} → He sleeps in…）。 */
    val V3I = SlotSpec("V3I", setOf(Pos.VERB), Inflection.BASE, setOf("i"), closed = true, subjectAgree = true)

    /**
     * 仅限 like 一词、但要跟主语一致的谓语动词。
     * 模板里直接写死 "like" 会导致 "He like the apple."；
     * 用普通槽位又会把 drive 之类塞进 "{SUBJ} _ the {FOOD}" 里。
     * 折中办法：给 like 打一个专属标签，用封闭槽位锁住词义。
     */
    val LIKE = SlotSpec("LIKE", setOf(Pos.VERB), Inflection.BASE, setOf("likeverb"), closed = true, subjectAgree = true)

    /** 引导宾语从句的心理动词，随主语变位。 */
    val VTHINK = SlotSpec("VTHINK", setOf(Pos.VERB), Inflection.BASE, setOf("vthink"), closed = true, subjectAgree = true)

    val VHOPE = SlotSpec("VHOPE", setOf(Pos.VERB), Inflection.BASE, setOf("vhope"), closed = true, subjectAgree = true)

    /** 适合被动语态的动词。 */
    val VPPPASS = SlotSpec("VPPPASS", setOf(Pos.VERB), Inflection.PARTICIPLE, setOf("passive"), closed = true)
    val VINT = SlotSpec("VINT", setOf(Pos.VERB), Inflection.BASE, setOf("i"), closed = true)
    val VERBS = SlotSpec("VERBS", setOf(Pos.VERB), Inflection.THIRD, setOf("t"), closed = true)
    val VERBP = SlotSpec("VERBP", setOf(Pos.VERB), Inflection.PAST, setOf("t"), closed = true)
    val VERBING = SlotSpec("VERBING", setOf(Pos.VERB), Inflection.ING, setOf("t"), closed = true)
    val VERBPP = SlotSpec("VERBPP", setOf(Pos.VERB), Inflection.PARTICIPLE, setOf("t"), closed = true)

    // ------------------------------------------------------------ 形容词与副词
    val ADJ = SlotSpec("ADJ", setOf(Pos.ADJ))
    val ADJC = SlotSpec("ADJC", setOf(Pos.ADJ), Inflection.COMPARATIVE)
    val ADJS = SlotSpec("ADJS", setOf(Pos.ADJ), Inflection.SUPERLATIVE)

    /** 第二个形容词/比较级，用于「A 比 B 更…」句式，保证两侧不同。 */
    val ADJ2 = SlotSpec("ADJ2", setOf(Pos.ADJ))
    val ADJC2 = SlotSpec("ADJC2", setOf(Pos.ADJ), Inflection.COMPARATIVE)

    /** 可直接作人称表语的形容词。 */
    val STATEADJ = SlotSpec("STATEADJ", setOf(Pos.ADJ), Inflection.BASE, setOf("stateadj"), closed = true)
    val DEGREE = SlotSpec("DEGREE", setOf(Pos.ADV), Inflection.BASE, setOf("degree"), closed = true)
    val FREQ = SlotSpec("FREQ", setOf(Pos.ADV), Inflection.BASE, setOf("freq"), closed = true)
    val NEVER = SlotSpec("NEVER", setOf(Pos.ADV), Inflection.BASE, setOf("freqneg"), closed = true)
    val MANNER = SlotSpec("MANNER", setOf(Pos.ADV), Inflection.BASE, setOf("manner"), closed = true)

    // ------------------------------------------------------------ 时间
    val TIME = SlotSpec("TIME", setOf(Pos.TIME), Inflection.BASE, setOf("time-now"), closed = true)
    val TIMEPAST = SlotSpec("TIMEPAST", setOf(Pos.TIME), Inflection.BASE, setOf("time-past"), closed = true)
    val TIMEDUR = SlotSpec("TIMEDUR", setOf(Pos.TIME), Inflection.BASE, setOf("time-dur"), closed = true)
    val TIMEAT = SlotSpec("TIMEAT", setOf(Pos.TIME), Inflection.BASE, setOf("time-at"), closed = true)

    // ------------------------------------------------------------ 场景实体
    val PLACE = SlotSpec("PLACE", setOf(Pos.PLACE))
    val PERSON = SlotSpec("PERSON", setOf(Pos.PERSON))
    val ROLE = SlotSpec("ROLE", setOf(Pos.PERSON), Inflection.BASE, setOf("role"), closed = true)
    val SUBJ = SlotSpec("SUBJ", setOf(Pos.PERSON))
    val CITY = SlotSpec("CITY", setOf(Pos.NOUN), Inflection.BASE, setOf("city"), closed = true)
    val ORG = SlotSpec("ORG", setOf(Pos.NOUN), Inflection.BASE, setOf("org"), closed = true)
    val FOOD = SlotSpec("FOOD", setOf(Pos.NOUN), Inflection.BASE, setOf("food"), closed = true)
    val MEDICINE = SlotSpec("MEDICINE", setOf(Pos.NOUN), Inflection.BASE, setOf("medicine"), closed = true)
    val SYMPTOM = SlotSpec("SYMPTOM", setOf(Pos.NOUN), Inflection.BASE, setOf("symptom"), closed = true)
    val SERVICE = SlotSpec("SERVICE", setOf(Pos.NOUN), Inflection.BASE, setOf("amenity"), closed = true)
    val LUGGAGE = SlotSpec("LUGGAGE", setOf(Pos.NOUN), Inflection.BASE, setOf("luggage"), closed = true)
    val ITEM = SlotSpec("ITEM", setOf(Pos.NOUN), Inflection.BASE, setOf("item"), closed = true)
    val CITYITEM = SlotSpec("CITYITEM", setOf(Pos.NOUN), Inflection.BASE, setOf("city"), closed = true)
    val SPORTS = SlotSpec("SPORTS", setOf(Pos.NOUN), Inflection.BASE, setOf("sport"), closed = true)
    val WORKITEM = SlotSpec("WORKITEM", setOf(Pos.NOUN), Inflection.BASE, setOf("work"), closed = true)
    val SKILL = SlotSpec("SKILL", setOf(Pos.NOUN), Inflection.BASE, setOf("skill"), closed = true)
    val NAME = SlotSpec("NAME", setOf(Pos.NOUN), Inflection.BASE, setOf("name"), closed = true)
    val NUMBER = SlotSpec("NUMBER", setOf(Pos.NOUN), Inflection.BASE, setOf("number"), closed = true)
    val PRICE = SlotSpec("PRICE", setOf(Pos.NOUN), Inflection.BASE, setOf("price"), closed = true)
    val LIQUID = SlotSpec("LIQUID", setOf(Pos.NOUN), Inflection.BASE, setOf("drink"), closed = true)
    val DISCOUNT = SlotSpec("DISCOUNT", setOf(Pos.NOUN), Inflection.BASE, setOf("discount"), closed = true)
    val WEATHERADJ = SlotSpec("WEATHERADJ", setOf(Pos.ADJ), Inflection.BASE, setOf("weatheradj"), closed = true)

    // ------------------------------------------------------------ be 动词家族
    val BE = SlotSpec("BE", emptySet())                      // am/is/are，中文省略
    val BEIS = SlotSpec("BEIS", emptySet(), zhValue = "是")     // 同位系动词
    val BEBE = SlotSpec("BEBE", emptySet())                    // 情态动词后的 be
    val BEIT = SlotSpec("BEIT", emptySet())                    // 形式主语 it 的 is
    val BEPAST = SlotSpec("BEPAST", emptySet())                // was/were，中文省略

    /** 主语是字面 I 时的系动词：I am… */
    val BEI = SlotSpec("BEI", emptySet())

    /** 需要延迟到主语确定后再求值的槽位。 */
    val BE_SLOTS = setOf("BE", "BEIS", "BEBE", "BEIT", "BEPAST", "BEI")

    val all: List<SlotSpec> = listOf(
        NOUN, CNOUN, CNOUN2, NOUNS,
        VERB, VCOND, VINT, VERBS, VERBP, VERBING, VERBPP, VTHINK, VHOPE, VPPPASS,
        V3, V3I, LIKE,
        ADJ, ADJC, ADJS, ADJ2, ADJC2, STATEADJ, DEGREE, FREQ, NEVER, MANNER,
        TIME, TIMEPAST, TIMEDUR, TIMEAT,
        PLACE, PERSON, ROLE, SUBJ, CITY, ORG,
        FOOD, MEDICINE, SYMPTOM, SERVICE, LUGGAGE, ITEM, CITYITEM, SPORTS, WORKITEM, SKILL,
        NAME, NUMBER, PRICE, LIQUID, DISCOUNT, WEATHERADJ,
        BE, BEIS, BEBE, BEIT, BEPAST, BEI,
    )

    private val byName = all.associateBy { it.name }

    operator fun get(name: String): SlotSpec =
        byName[canonical(name)] ?: error("未登记的槽位：$name")

    val pronouns = listOf(
        Pronoun("I", "我", setOf("general")),
        Pronoun("you", "你", setOf("general")),
        Pronoun("we", "我们", setOf("general", "work", "social", "party", "study")),
        Pronoun("she", "她", setOf("general", "restaurant", "cafe", "health", "hotel")),
        Pronoun("he", "他", setOf("general", "airport", "bank", "work", "gym")),
        Pronoun("they", "他们", setOf("general", "party", "work")),
    )

    val stopWords = setOf(
        "I", "a", "an", "the", "is", "are", "am", "was", "were", "be", "been", "to", "of", "in",
        "on", "at", "for", "and", "or", "but", "so", "my", "your", "his", "her", "their", "our",
        "this", "that", "these", "those", "it", "do", "does", "did", "have", "has", "had", "can",
        "could", "will", "would", "should", "may", "might", "not", "no", "yes", "please", "thanks",
    )
}