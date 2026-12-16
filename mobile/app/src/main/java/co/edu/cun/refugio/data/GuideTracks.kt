package co.edu.cun.refugio.data

/*
 * Pistas de movimiento de cada guía, tomadas de los @keyframes de los SVG de web/img/guides.
 * Los nombres de las partes son las clases del SVG ("resp-upper/resp-chest" = .resp-chest dentro de .resp-upper).
 */

private fun at(fraction: Float, pose: Pose) = Keyframe(fraction, pose)

/** Mismo valor en varias fracciones del ciclo (los "0%, 10%, 90%, 100%" del CSS). */
private fun hold(pose: Pose, vararg fractions: Float) = fractions.map { at(it, pose) }

private val REST = Pose()

/** Ida y vuelta: reposo al principio y al final, [peak] a mitad del ciclo. */
private fun pulse(part: String, periodMs: Int, peak: Pose, delayMs: Int = 0) =
    Track(part, periodMs, listOf(at(0f, REST), at(0.5f, peak), at(1f, REST)), delayMs)

/** Destellos que se encienden y apagan cada 4 s; el ".b" va desfasado 2 s. */
private fun sparks(prefix: String): List<Track> {
    val twinkle = listOf(at(0f, Pose(alpha = 0.35f)), at(0.5f, REST), at(1f, Pose(alpha = 0.35f)))
    return listOf(Track(prefix, 4000, twinkle), Track("$prefix.b", 4000, twinkle, delayMs = 2000))
}

private fun hidden(part: String) = Track(part, 1000, listOf(at(0f, Pose(alpha = 0f))))

private fun flicker(part: String) = pulse(part, 1600, Pose(scaleX = 0.85f, scaleY = 1.15f))

/** Opacidad 0 → 1 → 0 con las fracciones del CSS: apagado hasta [onStart], encendido de [onFull] a [offStart]. */
private fun showBetween(part: String, periodMs: Int, onStart: Float, onFull: Float, offStart: Float, offEnd: Float) =
    Track(
        part,
        periodMs,
        hold(Pose(alpha = 0f), 0f, onStart) + hold(REST, onFull, offStart) + hold(Pose(alpha = 0f), offEnd, 1f),
    )

private val RESPIRACION = sparks("resp-spark") + listOf(
    flicker("resp-flame"),
    pulse("resp-upper", 8000, Pose(translateY = -3f)),
    pulse("resp-upper/resp-chest", 8000, Pose(scaleX = 1.04f, scaleY = 1.03f)),
) + listOf("resp-in", "resp-out", "resp-hold", "resp-expand").map { hidden("resp-cue.$it") }

private val ABD_IN = hold(REST, 0f, 0.38f) + hold(Pose(alpha = 0f), 0.42f, 1f)
private val ABD_OUT = hold(Pose(alpha = 0f), 0f, 0.4f) + hold(REST, 0.44f, 0.96f) + at(1f, Pose(alpha = 0f))

private val ABDOMINAL = sparks("abd-spark") + listOf(
    Track("abd-belly", 10_000, listOf(at(0f, REST), at(0.4f, Pose(scaleY = 1.3f)), at(1f, REST))),
    Track("abd-hand", 10_000, listOf(at(0f, REST), at(0.4f, Pose(translateY = -10f)), at(1f, REST))),
    Track("abd-cue.abd-in", 10_000, ABD_IN),
    Track("abd-cue.abd-up", 10_000, ABD_IN),
    Track("abd-cue.abd-out", 10_000, ABD_OUT),
    Track("abd-cue.abd-down", 10_000, ABD_OUT),
    hidden("abd-cue.abd-hold"),
)

private val CUELLO = sparks("spark") + listOf(
    Track(
        "head",
        10_000,
        hold(REST, 0f, 0.1f) + hold(Pose(rotation = -18f), 0.22f, 0.4f) + hold(REST, 0.5f, 0.6f) +
            hold(Pose(rotation = 18f), 0.72f, 0.9f) + at(1f, REST),
    ),
    showBetween("hint-right", 10_000, 0.12f, 0.2f, 0.38f, 0.44f),
    showBetween("hint-left", 10_000, 0.62f, 0.7f, 0.88f, 0.94f),
)

private val HOMBROS = sparks("spark") + listOf(
    Track(
        "still/shrug",
        5000,
        listOf(
            at(0f, REST),
            at(0.3f, Pose(scaleX = 1.02f, scaleY = 1.06f)),
            at(0.55f, Pose(scaleX = 1.06f, scaleY = 1.03f)),
            at(0.8f, Pose(scaleX = 1.02f)),
            at(1f, REST),
        ),
    ),
    Track("still/arms", 5000, listOf(at(0f, REST), at(0.3f, Pose(translateY = -7f)), at(0.55f, Pose(translateY = -3f)), at(1f, REST))),
    showBetween("lift-cue", 5000, 0.05f, 0.12f, 0.28f, 0.35f),
)

private fun raise(part: String, degrees: Float) =
    Track(part, 6000, hold(REST, 0f, 0.1f) + hold(Pose(rotation = degrees), 0.4f, 0.6f) + hold(REST, 0.9f, 1f))

private val BRAZOS = sparks("spark") + listOf(
    raise("upper/arm-left", 150f),
    raise("upper/arm-right", -150f),
    Track("upper/chest", 6000, hold(REST, 0f, 0.1f) + hold(Pose(scaleY = 1.03f), 0.4f, 0.6f) + hold(REST, 0.9f, 1f)),
    Track("path-cue", 6000, listOf(at(0f, Pose(alpha = 0.35f)), at(0.25f, REST), at(0.6f, Pose(alpha = 0.35f)), at(1f, Pose(alpha = 0.35f)))),
)

private val TORSO = sparks("spark") + listOf(
    Track(
        "twist",
        8000,
        listOf(at(0f, REST), at(0.25f, Pose(translateX = -6f)), at(0.5f, REST), at(0.75f, Pose(translateX = 6f)), at(1f, REST)),
    ),
    Track(
        "twist/chest",
        8000,
        listOf(at(0f, REST), at(0.25f, Pose(scaleX = 0.88f)), at(0.5f, REST), at(0.75f, Pose(scaleX = 0.88f)), at(1f, REST)),
    ),
    Track("ring", 8000, hold(REST, 0f, 0.49f) + hold(Pose(scaleX = -1f), 0.5f, 1f)),
)

private fun ankle(part: String, side: Float) = Track(
    part,
    3000,
    listOf(
        at(0f, Pose(rotation = -18f * side)),
        at(0.25f, Pose(translateY = -3f)),
        at(0.5f, Pose(rotation = 18f * side)),
        at(0.75f, Pose(translateY = 2f)),
        at(1f, Pose(rotation = -18f * side)),
    ),
    linear = true,
)

private val TOBILLOS = sparks("spark") + listOf(ankle("foot-left", 1f), ankle("foot-right", -1f))

/** Balanceo de piernas y brazos (CSS "alternate"): de −20° a 20° y de vuelta en 2,8 s. */
private fun swing(part: String, side: Float) = Track(
    part,
    2800,
    listOf(at(0f, Pose(rotation = -20f * side)), at(0.5f, Pose(rotation = 20f * side)), at(1f, Pose(rotation = -20f * side))),
)

private fun footprint(index: Int) = Track(
    "print.p$index",
    2800,
    listOf(at(0f, Pose(alpha = 0.25f)), at(0.2f, Pose(alpha = 0.9f)), at(1f, Pose(alpha = 0.25f))),
    delayMs = index * 930,
)

private val CAMINAR = sparks("spark") + listOf(
    swing("walker/leg-front", 1f),
    swing("walker/arm-back", 1f),
    swing("walker/leg-back", -1f),
    swing("walker/arm-front", -1f),
    pulse("walker", 1400, Pose(translateY = -2f)),
) + (0..2).map(::footprint)

private fun bodyDot(index: Int) = Track(
    "dot.d$index",
    7000,
    hold(Pose(alpha = 0.25f), 0f) + hold(REST, 0.08f, 0.18f) + hold(Pose(alpha = 0.25f), 0.3f, 1f),
    delayMs = 700 + index * 1200,
)

private val RECORRIDO = sparks("spark") + listOf(
    flicker("flame"),
    Track(
        "scan",
        7000,
        listOf(
            at(0f, Pose(translateY = 225f, alpha = 0f)),
            at(0.1f, Pose(translateY = 205f)),
            at(0.85f, Pose(translateY = 55f)),
            at(1f, Pose(translateY = 45f, alpha = 0f)),
        ),
    ),
) + (0..4).map(::bodyDot)

private fun sense(index: Int) = Track(
    "sense.s$index/pulse",
    10_000,
    hold(Pose(alpha = 0.45f), 0f) + hold(Pose(scaleX = 1.15f, scaleY = 1.15f), 0.06f, 0.16f) +
        hold(Pose(alpha = 0.45f), 0.22f, 1f),
    delayMs = index * 2000,
)

private val SENTIDOS = sparks("spark") + (0..4).map(::sense)

/** Movimiento libre de cada guía (sin seguir la fase de respiración). */
val GUIDE_TRACKS: Map<Guide, List<Track>> = mapOf(
    Guide.RESPIRACION to RESPIRACION,
    Guide.ABDOMINAL to ABDOMINAL,
    Guide.CUELLO to CUELLO,
    Guide.HOMBROS to HOMBROS,
    Guide.BRAZOS to BRAZOS,
    Guide.TORSO to TORSO,
    Guide.TOBILLOS to TOBILLOS,
    Guide.CAMINAR to CAMINAR,
    Guide.RECORRIDO to RECORRIDO,
    Guide.SENTIDOS to SENTIDOS,
)

/** Guías que, en un ejercicio con patrón, siguen la fase del círculo: inhala, sostén y exhala. */
val BREATH_RIGS: Map<Guide, BreathRig> = mapOf(
    Guide.RESPIRACION to BreathRig(
        expanded = mapOf(
            "resp-upper" to Pose(translateY = -3f),
            "resp-upper/resp-chest" to Pose(scaleX = 1.05f, scaleY = 1.04f),
        ),
        cues = mapOf(
            BreathStage.INHALE to listOf("resp-cue.resp-in", "resp-cue.resp-expand"),
            BreathStage.HOLD_FULL to listOf("resp-cue.resp-hold"),
            BreathStage.EXHALE to listOf("resp-cue.resp-out"),
            BreathStage.HOLD_EMPTY to listOf("resp-cue.resp-hold"),
        ),
    ),
    Guide.ABDOMINAL to BreathRig(
        expanded = mapOf("abd-belly" to Pose(scaleY = 1.3f), "abd-hand" to Pose(translateY = -10f)),
        cues = mapOf(
            BreathStage.INHALE to listOf("abd-cue.abd-in", "abd-cue.abd-up"),
            BreathStage.HOLD_FULL to listOf("abd-cue.abd-hold"),
            BreathStage.EXHALE to listOf("abd-cue.abd-out", "abd-cue.abd-down"),
            BreathStage.HOLD_EMPTY to listOf("abd-cue.abd-hold"),
        ),
    ),
)
