package com.eama.english.engine

/** 模板槽位需要的词形。 */
enum class Inflection { BASE, PLURAL, THIRD, PAST, PARTICIPLE, ING, COMPARATIVE, SUPERLATIVE }

private data class VerbForms(
    val third: String = "",
    val past: String = "",
    val participle: String = "",
    val ing: String = "",
)

/**
 * 词形变化引擎。
 *
 * 词库中动词、名词一律存原形，生成句子时按语法时态/数在此处推导表层形式，
 * 这样模板库不必为每个动词重复维护词形。
 */
object Morphology {

    private val pluralIrregular = mapOf(
        "man" to "men", "woman" to "women", "child" to "children", "person" to "people",
        "foot" to "feet", "tooth" to "teeth", "mouse" to "mice", "goose" to "geese",
        "ox" to "oxen", "sheep" to "sheep", "fish" to "fish", "deer" to "deer",
        "aircraft" to "aircraft", "series" to "series", "info" to "info",
    )

    private val verbs = mapOf(
        "be" to VerbForms("is", "was", "been", "being"),
        "go" to VerbForms("goes", "went", "gone", "going"),
        "have" to VerbForms("has", "had", "had", "having"),
        "do" to VerbForms("does", "did", "done", "doing"),
        "say" to VerbForms("says", "said", "said", "saying"),
        "get" to VerbForms("gets", "got", "got", "getting"),
        "make" to VerbForms("makes", "made", "made", "making"),
        "know" to VerbForms("knows", "knew", "known", "knowing"),
        "think" to VerbForms("thinks", "thought", "thought", "thinking"),
        "take" to VerbForms("takes", "took", "taken", "taking"),
        "come" to VerbForms("comes", "came", "come", "coming"),
        "see" to VerbForms("sees", "saw", "seen", "seeing"),
        "tell" to VerbForms("tells", "told", "told", "telling"),
        "give" to VerbForms("gives", "gave", "given", "giving"),
        "find" to VerbForms("finds", "found", "found", "finding"),
        "think" to VerbForms("thinks", "thought", "thought", "thinking"),
        "become" to VerbForms("becomes", "became", "become", "becoming"),
        "leave" to VerbForms("leaves", "left", "left", "leaving"),
        "feel" to VerbForms("feels", "felt", "felt", "feeling"),
        "put" to VerbForms("puts", "put", "put", "putting"),
        "bring" to VerbForms("brings", "brought", "brought", "bringing"),
        "begin" to VerbForms("begins", "began", "begun", "beginning"),
        "keep" to VerbForms("keeps", "kept", "kept", "keeping"),
        "hold" to VerbForms("holds", "held", "held", "holding"),
        "write" to VerbForms("writes", "wrote", "written", "writing"),
        "stand" to VerbForms("stands", "stood", "stood", "standing"),
        "hear" to VerbForms("hears", "heard", "heard", "hearing"),
        "let" to VerbForms("lets", "let", "let", "letting"),
        "meet" to VerbForms("meets", "met", "met", "meeting"),
        "pay" to VerbForms("pays", "paid", "paid", "paying"),
        "sit" to VerbForms("sits", "sat", "sat", "sitting"),
        "speak" to VerbForms("speaks", "spoke", "spoken", "speaking"),
        "spend" to VerbForms("spends", "spent", "spent", "spending"),
        "sell" to VerbForms("sells", "sold", "sold", "selling"),
        "buy" to VerbForms("buys", "bought", "bought", "buying"),
        "send" to VerbForms("sends", "sent", "sent", "sending"),
        "read" to VerbForms("reads", "read", "read", "reading"),
        "run" to VerbForms("runs", "ran", "run", "running"),
        "eat" to VerbForms("eats", "ate", "eaten", "eating"),
        "drink" to VerbForms("drinks", "drank", "drunk", "drinking"),
        "drive" to VerbForms("drives", "drove", "driven", "driving"),
        "fly" to VerbForms("flies", "flew", "flown", "flying"),
        "forget" to VerbForms("forgets", "forgot", "forgotten", "forgetting"),
        "grow" to VerbForms("grows", "grew", "grown", "growing"),
        "lose" to VerbForms("loses", "lost", "lost", "losing"),
        "wear" to VerbForms("wears", "wore", "worn", "wearing"),
        "catch" to VerbForms("catches", "caught", "caught", "catching"),
        "choose" to VerbForms("chooses", "chose", "chosen", "choosing"),
        "win" to VerbForms("wins", "won", "won", "winning"),
        "wear" to VerbForms("wears", "wore", "worn", "wearing"),
        "teach" to VerbForms("teaches", "taught", "taught", "teaching"),
        "catch" to VerbForms("catches", "caught", "caught", "catching"),
        "build" to VerbForms("builds", "built", "built", "building"),
        "buy" to VerbForms("buys", "bought", "bought", "buying"),
        "bring" to VerbForms("brings", "brought", "brought", "bringing"),
        "understand" to VerbForms("understands", "understood", "understood", "understanding"),
        "forget" to VerbForms("forgets", "forgot", "forgotten", "forgetting"),
        "wake" to VerbForms("wakes", "woke", "woken", "waking"),
        "break" to VerbForms("breaks", "broke", "broken", "breaking"),
        "throw" to VerbForms("throws", "threw", "thrown", "throwing"),
        "swim" to VerbForms("swims", "swam", "swum", "swimming"),
        "sing" to VerbForms("sings", "sang", "sung", "singing"),
        "ride" to VerbForms("rides", "rode", "ridden", "riding"),
        "draw" to VerbForms("draws", "drew", "drawn", "drawing"),
        "freeze" to VerbForms("freezes", "froze", "frozen", "freezing"),
        "hurt" to VerbForms("hurts", "hurt", "hurt", "hurting"),
        "cost" to VerbForms("costs", "cost", "cost", "costing"),
        "cut" to VerbForms("cuts", "cut", "cut", "cutting"),
        "shut" to VerbForms("shuts", "shut", "shut", "shutting"),
        "put" to VerbForms("puts", "put", "put", "putting"),
        "mean" to VerbForms("means", "meant", "meant", "meaning"),
        "feel" to VerbForms("feels", "felt", "felt", "feeling"),
        "send" to VerbForms("sends", "sent", "sent", "sending"),
        "spend" to VerbForms("spends", "spent", "spent", "spending"),
        "sit" to VerbForms("sits", "sat", "sat", "sitting"),
        "win" to VerbForms("wins", "won", "won", "winning"),
        "arrive" to VerbForms("arrives", "arrived", "arrived", "arriving"),
        "check" to VerbForms("checks", "checked", "checked", "checking"),
        "book" to VerbForms("books", "booked", "booked", "booking"),
        "ask" to VerbForms("asks", "asked", "asked", "asking"),
        "call" to VerbForms("calls", "called", "called", "calling"),
        "need" to VerbForms("needs", "needed", "needed", "needing"),
        "help" to VerbForms("helps", "helped", "helped", "helping"),
        "look" to VerbForms("looks", "looked", "looked", "looking"),
        "want" to VerbForms("wants", "wanted", "wanted", "wanting"),
        "work" to VerbForms("works", "worked", "worked", "working"),
        "study" to VerbForms("studies", "studied", "studied", "studying"),
        "try" to VerbForms("tries", "tried", "tried", "trying"),
        "use" to VerbForms("uses", "used", "used", "using"),
        "open" to VerbForms("opens", "opened", "opened", "opening"),
        "wait" to VerbForms("waits", "waited", "waited", "waiting"),
        "order" to VerbForms("orders", "ordered", "ordered", "ordering"),
        "pay" to VerbForms("pays", "paid", "paid", "paying"),
        "pick" to VerbForms("picks", "picked", "picked", "picking"),
        "walk" to VerbForms("walks", "walked", "walked", "walking"),
        "watch" to VerbForms("watches", "watched", "watched", "watching"),
        "stay" to VerbForms("stays", "stayed", "stayed", "staying"),
        "travel" to VerbForms("travels", "travelled", "travelled", "travelling"),
        "pack" to VerbForms("packs", "packed", "packed", "packing"),
        "enjoy" to VerbForms("enjoys", "enjoyed", "enjoyed", "enjoying"),
        "finish" to VerbForms("finishes", "finished", "finished", "finishing"),
        "start" to VerbForms("starts", "started", "started", "starting"),
        "create" to VerbForms("creates", "created", "created", "creating"),
        "move" to VerbForms("moves", "moved", "moved", "moving"),
        "walk" to VerbForms("walks", "walked", "walked", "walking"),
    )

    private val adjIrregular = mapOf(
        "good" to ("better" to "best"),
        "bad" to ("worse" to "worst"),
        "far" to ("farther" to "farthest"),
        "little" to ("less" to "least"),
        "many" to ("more" to "most"),
        "much" to ("more" to "most"),
    )

    private val uncountable = setOf(
        "information", "advice", "luggage", "baggage", "news", "money", "work", "homework",
        "progress", "traffic", "weather", "furniture", "equipment", "food", "help", "time",
    )

    private fun cap(s: String) = s.replaceFirstChar { it.uppercaseChar() }

    /** 按需求推导表层词形。 */
    fun form(base: String, inf: Inflection, sentenceStart: Boolean = false): String {
        val word = base.trim()
        val out = when (inf) {
            Inflection.BASE -> word
            Inflection.PLURAL -> plural(word)
            Inflection.THIRD -> thirdPerson(word)
            Inflection.PAST -> past(word)
            Inflection.PARTICIPLE -> participle(word)
            Inflection.ING -> ing(word)
            Inflection.COMPARATIVE -> comparative(word)
            Inflection.SUPERLATIVE -> superlative(word)
        }
        return if (sentenceStart) cap(out) else out
    }

    fun plural(base: String): String {
        val lower = base.lowercase()
        pluralIrregular[lower]?.let { return matchCase(base, it) }
        if (uncountable.contains(lower)) return base
        return when {
            lower.endsWith("s") || lower.endsWith("x") || lower.endsWith("ch") ||
                lower.endsWith("sh") -> base + "es"
            lower.endsWith("y") && lower.length > 1 && lower[lower.length - 2] !in "aeiou" ->
                base.dropLast(1) + "ies"
            else -> base + "s"
        }
    }

    fun thirdPerson(base: String): String {
        if (base.equals("be", true)) return "is"
        verbs[base.lowercase()]?.third?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        return when {
            lower.endsWith("y") && lower.length > 1 && lower[lower.length - 2] !in "aeiou" ->
                base.dropLast(1) + "ies"
            lower.endsWith("o") -> base + "es"
            lower.endsWith("s") || lower.endsWith("x") || lower.endsWith("ch") ||
                lower.endsWith("sh") -> base + "es"
            else -> base + "s"
        }
    }

    fun past(base: String): String {
        if (base.equals("be", true)) return "was"
        verbs[base.lowercase()]?.past?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        return when {
            lower.endsWith("e") -> base + "d"
            lower.endsWith("y") && lower.length > 1 && lower[lower.length - 2] !in "aeiou" ->
                base.dropLast(1) + "ied"
            else -> base + "ed"
        }
    }

    fun participle(base: String): String {
        if (base.equals("be", true)) return "been"
        verbs[base.lowercase()]?.participle?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        return when {
            lower.endsWith("e") -> base + "d"
            lower.endsWith("y") && lower.length > 1 && lower[lower.length - 2] !in "aeiou" ->
                base.dropLast(1) + "ied"
            else -> base + "ed"
        }
    }

    fun ing(base: String): String {
        if (base.equals("be", true)) return "being"
        verbs[base.lowercase()]?.ing?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        return when {
            lower.endsWith("ie") -> base.dropLast(2) + "ying"
            lower.endsWith("e") && !lower.endsWith("ee") -> base.dropLast(1) + "ing"
            lower.endsWith("y") && lower.length > 1 && lower[lower.length - 2] !in "aeiou" ->
                base.dropLast(1) + "ying"
            else -> base + "ing"
        }
    }

    fun comparative(base: String): String {
        adjIrregular[base.lowercase()]?.first?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        if (doubleFinalConsonant.contains(lower)) return base + base.last() + "er"
        return when {
            // 长形容词用 more，短形容词用 -er；nice→nicer、easy→easier
            lower.length > 6 -> "more $base"
            lower.endsWith("e") -> base.dropLast(1) + "er"
            lower.endsWith("y") && lower[lower.length - 2] !in "aeiou" -> base.dropLast(1) + "ier"
            else -> base + "er"
        }
    }

    fun superlative(base: String): String {
        adjIrregular[base.lowercase()]?.second?.let { return matchCase(base, it) }
        val lower = base.lowercase()
        if (doubleFinalConsonant.contains(lower)) return base + base.last() + "est"
        return when {
            // 长形容词用 most，短形容词用 -est；nice→nicest、easy→easiest
            lower.length > 6 -> "most $base"
            lower.endsWith("e") -> base.dropLast(1) + "est"
            lower.endsWith("y") && lower[lower.length - 2] !in "aeiou" -> base.dropLast(1) + "iest"
            else -> base + "est"
        }
    }

    /** 需要双写末尾辅音的形容词：big→bigger/biggest、hot→hotter/hottest… */
    private val doubleFinalConsonant = setOf("big", "hot", "sad", "wet", "thin", "dry")

    /** be 动词与主语一致：I am / she is / we are … */
    fun beFor(subject: String): String = when (subject.trim().lowercase()) {
        "I" -> "am"
        "he", "she", "it", "this", "that" -> "is"
        else -> "are"
    }

    private fun matchCase(base: String, mapped: String): String =
        if (base.firstOrNull()?.isUpperCase() == true) cap(mapped) else mapped
}