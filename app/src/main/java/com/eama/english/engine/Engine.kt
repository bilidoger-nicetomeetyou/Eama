package com.eama.english.engine

import com.eama.english.model.Cloze
import com.eama.english.model.Dialogue
import com.eama.english.model.DialogueTurn
import com.eama.english.model.GeneratedSentence
import com.eama.english.model.Keyword
import com.eama.english.model.Move
import com.eama.english.model.Pos
import com.eama.english.model.Scene
import com.eama.english.model.Template
import com.eama.english.model.Word
import kotlin.random.Random

/** 一次模板渲染的结果。 */
data class Rendered(
    val en: String,
    val zh: String,
    val grammar: String,
    val keywords: List<Keyword>,
    /**
     * 本句实际成立的「动词原形 → 宾语原形」配对。
     * 离线质量校验靠它精确统计搭配正确率——靠正则去猜成品句子里的
     * 宾语会把 "next week"、"at the bus stop" 这类状语误判成宾语。
     */
    val verbObjects: List<Pair<String, String>> = emptyList(),
)

/** 生成参数。 */
data class GenSpec(
    val scene: Scene,
    /** 1=A1 2=A2 3=B1 4=B2 */
    val level: Int,
    val seed: Long,
)

/**
 * 槽位占位符。
 *
 * 必须允许数字：{ADJ2} / {CNOUN2} / {V3} 这类槽位名里含数字。
 * 早先写成 [A-Z]+ 只认纯字母，导致这些槽位**根本不被识别**，
 * 于是原样输出 "{ADJ2}" 到用户界面上，而当时的校验脚本用了同一个
 * 正则、同样看不见它，于是「残留槽位 0」——引擎与测试同时瞎。
 */
private val SLOT_PATTERN = Regex("\\{([A-Z][A-Z0-9]*)\\}")
private const val GENERAL = "general"

/**
 * 离线生成引擎：词库 + 语法模板 + 形态还原 → 例句与情景对话。
 *
 * 全流程不依赖网络，也不依赖大模型：同一个 [GenSpec.seed] 永远得到同一份材料，
 * 点「换一批」只是换一个种子。
 */
class Engine(private val spec: GenSpec) {

    private val random = Random(spec.seed)
    private val scene = spec.scene
    /** 词汇难度上限 = 用户等级 */
    private val maxCefr = spec.level

    /**
     * 句型难度上限比词汇放宽一级：场景剧本里绝大多数句型带场景词，
     * 若严格按等级过滤，A1 用户在「求职面试」这类场景会几乎无话可说。
     */
    private val maxTemplateCefr = (spec.level + 1).coerceAtMost(4)
    /** 整份材料共享的「已用词」集合，用于降低重复率 */
    private val sessionUsed = mutableSetOf<String>()

    /**
     * 是否按动宾搭配表收窄宾语。
     * 离线校验用它测「关掉约束」的基线：搭配表本身仍然有效，
     * 所以两种配置可以用同一批动词、同一分母来对比。
     */
    internal var applyCollocation: Boolean = true

    // ------------------------------------------------------------------ 槽位填充

    private fun candidatesFor(slot: SlotSpec, verbBase: String? = null): List<Word> {
        if (slot.pos.isEmpty()) return emptyList()
        var byClass = Lexicon.words.filter { w ->
            w.pos in slot.pos && (!slot.closed || w.tags.any { it in slot.tagHint })
        }
        if (applyCollocation && verbBase != null) byClass = narrow(byClass, verbBase)
        val withinLevel = byClass.filter { it.cefr <= maxCefr }
        // 封闭语义类在低等级下可能被难度过滤空，回退到全量保证槽位永远填得上
        return withinLevel.ifEmpty { byClass }
    }

    /**
     * 按动词的搭配表收窄宾语候选。
     *
     * 优先级：逐项搭配表（具体词）> 语义类表（标签）> 不限制。
     * 任何一级收窄到空都退回上一级——宁可偶尔不讲究，也不能造不出句子。
     */
    private fun narrow(pool: List<Word>, verbBase: String): List<Word> {
        Collocation.allowedNouns(verbBase)?.let { exact ->
            val hit = pool.filter { it.en.lowercase() in exact }
            if (hit.isNotEmpty()) return hit
        }
        Collocation.allowedObjectTags(verbBase)?.let { tags ->
            val hit = pool.filter { w -> w.tags.any { it in tags } }
            if (hit.isNotEmpty()) return hit
        }
        return pool
    }

    private fun score(word: Word, slot: SlotSpec): Int {
        var s = 0
        val tags = word.tags
        if (tags.any { it != GENERAL && it in scene.tags }) s += 4
        if (tags.any { it in slot.tagHint }) s += 2
        // 难度贴近用户等级的词更「刚好」
        if (word.cefr == maxCefr) s += 2
        else if (word.cefr == maxCefr - 1) s += 1
        // 已经被本次材料用过的降权
        if (word.en in sessionUsed) s -= 6
        return s
    }

    private fun pickWord(slot: SlotSpec, sentenceUsed: Set<String>, verbBase: String? = null): Word? {
        val pool = candidatesFor(slot, verbBase)
        if (pool.isEmpty()) return null
        val scored = pool.map { it to score(it, slot) }
            .sortedByDescending { it.second }
            .take(12)
        // 同分随机，保证每次生成结果不同
        val best = scored.filter { it.second >= scored.first().second - 1 }
        var word = best[random.nextInt(best.size)].first
        if (word.en in sentenceUsed) {
            // 同句内尽量不重复；若候选全部用过则接受重复
            val unused = pool.filter { it.en !in sentenceUsed }
            if (unused.isNotEmpty()) {
                val bestUnused = unused.map { it to score(it, slot) }
                    .sortedByDescending { it.second }
                    .take(8)
                val top = bestUnused.filter { it.second >= bestUnused.first().second - 1 }
                word = top[random.nextInt(top.size)].first
            }
        }
        return word
    }

    private fun isThirdPerson(subject: String?): Boolean =
        subject != null && subject in setOf("he", "she", "it")

    /** 动词槽位：需要排在名词之前求解，以便反向约束宾语。 */
    private fun isVerbSlot(name: String): Boolean =
        Slots[name].pos == setOf(Pos.VERB)

    /** 普通宾语槽位：只有这些槽位需要接受动词的搭配约束。 */
    private fun isObjectSlot(name: String): Boolean = name in OBJECT_SLOTS

    private val OBJECT_SLOTS = setOf("CNOUN", "CNOUN2", "NOUNS", "NOUN")

    private fun pickPronoun(sentenceUsed: Set<String>): Pronoun {
        val scored = Slots.pronouns.map { p ->
            var s = 0
            if (p.tags.any { it in scene.tags }) s += 5
            if (p.en in sentenceUsed) s -= 8
            s + random.nextInt(2)
        }
        val best = scored.max()
        return Slots.pronouns[scored.indexOf(best)]
    }

    /** 渲染一个模板：填槽 → 形态还原 → 中英对齐。 */
    fun render(tpl: Template): Rendered {
        val names = SLOT_PATTERN.findAll(tpl.en).map { Slots.canonical(it.groupValues[1]) }.toSet()
        val sentenceUsed = mutableSetOf<String>()
        val enValues = mutableMapOf<String, String>()
        val zhValues = mutableMapOf<String, String>()
        val keywords = mutableListOf<Keyword>()
        val filled = mutableSetOf<String>()

        // 主语要先于 be 动词求解
        val order = listOf("SUBJ") + names.filter { it != "SUBJ" }

        // 动词必须先于名词求解：动词定下来之后，它允许的宾语才能拿去收窄名词。
        // 否则 "drive the holiday" 这类乱配无法避免。
        val rest = names.filter { it != "SUBJ" }
        val (verbNames, otherNames) = rest.partition { isVerbSlot(it) }
        // 只有模板真的写了 {SUBJ} 才填主语。
        // 之前无条件把 SUBJ 排在最前，导致 "There {BEIS} {CNOUNS} …" 这种
        // 没有主语的模板也随机选了个代词，BEIS 随后按这个幽灵主语决定 is/are，
        // 于是造出 "There is maps at the station."。
        val fillOrder: List<String> =
            (if (Slots.SUBJ.name in names) listOf(Slots.SUBJ.name) else emptyList<String>()) +
                verbNames + otherNames

        /** 实际用到的「动词 → 宾语」配对，供离线校验统计。 */
        val verbObjects = mutableListOf<Pair<String, String>>()
        var verbBase: String? = null

        for (name in fillOrder) {
            if (name in Slots.BE_SLOTS) continue
            // 同一模板里同名槽位只填一次，保证前后指代一致（I think I am…）
            if (!filled.add(name)) continue
            val slot = Slots[name]
            if (slot == Slots.SUBJ) {
                val p = pickPronoun(sentenceUsed)
                sentenceUsed += p.en
                enValues["SUBJ"] = p.en
                zhValues["SUBJ"] = p.zh
            } else {
                // 只有普通宾语槽位需要受动词约束；场景专有槽位本身已封闭
                val verbForObject = if (isObjectSlot(name)) verbBase else null
                val word = pickWord(slot, sentenceUsed, verbForObject) ?: continue
                sentenceUsed += word.en
                val inflect = if (slot.subjectAgree && isThirdPerson(enValues["SUBJ"]))
                    Inflection.THIRD else slot.inflect
                enValues[name] = Morphology.form(word.en, inflect)
                zhValues[name] = word.zh
                keywords += Keyword(enValues[name]!!, word.zh, word.pos, word.cefr)
                // 动词选定后记录原形，后续宾语槽位据此收窄。
                // 无论该动词是否受限都记录：离线校验要用同一批动词
                // 对比「开约束 / 关约束」两种配置，分母必须一致。
                if (slot.pos.contains(Pos.VERB)) verbBase = word.en
                // 记录本句的「动词 → 宾语」配对，供离线校验精确统计
                if (isObjectSlot(name) && verbBase != null) {
                    verbObjects += verbBase!! to word.en
                }
            }
        }

        // be 动词家族：按主语和语法位置定形态
        val subject = enValues["SUBJ"] ?: "they"
        for (name in Slots.BE_SLOTS) {
            if (name !in names) continue
            val spec = Slots[name]
            enValues[name] = when (name) {
                "BE" -> Morphology.beFor(subject)
                "BEIS" -> if (subject == "I" || subject == "he" || subject == "she") "is" else "are"
                "BEPAST" -> if (subject == "I" || subject == "he" || subject == "she" || subject == "it") "was" else "were"
                "BEI" -> "am"
                "BEBE" -> "be"
                "BEIT" -> "is"
                else -> error("未知 be 槽位 $name")
            }
            zhValues[name] = spec.zhValue
        }

        // 中文模板统一用 {V} / {VPP} 指代动词，无论英文侧选的是哪个变体
        for (name in listOf("VERB", "VINT", "VCOND", "VERBS", "VERBP", "VERBING",
            "VTHINK", "VHOPE", "V3", "V3I", "LIKE")) {
            val v = enValues[name] ?: continue
            enValues.getOrPut("V") { Morphology.form(v, Inflection.BASE) }
            zhValues.getOrPut("V") { zhValues[name] ?: "" }
        }
        listOf("VERBPP", "VPPPASS").forEach { name ->
            val v = enValues[name] ?: return@forEach
            enValues.getOrPut("VPP") { v }
            zhValues.getOrPut("VPP") { zhValues[name] ?: "" }
        }

        // 同步别名取值，让中文模板里的 {VS}/{VP}/{VPP} 简写可用
        for ((canonical, short) in Slots.aliasOf) {
            val v = enValues[canonical] ?: continue
            enValues.getOrPut(short) { v }
            zhValues.getOrPut(short) { zhValues[canonical] ?: "" }
        }

        val en = fill(tpl.en, enValues)
        val zh = fill(tpl.zh, zhValues)
        keywords.forEach { sessionUsed += it.en }

        return Rendered(
            en = en,
            zh = zh,
            grammar = tpl.grammar,
            keywords = keywords.distinctBy { it.en },
            verbObjects = verbObjects,
        )
    }

    /** 模板填充，并处理句首大写。 */
    private fun fill(template: String, values: Map<String, String>): String =
        SLOT_PATTERN.replace(template) { m ->
            val name = m.groupValues[1]
            val raw = values[name] ?: return@replace m.value
            val prefix = template.substring(0, m.range.first).trimEnd()
            val atSentenceStart = prefix.isEmpty() || prefix.last() in ".!?"
            if (atSentenceStart && prefix.isEmpty()) raw.replaceFirstChar { it.uppercaseChar() } else raw
        }

    // ------------------------------------------------------------------ 例句生成

    /**
     * 生成一组例句：先按语法点挑模板（保证覆盖面），再渲染。
     */
    fun sentences(count: Int): List<GeneratedSentence> {
        val pool = SentenceTemplates.all.filter { t ->
            t.cefr <= maxTemplateCefr && (t.tags.isEmpty() || t.tags.any { it in scene.tags })
        }
        if (pool.isEmpty()) return emptyList()

        // 先按语法点分组，保证同一批里句型不重复
        val byGrammar = pool.groupBy { it.grammar }.toMutableMap()
        val order = byGrammar.keys.shuffled(random).toMutableList()
        val picked = mutableListOf<Template>()

        var guard = 0
        while (picked.size < count && guard < count * 12) {
            guard++
            if (order.isEmpty()) {
                order += byGrammar.keys.filter { key -> pool.any { it.grammar == key } }
                    .filter { key -> byGrammar[key]?.any { t -> picked.none { p -> p.id == t.id } } == true }
                    .shuffled(random)
            }
            val key = order.removeFirstOrNull() ?: break
            val candidates = byGrammar[key].orEmpty().filter { t -> picked.none { it.id == t.id } }
            if (candidates.isEmpty()) continue
            picked += weightedPick(candidates, politeness = 1)
        }

        return picked.map { tpl ->
            val r = render(tpl)
            GeneratedSentence(
                en = r.en,
                zh = r.zh,
                grammar = r.grammar,
                sceneId = scene.id,
                sceneZh = scene.zh,
                cefr = maxCefr,
                keywords = r.keywords,
                variants = variantsOf(r.grammar, picked.map { it.id }.toSet(), 2),
            )
        }
    }

    /** 为一句例句找同语法点的另一种说法。 */
    private fun variantsOf(grammar: String, excludeIds: Set<String>, limit: Int): List<String> {
        val same = SentenceTemplates.all.filter {
            it.grammar == grammar && it.cefr <= maxTemplateCefr && it.id !in excludeIds
        }
        return same.shuffled(random).take(limit).map { render(it).en }
    }

    // ------------------------------------------------------------------ 对话生成

    /**
     * 按场景剧本生成对话，并按语用规则插入附和、确认等话轮。
     */
    fun dialogue(myRole: Int): Dialogue {
        val turns = mutableListOf<DialogueTurn>()
        val usedIds = mutableSetOf<String>()

        scene.moves.forEachIndexed { index, move ->
            val usable = move.variants.filter { it.cefr <= maxTemplateCefr }
            if (usable.isEmpty()) return@forEachIndexed
            if (move.optional && random.nextFloat() < 0.4f) return@forEachIndexed

            val candidates = usable.filter { it.id !in usedIds }.ifEmpty { usable }
            val tpl = weightedPick(candidates, scene.politeness)
            usedIds += tpl.id
            turns += turnOf(move, tpl, myRole)

            // 语用插话：附和 / 追问 / 确认，让对话更自然
            val next = scene.moves.getOrNull(index + 1)
            if (next != null && next.role != move.role && random.nextFloat() < 0.34f) {
                Reactions.pool(scene.politeness).let { pool ->
                    val line = pool[random.nextInt(pool.size)]
                    turns += DialogueTurn(
                        roleIndex = next.role,
                        en = line.en,
                        zh = line.zh,
                        intent = line.intent,
                        isKeyPhrase = false,
                        keywords = emptyList(),
                        isMine = next.role == myRole,
                    )
                }
            }
        }

        return Dialogue(
            sceneId = scene.id,
            sceneZh = scene.zh,
            sceneEn = scene.en,
            cefr = maxCefr,
            roles = scene.roles,
            turns = turns,
            tips = scene.tips,
        )
    }

    private fun turnOf(move: Move, tpl: Template, myRole: Int): DialogueTurn {
        val r = render(tpl)
        return DialogueTurn(
            roleIndex = move.role,
            en = r.en,
            zh = r.zh,
            intent = move.intent,
            isKeyPhrase = tpl.tags.contains("key"),
            keywords = r.keywords,
            isMine = move.role == myRole,
        )
    }

    /** 模板选择：正式度越贴近场景越优先，同时保留随机性。 */
    private fun weightedPick(candidates: List<Template>, politeness: Int): Template {
        val weights = candidates.map { t ->
            val dist = kotlin.math.abs(t.politeness - politeness)
            (4 - dist).coerceAtLeast(1)
        }
        val total = weights.sum()
        var r = random.nextInt(total)
        candidates.forEachIndexed { i, t ->
            r -= weights[i]
            if (r < 0) return t
        }
        return candidates.last()
    }

    // ------------------------------------------------------------------ 填空题

    /** 从例句挖掉一个实义词，四个选项一正确三干扰。 */
    fun cloze(sentence: GeneratedSentence): Cloze? {
        val candidates = sentence.keywords.filter { it.en.length >= 4 && sentence.en.contains(it.en) }
        if (candidates.isEmpty()) return null
        val target = candidates[random.nextInt(candidates.size)]

        val index = sentence.en.indexOf(target.en)
        val before = sentence.en.substring(0, index)
        val after = sentence.en.substring(index + target.en.length)

        val distractors = Lexicon.words
            .filter { it.pos == target.pos && it.en != target.en && it.cefr <= maxCefr + 1 }
            .sortedByDescending { if (it.cefr == target.cefr) 1 else 0 }
            .take(40)
            .shuffled(random)
            .map { Morphology.form(it.en, if (target.en.endsWith("s")) Inflection.THIRD else Inflection.BASE) }
            .distinct()
            .filter { it != target.en }
            .take(3)

        val options = (distractors + target.en).shuffled(random)
        return Cloze(
            before = before,
            answer = target.en,
            after = after,
            options = options,
            zhHint = sentence.zh,
        )
    }

    companion object {
        /** 稳定地由场景与种子组合出随机种子，方便「每日固定材料」。 */
        fun seedOf(sceneId: String, level: Int, nonce: Long): Long =
            (sceneId.hashCode().toLong() * 31L + level * 131L + nonce * 7919L)
    }
}

/** 对话中的附和/追问句库，按场景正式度分层。 */
object Reactions {
    data class Line(val en: String, val zh: String, val intent: String)

    private val casual = listOf(
        Line("Really?", "真的吗？", "表示惊讶"),
        Line("That sounds fun.", "听起来很有趣。", "表达兴趣"),
        Line("I see.", "我明白了。", "表示理解"),
        Line("Sure.", "当然。", "表示赞同"),
        Line("How about you?", "你呢？", "把话题抛回对方"),
        Line("Wow, nice!", "哇，不错！", "称赞"),
    )

    private val neutral = listOf(
        Line("I see, thank you.", "明白了，谢谢。", "确认信息"),
        Line("Could you say that again?", "可以再说一遍吗？", "请求重复"),
        Line("Of course.", "当然可以。", "表示同意"),
        Line("That sounds reasonable.", "听起来合情合理。", "评价对方提议"),
        Line("Let me check.", "我确认一下。", "缓冲 + 核实"),
        Line("Thanks for letting me know.", "谢谢你告诉我。", "礼貌致谢"),
    )

    private val formal = listOf(
        Line("Thank you for your patience.", "感谢您的耐心。", "安抚对方"),
        Line("If I understand correctly, ...", "如果我理解正确的话，……", "确认信息"),
        Line("I'm afraid that isn't possible.", "恐怕这恐怕不行。", "委婉拒绝"),
        Line("Would you mind waiting a moment?", "您能稍等一下吗？", "请求等待"),
        Line("Thank you for calling.", "感谢您的来电。", "电话开场"),
        Line("Have a good day.", "祝您有美好的一天。", "礼貌结束"),
    )

    fun pool(politeness: Int): List<Line> = when (politeness) {
        0 -> casual
        2 -> formal
        else -> neutral
    }
}