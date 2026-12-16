package co.edu.cun.refugio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.R
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.theme.RefugioColors

internal val PASSWORD_RULE = Regex("^(?=.*[A-Za-z])(?=.*\\d).{8,72}$")
internal val EMAIL_RULE = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

/** Máximo del nombre, igual que la API (schemas.py). Evita el 422 en inglés del servidor (D-23). */
const val NAME_MAX = 80

/** Valida el formulario de acceso; devuelve el mensaje de error o null si está correcto. */
fun validateAuth(isRegister: Boolean, name: String, email: String, password: String, confirm: String, terms: Boolean): String? =
    if (isRegister) validateRegister(name, email, password, confirm, terms) else validateLogin(email, password)

private fun validateLogin(email: String, password: String): String? = when {
    !EMAIL_RULE.matches(email.trim()) -> "Escribe un correo válido."
    password.isEmpty() -> "Escribe tu contraseña."
    else -> null
}

/** Nombre de 2 a [NAME_MAX] caracteres (registro y Mi espacio). */
fun nameError(name: String): String? = when {
    name.trim().length < 2 -> "Escribe tu nombre."
    name.trim().length > NAME_MAX -> "El nombre puede tener máximo $NAME_MAX caracteres."
    else -> null
}

/** Contraseña nueva: misma regla del registro y que coincida con la confirmación. */
fun newPasswordError(password: String, confirm: String): String? = when {
    !PASSWORD_RULE.matches(password) -> "La contraseña debe tener al menos 8 caracteres, con letras y números."
    password != confirm -> "Las contraseñas no coinciden."
    else -> null
}

private fun validateRegister(name: String, email: String, password: String, confirm: String, terms: Boolean): String? =
    nameError(name) ?: registerRest(email, password, confirm, terms)

private fun registerRest(email: String, password: String, confirm: String, terms: Boolean): String? = when {
    !EMAIL_RULE.matches(email.trim()) -> "Escribe un correo válido."
    newPasswordError(password, confirm) != null -> newPasswordError(password, confirm)
    !terms -> "Debes aceptar los Términos de uso y la Política de privacidad."
    else -> null
}

@Composable
fun AuthScreen(viewModel: RefugioViewModel, onSos: () -> Unit) {
    var isRegister by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var terms by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ScreenHeader(
            title = if (isRegister) "Crear cuenta" else "Iniciar sesión",
            subtitle = "Tu espacio para respirar. Un lugar tranquilo para cuidar tu bienestar, a tu ritmo.",
            onSos = onSos,
        )
        MeditationIllustration(Modifier.padding(bottom = 8.dp))
        if (isRegister) {
            OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
        OutlinedTextField(
            email, { email = it }, label = { Text("Correo electrónico") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(password, { password = it }, if (isRegister) "Usa al menos 8 caracteres, con letras y números." else null)
        if (isRegister) {
            OutlinedTextField(
                confirm, { confirm = it }, label = { Text("Confirmar contraseña") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = terms, onCheckedChange = { terms = it })
                Text("He leído y acepto los Términos de uso y la Política de privacidad.", style = MaterialTheme.typography.bodyMedium)
            }
        }
        error?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = RefugioColors.SosText) }
        RefugioButton(
            if (isRegister) "Crear cuenta" else "Iniciar sesión",
            onClick = {
                error = validateAuth(isRegister, name, email, password, confirm, terms)
                if (error == null) {
                    if (isRegister) viewModel.register(name, email, password) else viewModel.login(email, password)
                }
            },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            enabled = !viewModel.loading,
        )
        ModeSwitch(isRegister) {
            isRegister = !isRegister
            error = null
        }
        ServerField(viewModel)
        MutedText(
            "Refugio no reemplaza la ayuda profesional. Tu información está protegida y nunca se comparte.",
            Modifier.padding(top = 8.dp),
        )
    }
}

/** Contraseña con el botón de solo icono "mostrar u ocultar", con su descripción para lectores de pantalla. */
@Composable
fun PasswordField(password: String, onChange: (String) -> Unit, help: String?, label: String = "Contraseña") {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        password, onChange, label = { Text(label) }, singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    painterResource(R.drawable.ic_eye),
                    contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                    tint = if (visible) RefugioColors.Teal else RefugioColors.Muted,
                )
            }
        },
        supportingText = help?.let { { Text(it) } },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ModeSwitch(isRegister: Boolean, onSwitch: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        MutedText(if (isRegister) "¿Ya tienes cuenta?" else "¿No tienes cuenta?", Modifier.padding(end = 8.dp))
        RefugioButton(
            if (isRegister) "Inicia sesión" else "Crear cuenta", onSwitch,
            variant = ButtonVariant.GHOST, size = ButtonSize.SMALL,
        )
    }
}

/** Permite cambiar la dirección de la API (emulador: 10.0.2.2, celular: IP del computador). */
@Composable
fun ServerField(viewModel: RefugioViewModel) {
    var server by rememberSaveable { mutableStateOf(viewModel.session.serverUrl) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 12.dp)) {
        OutlinedTextField(
            server, { server = it }, label = { Text("Servidor de la API") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.weight(1f).padding(end = 8.dp),
        )
        RefugioButton("Guardar", { viewModel.updateServer(server) }, variant = ButtonVariant.GHOST, size = ButtonSize.SMALL)
    }
}
