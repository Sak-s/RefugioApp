package co.edu.cun.refugio.data

import co.edu.cun.refugio.ui.screens.RESEND_COOLDOWN_SECONDS
import co.edu.cun.refugio.ui.screens.normalizePhone
import co.edu.cun.refugio.ui.screens.resendLabel
import co.edu.cun.refugio.ui.screens.resendSecondsLeft
import co.edu.cun.refugio.ui.screens.validateCode
import co.edu.cun.refugio.ui.screens.validateEmailChange
import co.edu.cun.refugio.ui.screens.validatePasswordChange
import co.edu.cun.refugio.ui.screens.validateProfile
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Casos CP-M37 a CP-M43: gestión de cuenta en Mi espacio. */
class AccountValidationTest {

    @Test
    fun `CP-M37 nombre de 2 a 80 caracteres y teléfono E164 opcional`() {
        assertNull(validateProfile("Ana", "+57 300 123 4567"))
        assertNull(validateProfile("Ana", "")) // vacío borra el teléfono
        assertEquals("+573001234567", normalizePhone("+57 300-123 4567"))
        assertNotNull(validateProfile("A", ""))
        assertNotNull(validateProfile("a".repeat(81), ""))
        assertNotNull(validateProfile("Ana", "300 123 4567")) // sin indicativo
        assertNotNull(validateProfile("Ana", "+57 300"))      // menos de 8 dígitos
        assertNotNull(validateProfile("Ana", "+57 300 123 4567 8901")) // más de 15
    }

    @Test
    fun `CP-M38 cambio de correo con correo válido, distinto y contraseña`() {
        assertNull(validateEmailChange("nuevo@correo.co", "ana@correo.co", "clave1234"))
        assertNotNull(validateEmailChange("no-es-correo", "ana@correo.co", "clave1234"))
        assertNotNull(validateEmailChange("ANA@correo.co", "ana@correo.co", "clave1234"))
        assertNotNull(validateEmailChange("nuevo@correo.co", "ana@correo.co", ""))
    }

    @Test
    fun `CP-M39 el código tiene exactamente 6 dígitos`() {
        assertNull(validateCode("123456"))
        assertNotNull(validateCode("12345"))
        assertNotNull(validateCode("12345a"))
        assertNotNull(validateCode("1234567"))
    }

    @Test
    fun `CP-M40 contraseña nueva con la regla del registro, confirmada y distinta`() {
        assertNull(validatePasswordChange("vieja1234", "nueva1234", "nueva1234"))
        assertNotNull(validatePasswordChange("", "nueva1234", "nueva1234"))
        assertNotNull(validatePasswordChange("vieja1234", "vieja1234", "vieja1234"))
        assertNotNull(validatePasswordChange("vieja1234", "corta1", "corta1"))
        assertNotNull(validatePasswordChange("vieja1234", "solotexto", "solotexto"))
        assertNotNull(validatePasswordChange("vieja1234", "nueva1234", "nueva12345"))
    }

    @Test
    fun `CP-M41 Reenviar código espera 60 s con la cuenta atrás visible`() {
        assertEquals(0, resendSecondsLeft(null, 5000))
        assertEquals(RESEND_COOLDOWN_SECONDS, resendSecondsLeft(10_000, 10_000))
        assertEquals(42, resendSecondsLeft(10_000, 28_000))
        assertEquals(0, resendSecondsLeft(10_000, 70_000))
        assertEquals("Reenviar código (42 s)", resendLabel(42))
        assertEquals("Reenviar código", resendLabel(0))
    }

    @Test
    fun `CP-M42 el usuario lee teléfono y correo pendiente y tolera la API vieja`() {
        val base = """{"id": 1, "name": "Ana", "email": "ana@correo.co", "role": "user"}"""
        val old = Parser.user(JSONObject(base))
        assertNull(old.phone)
        assertNull(old.pendingEmail)
        val nulls = Parser.user(JSONObject(base).put("phone", JSONObject.NULL).put("pending_email", JSONObject.NULL))
        assertNull(nulls.phone)
        assertNull(nulls.pendingEmail)
        val full = Parser.user(JSONObject(base).put("phone", "+573001234567").put("pending_email", "n@correo.co"))
        assertEquals("+573001234567", full.phone)
        assertEquals("n@correo.co", full.pendingEmail)
    }

    @Test
    fun `CP-M43 cambiar contraseña y verificar correo conservan la sesión recordada`() {
        val password = ApiClient.passwordChangeBody("vieja1234", "nueva1234")
        assertEquals("vieja1234", password.getString("current_password"))
        assertEquals("nueva1234", password.getString("new_password"))
        assertTrue(password.getBoolean("remember"))
        val code = ApiClient.emailCodeBody("123456")
        assertEquals("123456", code.getString("code"))
        assertTrue(code.getBoolean("remember"))
    }
}
