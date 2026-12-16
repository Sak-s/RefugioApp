package co.edu.cun.refugio.ui.screens

/*
 * Validaciones de "Tu cuenta" en Mi espacio, iguales a las del servidor.
 */

private val E164 = Regex("^\\+\\d{8,15}$")
private val CODE = Regex("^\\d{6}$")

/** Segundos de espera para "Reenviar código", igual que el límite del servidor. */
const val RESEND_COOLDOWN_SECONDS = 60

/** Teléfono sin espacios ni guiones, como lo guarda el servidor ("+57 300-123 4567" → "+573001234567"). */
fun normalizePhone(phone: String): String = phone.replace(Regex("[\\s-]"), "")

/** Vacío está bien (borra el teléfono); si no, formato E.164: "+" y de 8 a 15 dígitos. */
fun phoneError(phone: String): String? {
    val normalized = normalizePhone(phone)
    return if (normalized.isEmpty() || E164.matches(normalized)) null
    else "Escribe el teléfono con indicativo, por ejemplo +57 300 123 4567."
}

fun validateProfile(name: String, phone: String): String? = nameError(name) ?: phoneError(phone)

fun validateEmailChange(newEmail: String, currentEmail: String, password: String): String? = when {
    !EMAIL_RULE.matches(newEmail.trim()) -> "Escribe un correo válido."
    newEmail.trim().equals(currentEmail.trim(), ignoreCase = true) -> "Ese ya es tu correo actual."
    password.isEmpty() -> "Escribe tu contraseña actual."
    else -> null
}

fun validateCode(code: String): String? =
    if (CODE.matches(code.trim())) null else "Escribe el código de 6 dígitos que te enviamos."

fun validatePasswordChange(current: String, new: String, confirm: String): String? = when {
    current.isEmpty() -> "Escribe tu contraseña actual."
    new == current -> "La contraseña nueva debe ser distinta de la actual."
    else -> newPasswordError(new, confirm)
}

/** Segundos que faltan para poder reenviar el código; 0 si ya se puede. */
fun resendSecondsLeft(sentAtMs: Long?, nowMs: Long): Int {
    if (sentAtMs == null) return 0
    val passed = ((nowMs - sentAtMs) / 1000).toInt()
    return (RESEND_COOLDOWN_SECONDS - passed).coerceIn(0, RESEND_COOLDOWN_SECONDS)
}

/** Texto del botón: "Reenviar código" o "Reenviar código (42 s)". */
fun resendLabel(secondsLeft: Int): String =
    if (secondsLeft > 0) "Reenviar código ($secondsLeft s)" else "Reenviar código"
