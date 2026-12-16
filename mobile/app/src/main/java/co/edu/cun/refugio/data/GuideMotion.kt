package co.edu.cun.refugio.data

/*
 * Movimiento de las guías visuales: la pose de cada parte nombrada de res/drawable/guide_*.xml
 * en un instante dado, igual que las animaciones CSS de la web. Funciones puras.
 */

/** Pose de una parte: la traslación y la rotación se suman a las del dibujo; la escala y la opacidad se multiplican. */
data class Pose(
    val rotation: Float = 0f,
    val translateX: Float = 0f,
    val translateY: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val alpha: Float = 1f,
)

/** Fotograma clave: la pose de la parte en una fracción del ciclo (0..1). */
data class Keyframe(val at: Float, val pose: Pose)

/** Animación cíclica de una parte del dibujo. */
data class Track(
    val part: String,
    val periodMs: Int,
    val keys: List<Keyframe>,
    val delayMs: Int = 0,
    val linear: Boolean = false,
)

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Mezcla de dos poses (t = 0 → a, t = 1 → b). */
fun Pose.blend(to: Pose, t: Float) = Pose(
    lerp(rotation, to.rotation, t),
    lerp(translateX, to.translateX, t),
    lerp(translateY, to.translateY, t),
    lerp(scaleX, to.scaleX, t),
    lerp(scaleY, to.scaleY, t),
    lerp(alpha, to.alpha, t),
)

/** Suavizado de entrada y salida, parecido al ease-in-out de CSS. */
fun easeInOut(t: Float): Float = t * t * (3 - 2 * t)

/** Pose de la pista en el instante [timeMs], con el retraso como desfase del ciclo. */
fun poseAt(track: Track, timeMs: Long): Pose {
    val keys = track.keys
    if (keys.size == 1) return keys.first().pose
    val cycle = Math.floorMod(timeMs - track.delayMs, track.periodMs.toLong()) / track.periodMs.toFloat()
    val next = keys.indexOfFirst { it.at > cycle }.takeIf { it > 0 } ?: return keys.last().pose
    val from = keys[next - 1]
    val to = keys[next]
    val local = (cycle - from.at) / (to.at - from.at)
    return from.pose.blend(to.pose, if (track.linear) local else easeInOut(local))
}

/** Etapa de la respiración: los "Sostén" se distinguen según vengan después de inhalar o de exhalar. */
enum class BreathStage { INHALE, HOLD_FULL, EXHALE, HOLD_EMPTY }

/** Momento del ciclo de respiración: fase actual, su avance (0..1) y los segundos que faltan. */
data class BreathMoment(val phaseIndex: Int, val stage: BreathStage, val progress: Float, val secondsLeft: Int, val phaseMs: Long)

fun stageOf(phases: List<BreathPhase>, index: Int): BreathStage = when (phases[index].name) {
    "Inhala" -> BreathStage.INHALE
    "Exhala" -> BreathStage.EXHALE
    else -> if (index > 0 && phases[index - 1].name == "Exhala") BreathStage.HOLD_EMPTY else BreathStage.HOLD_FULL
}

/** En qué fase del patrón (que se repite sin fin) se está a los [elapsedMs] de empezar. */
fun breathMomentAt(phases: List<BreathPhase>, elapsedMs: Long): BreathMoment {
    val cycleMs = phases.sumOf { it.seconds } * 1000L
    var rest = Math.floorMod(elapsedMs, cycleMs)
    var index = 0
    while (rest >= phases[index].seconds * 1000L) {
        rest -= phases[index].seconds * 1000L
        index++
    }
    val phaseMs = phases[index].seconds * 1000L
    return BreathMoment(index, stageOf(phases, index), rest / phaseMs.toFloat(), phases[index].seconds - (rest / 1000).toInt(), rest)
}

/** Cuánto aire hay (0 = vacío, 1 = lleno): crece al inhalar, se mantiene al sostener y baja al exhalar. */
fun fullness(moment: BreathMoment): Float = when (moment.stage) {
    BreathStage.INHALE -> moment.progress
    BreathStage.HOLD_FULL -> 1f
    BreathStage.EXHALE -> 1 - moment.progress
    BreathStage.HOLD_EMPTY -> 0f
}

/** Partes de una guía que siguen la respiración: pose con los pulmones llenos y señales de cada etapa. */
data class BreathRig(val expanded: Map<String, Pose>, val cues: Map<BreathStage, List<String>>) {
    val allCues: Set<String> get() = cues.values.flatten().toSet()
}

private const val CUE_FADE_MS = 400f

/** Poses de una guía que sigue la fase: las partes se expanden con el aire y solo se ve la señal de la etapa. */
fun breathPoses(rig: BreathRig, moment: BreathMoment): Map<String, Pose> {
    val amount = easeInOut(fullness(moment))
    val body = rig.expanded.mapValues { (_, full) -> Pose().blend(full, amount) }
    val visible = rig.cues[moment.stage].orEmpty()
    val fade = (moment.phaseMs / CUE_FADE_MS).coerceAtMost(1f)
    val cues = rig.allCues.associateWith { Pose(alpha = if (it in visible) fade else 0f) }
    return body + cues
}

/** Poses de todas las partes animadas de la guía; con [breath], las del cuerpo siguen la fase de respiración. */
fun guidePoses(guide: Guide, timeMs: Long, breath: BreathMoment? = null): Map<String, Pose> {
    val free = GUIDE_TRACKS[guide].orEmpty().associate { it.part to poseAt(it, timeMs) }
    val rig = BREATH_RIGS[guide]
    return if (breath != null && rig != null) free + breathPoses(rig, breath) else free
}
