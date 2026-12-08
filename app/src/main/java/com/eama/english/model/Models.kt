package com.eama.english.model

/** 词性。生成引擎按词性 + 难度 + 话题标签筛选候选词。 */
enum class Pos { NOUN, VERB, ADJ, ADV, AUX, PHRASE, TIME, PLACE, PERSON }

/** 一个可被模板抽取的词条。en 一律存原形，词形变化交给 [com.eama.english.engine.Morphology]。 */
data class Word(
    val en: String,
    val pos: Pos,
    val zh: String,
    /** 1=A1 2=A2 3=B1 4=B2 */
    val cefr: Int,
    /** 话题标签，与场景标签匹配时优先被选用 */
    val tags: Set<String>,
)

/** 语法点标签，例如「一般过去时」。 */
data class Template(
    val id: String,
    val en: String,
    val zh: String,
    val grammar: String,
    val cefr: Int,
    val tags: Set<String> = emptySet(),
    /** 0=随意 1=中性 2=正式，用于场景语用选择 */
    val politeness: Int = 1,
)

/** 生词卡。 */
data class Keyword(
    val en: String,
    val zh: String,
    val pos: Pos,
    val cefr: Int,
)

/** 生成的一条例句。 */
data class GeneratedSentence(
    val en: String,
    val zh: String,
    val grammar: String,
    val sceneId: String,
    val sceneZh: String,
    val cefr: Int,
    val keywords: List<Keyword>,
    /** 换一种说法：同义改写 */
    val variants: List<String>,
)

/** 对话中的一个角色。 */
data class Role(val zh: String, val en: String)

/** 剧本中的一个话轮（move）。 */
data class Move(
    /** 说话角色下标 */
    val role: Int,
    /** 交际意图（中文），用于教学展示 */
    val intent: String,
    /** 同义句式，越靠前越优先 */
    val variants: List<Template>,
    /** 可选话轮，生成时按概率跳过 */
    val optional: Boolean = false,
)

/** 一个场景：角色 + 剧本骨架 + 话题词。 */
data class Scene(
    val id: String,
    val zh: String,
    val en: String,
    val emoji: String,
    val cefr: Int,
    /** 0=随意 1=中性 2=正式 */
    val politeness: Int,
    val tags: Set<String>,
    val roles: List<Role>,
    val keyPhrases: List<Template>,
    val moves: List<Move>,
    /** 学习要点 */
    val tips: List<String> = emptyList(),
) {
    val roleCount: Int get() = roles.size
}

data class DialogueTurn(
    val roleIndex: Int,
    val en: String,
    val zh: String,
    /** 交际意图 */
    val intent: String,
    val isKeyPhrase: Boolean,
    val keywords: List<Keyword>,
    /** 是否为用户要扮演的角色 */
    val isMine: Boolean = false,
)

data class Dialogue(
    val sceneId: String,
    val sceneZh: String,
    val sceneEn: String,
    val cefr: Int,
    val roles: List<Role>,
    val turns: List<DialogueTurn>,
    val tips: List<String>,
) {
    val myRoleIndex: Int get() = turns.firstOrNull { it.isMine }?.roleIndex ?: 1
}

/** 填空题：从例句中挖掉关键词并给出干扰项。 */
data class Cloze(
    val before: String,
    val answer: String,
    val after: String,
    val options: List<String>,
    val zhHint: String,
)