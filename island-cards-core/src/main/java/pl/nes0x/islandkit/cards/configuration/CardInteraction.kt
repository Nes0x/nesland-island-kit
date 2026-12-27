package pl.nes0x.islandkit.cards.configuration

/**
 * Shared vocabulary for card events, actions and filters.
 *
 * This file is additive: legacy [Gesture], [Gestures] and action token strings stay valid so that
 * existing TaskerIslandIntegration profiles and Essentials hosts keep working. Nesland uses this
 * model as the single source of truth for execution, filters and the action sequence editor.
 */

/** Persisted ids are explicit. Unknown input has no kind, including in destructive commands. */
enum class CardKind(val wire: String, val liveLimit: Int) {
    ITEM(CardKinds.ITEM, 6),
    BRIEF(CardKinds.BRIEF, 4),
    ATTACH(CardKinds.ATTACH, 1),
    OPTION(CardKinds.OPTION, 12),
    ;

    companion object {
        private val byWire = entries.associateBy { it.wire }
        fun fromWire(value: String?): CardKind? = byWire[value]
    }
}

/** Source-compatible string constants for JSON, bundle keys and existing SDK clients. */
object CardKinds {
    const val ITEM = "item"
    const val BRIEF = "brief"
    const val ATTACH = "attach"
    const val OPTION = "option"

    val views: Set<String> = setOf(ITEM, BRIEF, ATTACH)
    val all: Set<String> = CardKind.entries.mapTo(linkedSetOf()) { it.wire }
}

enum class CardEventCategory { GESTURE, LIFECYCLE }

/**
 * Every event a saved card can report. [wire] is the stable value used by automation apps,
 * persisted event filters and callback payloads. [field] is the builder/configuration field that
 * configures what happens for the event, or null when the event is raised by a control (button,
 * switch) rather than a configurable field. [kinds] lists only the entry kinds that can emit it.
 */
enum class CardEvent(
    val wire: String,
    val field: String?,
    val kinds: Set<String>,
    val category: CardEventCategory,
    val supportsId: Boolean = false,
) {
    ANY("", null, CardKinds.all, CardEventCategory.GESTURE),
    TAP("tap", "tap", setOf(CardKinds.ITEM, CardKinds.BRIEF), CardEventCategory.GESTURE),
    CARD_TAP("card_tap", "card_tap", setOf(CardKinds.BRIEF), CardEventCategory.GESTURE),
    LONG_PRESS("long", "long_press", setOf(CardKinds.ITEM), CardEventCategory.GESTURE),
    BACKGROUND_TAP("expanded_tap", "expanded_tap", CardKinds.views, CardEventCategory.GESTURE),
    BUTTON("button", null, CardKinds.views, CardEventCategory.GESTURE, supportsId = true),
    PAGE("page", "on_page", CardKinds.views, CardEventCategory.GESTURE),
    INPUT("input", "input_action", CardKinds.views, CardEventCategory.GESTURE, supportsId = true),
    OPTION("option", null, setOf(CardKinds.OPTION), CardEventCategory.GESTURE, supportsId = true),
    OPEN("open", "on_open", setOf(CardKinds.ITEM), CardEventCategory.LIFECYCLE),
    SHOWN("shown", "on_shown", CardKinds.views, CardEventCategory.LIFECYCLE),
    HIDDEN("hidden", "on_hidden", CardKinds.views, CardEventCategory.LIFECYCLE),
    DISMISS("dismiss", "on_dismiss", setOf(CardKinds.ITEM), CardEventCategory.LIFECYCLE),
    TIMEOUT("timeout", "on_timeout", setOf(CardKinds.ITEM), CardEventCategory.LIFECYCLE),
    EXPIRE("expire", "on_expire", CardKinds.all, CardEventCategory.LIFECYCLE),
    ;

    companion object {
        fun fromWire(wire: String): CardEvent? = entries.firstOrNull { it.wire == wire }
    }
}

/** Optional event filters. Empty fields match everything. */
data class CardEventFilter(
    val event: String = "",
    val kind: String = "",
    val key: String = "",
    val identifier: String = "",
) {
    val isEmpty: Boolean get() = event.isBlank() && kind.isBlank() && key.isBlank() && identifier.isBlank()

    /** Fields that cannot apply to the selected event are cleared, never silently kept. */
    fun normalized(): CardEventFilter {
        val selected = CardEvent.fromWire(event)
        val kinds = selected?.kinds ?: CardKinds.all
        val keepKind = kind.takeIf { it.isNotBlank() && (selected == null || it in kinds) }.orEmpty()
        val keepIdentifier = identifier.takeIf { selected == null || selected == CardEvent.ANY || selected.supportsId }.orEmpty()
        return copy(kind = keepKind, identifier = keepIdentifier)
    }

    fun matches(actualKind: String, actualKey: String, gesture: String, actualIdentifier: String): Boolean {
        if (event.isNotBlank() && event != gesture) return false
        if (kind.isNotBlank() && kind != actualKind) return false
        if (key.isNotBlank() && key != actualKey) return false
        if (identifier.isNotBlank() && identifier != actualIdentifier) return false
        return true
    }
}

/** Actions a gesture or lifecycle event can run, in execution order. */
enum class CardActionKind(val token: String) {
    CALLBACK("callback"),
    COLLAPSE("collapse"),
    EXPAND("expand"),
    EXPAND_TARGET("expand:"),
    PEEK("peek"),
    KEEP_ALIVE("keep_alive"),
    REMOVE("remove"),
    CLEAR("clear"),
    OPEN_APP("open_app"),
    IGNORE("ignore"),
    DEFAULT("default"),
    ;

    companion object {
        private val byToken = entries.associateBy { it.token } + mapOf(
            "tasker" to CALLBACK, "none" to IGNORE, "dismiss" to COLLAPSE, "open" to OPEN_APP,
        )
        fun fromToken(value: String): CardActionKind? = byToken[value]
    }

    val closesView: Boolean
        get() = when (this) {
            COLLAPSE, EXPAND, EXPAND_TARGET, OPEN_APP, REMOVE, CLEAR -> true
            else -> false
        }
}

data class CardActionStep(val kind: CardActionKind, val value: String = "") {
    /** Canonical token stored in the configuration and passed to automation apps. */
    val token: String
        get() = when (kind) {
            CardActionKind.EXPAND_TARGET -> kind.token + value
            else -> kind.token
        }
}

/**
 * Result of translating a configured action list into concrete steps for one gesture.
 * [consume] means the Island must not run its built-in reaction. [hostDefault] means the gesture
 * keeps the built-in reaction (expand an item, open a Brief page).
 */
data class CardGesturePlan(
    val steps: List<CardActionStep>,
    val consume: Boolean,
    val hostDefault: Boolean,
    val openPageAfterTap: Boolean = false,
) {
    val swallow: Boolean get() = consume && steps.none { it.kind != CardActionKind.IGNORE }
}

object CardGesture {
    /** Actions offered for a field, without legacy aliases such as "dismiss". */
    val selectableTokens: List<String> = listOf(
        CardActionKind.CALLBACK, CardActionKind.COLLAPSE, CardActionKind.IGNORE, CardActionKind.DEFAULT,
        CardActionKind.EXPAND, CardActionKind.PEEK, CardActionKind.KEEP_ALIVE, CardActionKind.REMOVE,
        CardActionKind.CLEAR, CardActionKind.OPEN_APP,
    ).map { it.token }

    /**
     * Splits an action list and canonicalizes legacy aliases:
     * `tasker` -> callback, `none` -> ignore, `dismiss` -> collapse. `open`/`open_app` become a
     * callback when opening apps is not allowed. Unknown tokens are dropped.
     */
    fun steps(actions: String, allowOpen: Boolean): List<CardActionStep> {
        val result = ArrayList<CardActionStep>()
        actions.split("+", ",").forEach { rawPart ->
            val part = rawPart.trim()
            if (part.isEmpty()) return@forEach
            val name = part.substringBefore(':')
            val value = part.substringAfter(':', "")
            val kind = CardActionKind.fromToken(name.lowercase()) ?: return@forEach
            val step = when {
                kind == CardActionKind.EXPAND && value.isNotBlank() -> CardActionStep(CardActionKind.EXPAND_TARGET, value)
                kind == CardActionKind.OPEN_APP && !allowOpen -> CardActionStep(CardActionKind.CALLBACK)
                else -> CardActionStep(kind)
            }
            if (step !in result) result += step
        }
        return result
    }

    /** Formats steps back to the stored string. Variables and unknown tokens are preserved by callers. */
    fun format(steps: List<CardActionStep>): String = steps.joinToString("+") { it.token }

    /**
     * Plans one gesture for [kind]. A null [actions] means the field is absent, so the Island default
     * handles the gesture. An explicitly configured empty or `ignore` list swallows the gesture.
     * A Brief card tap that sends an event without a closing step still opens its page afterwards.
     */
    fun plan(
        kind: String,
        gesture: String,
        actions: String?,
        allowOpen: Boolean,
        expandable: Boolean = false,
        cardTapConfigured: Boolean = false,
    ): CardGesturePlan {
        val briefTap = kind == CardKinds.BRIEF && gesture == CardEvent.TAP.wire && !cardTapConfigured
        if (actions == null) {
            return CardGesturePlan(emptyList(), consume = false, hostDefault = true, openPageAfterTap = briefTap)
        }
        val steps = steps(actions, allowOpen)
        if (steps.isEmpty() || steps.all { it.kind == CardActionKind.IGNORE }) {
            return CardGesturePlan(steps, consume = true, hostDefault = false)
        }
        if (steps.size == 1 && steps[0].kind == CardActionKind.DEFAULT) {
            // Expanded background taps always collapse natively; "default" must not fire onOpen.
            val swallow = gesture == CardEvent.BACKGROUND_TAP.wire
            val opensPage = briefTap && !swallow
            return CardGesturePlan(emptyList(), consume = swallow, hostDefault = !swallow, openPageAfterTap = opensPage)
        }
        val opensPage = briefTap &&
            steps.none { it.kind.closesView }
        return CardGesturePlan(
            steps.filter { it.kind != CardActionKind.DEFAULT && it.kind != CardActionKind.IGNORE },
            consume = true,
            hostDefault = false,
            openPageAfterTap = opensPage,
        )
    }
}
