package co.edu.cun.refugio.ui.screens

import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import co.edu.cun.refugio.data.User
import co.edu.cun.refugio.ui.RefugioViewModel
import co.edu.cun.refugio.ui.theme.RefugioColors
import kotlinx.coroutines.delay

private const val EXPORT_FILE_NAME = "refugio-mis-datos.json"

/** Diálogo abierto en "Tu cuenta". */
private enum class AccountDialog { NONE, EMAIL, CODE, PASSWORD }

/** "Tu cuenta" en Mi espacio: datos personales, correo, contraseña, privacidad, servidor y cerrar sesión. */
@Composable
fun AccountSection(viewModel: RefugioViewModel, onDeleteAccount: () -> Unit) {
    var dialog by rememberSaveable { mutableStateOf(AccountDialog.NONE) }
    val close = { dialog = AccountDialog.NONE }
    val focusManager = LocalFocusManager.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        viewModel.saveExport(it)
    }
    Column(Modifier.padding(top = 8.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle("Tu cuenta")
        val account = viewModel.account
        if (account == null) {
            MutedText("Cargando tus datos…")
        } else {
            PersonalDataCard(account, viewModel)
            EmailCard(account, onChange = { dialog = AccountDialog.EMAIL }, onContinue = { dialog = AccountDialog.CODE })
            PasswordCard { dialog = AccountDialog.PASSWORD }
        }
        PrivacyCard(onExport = { viewModel.exportData { exportLauncher.launch(EXPORT_FILE_NAME) } }, onDeleteAccount)
        ServerField(viewModel)
        RefugioButton("Cerrar sesión", { viewModel.logout() }, Modifier.fillMaxWidth(), variant = ButtonVariant.GHOST)
        MutedText("Refugio es una herramienta de bienestar y no reemplaza la ayuda profesional.")
        MutedText(COPYRIGHT, Modifier.padding(top = 8.dp))
    }
    // Al abrir un diálogo se limpia el error anterior y se suelta el foco: si no, al cerrarlo
    // el teclado se abría solo en "Nombre" (D-26).
    LaunchedEffect(dialog) {
        if (dialog != AccountDialog.NONE) {
            viewModel.notice = null
            focusManager.clearFocus()
        }
    }
    when (dialog) {
        AccountDialog.EMAIL -> EmailChangeDialog(viewModel, close) { dialog = AccountDialog.CODE }
        AccountDialog.CODE -> EmailCodeDialog(viewModel, close)
        AccountDialog.PASSWORD -> PasswordDialog(viewModel, close)
        AccountDialog.NONE -> Unit
    }
}

/** Bloque de tarjeta con título y contenido en columna. */
@Composable
private fun AccountCard(title: String, content: @Composable () -> Unit) {
    RefugioCard {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = RefugioColors.Text)
            content()
        }
    }
}

/** Mensaje de error en rojo: el de la validación local o el `detail` de la API dentro de un diálogo. */
@Composable
private fun ErrorText(text: String?) {
    text?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = RefugioColors.SosText) }
}

/** Error de la API visible dentro de los diálogos (el aviso inferior queda tapado por el diálogo). */
private fun apiError(viewModel: RefugioViewModel): String? = viewModel.notice?.takeIf { it.isError }?.text

@Composable
private fun PersonalDataCard(account: User, viewModel: RefugioViewModel) {
    var name by rememberSaveable(account.name) { mutableStateOf(account.name) }
    var phone by rememberSaveable(account.phone) { mutableStateOf(account.phone.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AccountCard("Datos personales") {
        OutlinedTextField(name, { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            phone, { phone = it }, label = { Text("Teléfono (opcional)") }, singleLine = true,
            placeholder = { Text("+57 300 123 4567") },
            supportingText = { Text("Con indicativo del país. Déjalo vacío para quitarlo.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error)
        RefugioButton(
            "Guardar cambios",
            {
                error = validateProfile(name, phone)
                if (error == null) viewModel.saveProfile(name, phone)
            },
            Modifier.fillMaxWidth(),
            enabled = !viewModel.loading,
        )
    }
}

@Composable
private fun EmailCard(account: User, onChange: () -> Unit, onContinue: () -> Unit) {
    AccountCard("Correo") {
        Text(account.email, style = MaterialTheme.typography.bodyLarge, color = RefugioColors.Text2)
        account.pendingEmail?.let { pending ->
            InfoBox("Pendiente de verificar: $pending")
            RefugioButton("Escribir el código", onContinue, Modifier.fillMaxWidth())
        }
        RefugioButton("Cambiar correo", onChange, Modifier.fillMaxWidth(), variant = ButtonVariant.SECONDARY)
    }
}

@Composable
private fun PasswordCard(onChange: () -> Unit) {
    AccountCard("Contraseña") {
        MutedText("Al cambiarla cerramos tus sesiones en otros dispositivos.")
        RefugioButton("Cambiar contraseña", onChange, Modifier.fillMaxWidth(), variant = ButtonVariant.SECONDARY)
    }
}

@Composable
private fun PrivacyCard(onExport: () -> Unit, onDeleteAccount: () -> Unit) {
    AccountCard("Privacidad") {
        MutedText("Descarga un archivo con tu perfil, tus registros de ánimo, tu diario, tus favoritos y tus ejercicios completados.")
        RefugioButton("Descargar mis datos", onExport, Modifier.fillMaxWidth(), variant = ButtonVariant.SECONDARY)
        RefugioButton("Eliminar mi cuenta", onDeleteAccount, Modifier.fillMaxWidth(), variant = ButtonVariant.DANGER)
    }
}

/** Paso 1 del cambio de correo: correo nuevo y contraseña actual. */
@Composable
private fun EmailChangeDialog(viewModel: RefugioViewModel, onDismiss: () -> Unit, onSent: () -> Unit) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    RefugioDialog(
        title = "Cambiar correo",
        onDismiss = onDismiss,
        actions = {
            RefugioButton("Cancelar", onDismiss, Modifier.weight(1f), variant = ButtonVariant.GHOST)
            RefugioButton(
                "Enviar código",
                {
                    error = validateEmailChange(email, viewModel.account?.email.orEmpty(), password)
                    if (error == null) viewModel.requestEmailChange(email, password, onSent)
                },
                Modifier.weight(1f),
                enabled = !viewModel.loading,
            )
        },
    ) {
        MutedText("Te enviaremos un código de 6 dígitos al correo nuevo. Tu correo actual no cambia hasta que lo verifiques.")
        OutlinedTextField(
            email, { email = it }, label = { Text("Correo nuevo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth(),
        )
        PasswordField(password, { password = it }, null, label = "Contraseña actual")
        ErrorText(error ?: apiError(viewModel))
    }
}

/** Paso 2: el código de 6 dígitos, con "Reenviar código" (espera de 60 s visible) y "Cancelar cambio". */
@Composable
private fun EmailCodeDialog(viewModel: RefugioViewModel, onDismiss: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    val secondsLeft = rememberResendSeconds(viewModel.codeSentAt)
    RefugioDialog(
        title = "Verifica tu correo",
        onDismiss = onDismiss,
        actions = {
            RefugioButton(
                "Verificar",
                {
                    error = validateCode(code)
                    if (error == null) viewModel.verifyEmailChange(code, onDismiss)
                },
                Modifier.weight(1f),
                enabled = !viewModel.loading,
            )
        },
    ) {
        MutedText("Escribe el código que enviamos a ${viewModel.account?.pendingEmail ?: "tu correo nuevo"}. Vence en 15 minutos.")
        OutlinedTextField(
            code, { code = it.filter(Char::isDigit).take(6) }, label = { Text("Código de 6 dígitos") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), modifier = Modifier.fillMaxWidth(),
        )
        ErrorText(error ?: apiError(viewModel))
        RefugioButton(
            resendLabel(secondsLeft), { viewModel.resendEmailCode() }, Modifier.fillMaxWidth(),
            variant = ButtonVariant.SECONDARY, enabled = secondsLeft == 0 && !viewModel.loading,
        )
        RefugioButton(
            "Cancelar cambio", { viewModel.cancelEmailChange(onDismiss) }, Modifier.fillMaxWidth(),
            variant = ButtonVariant.GHOST,
        )
    }
}

/** Segundos que faltan para reenviar, actualizados cada segundo. */
@Composable
private fun rememberResendSeconds(sentAt: Long?): Int {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    val left = resendSecondsLeft(sentAt, now)
    LaunchedEffect(sentAt, left > 0) {
        while (resendSecondsLeft(sentAt, now) > 0) {
            delay(1000)
            now = SystemClock.elapsedRealtime()
        }
    }
    return left
}

@Composable
private fun PasswordDialog(viewModel: RefugioViewModel, onDismiss: () -> Unit) {
    var current by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    RefugioDialog(
        title = "Cambiar contraseña",
        onDismiss = onDismiss,
        actions = {
            RefugioButton("Cancelar", onDismiss, Modifier.weight(1f), variant = ButtonVariant.GHOST)
            RefugioButton(
                "Guardar",
                {
                    error = validatePasswordChange(current, new, confirm)
                    if (error == null) viewModel.changePassword(current, new, onDismiss)
                },
                Modifier.weight(1f),
                enabled = !viewModel.loading,
            )
        },
    ) {
        PasswordField(current, { current = it }, null, label = "Contraseña actual")
        PasswordField(new, { new = it }, "Usa al menos 8 caracteres, con letras y números.", label = "Contraseña nueva")
        PasswordField(confirm, { confirm = it }, null, label = "Confirmar contraseña nueva")
        ErrorText(error ?: apiError(viewModel))
    }
}
