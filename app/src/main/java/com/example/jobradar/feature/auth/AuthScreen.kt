package com.example.jobradar.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.jobradar.Language
import com.example.jobradar.R
import com.example.jobradar.ui.GlowButton
import com.example.jobradar.ui.Ink
import com.example.jobradar.ui.LanguageButton
import com.example.jobradar.ui.Panel
import com.example.jobradar.ui.Segments
import com.example.jobradar.ui.TwoLineTitle
import com.example.jobradar.ui.glow
import com.example.jobradar.ui.message

/** Первый экран: вход, регистрация или продолжить без аккаунта. */
@Composable
fun AuthScreen(
    state: AuthUiState,
    language: Language,
    onLanguageChange: (Language) -> Unit,
    onLogin: (email: String, password: String) -> Unit,
    onRegister: (name: String, email: String, password: String, desiredJob: String) -> Unit,
    onGuest: () -> Unit,
    onEdit: () -> Unit,
) {
    var isRegistration by rememberSaveable { mutableStateOf(true) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var desiredJob by rememberSaveable { mutableStateOf("") }
    // remember, а не rememberSaveable: пароль не должен сохраняться на диск.
    var password by remember { mutableStateOf("") }

    val submit = {
        if (isRegistration) onRegister(name, email, password, desiredJob) else onLogin(email, password)
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .glow()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp),
        ) {
            LanguageButton(language, onLanguageChange)
            TwoLineTitle(
                first = stringResource(R.string.hello_guest_1),
                second = stringResource(R.string.hello_guest_2),
                color = Ink,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(Panel)
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Segments(
                    options = listOf(true, false),
                    selected = isRegistration,
                    onSelect = {
                        isRegistration = it
                        onEdit()
                    },
                ) { stringResource(if (it) R.string.auth_register else R.string.auth_login) }

                if (isRegistration) {
                    Field(name, { name = it; onEdit() }, stringResource(R.string.auth_name))
                }
                Field(
                    value = email,
                    onChange = { email = it; onEdit() },
                    label = stringResource(R.string.auth_email),
                    keyboard = KeyboardType.Email,
                )
                Field(
                    value = password,
                    onChange = { password = it; onEdit() },
                    label = stringResource(R.string.auth_password),
                    keyboard = KeyboardType.Password,
                    onDone = if (isRegistration) null else submit,
                )
                if (isRegistration) {
                    Field(
                        value = desiredJob,
                        onChange = { desiredJob = it; onEdit() },
                        label = stringResource(R.string.auth_job),
                        help = stringResource(R.string.auth_job_help),
                        onDone = submit,
                    )
                }
                state.error?.let { error ->
                    Text(
                        text = stringResource(error.message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                GlowButton(
                    text = stringResource(
                        if (isRegistration) R.string.auth_create else R.string.auth_enter,
                    ),
                    onClick = submit,
                    isBusy = state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(onClick = onGuest, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.auth_guest))
                }
                Text(
                    text = stringResource(R.string.auth_local_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Если передан [onDone], на клавиатуре появится «Готово» вместо «Далее». */
@Composable
private fun Field(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    keyboard: KeyboardType = KeyboardType.Text,
    help: String? = null,
    onDone: (() -> Unit)? = null,
) {
    val isPassword = keyboard == KeyboardType.Password
    var isVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        supportingText = help?.let { { Text(it) } },
        trailingIcon = if (isPassword) {
            {
                TextButton(onClick = { isVisible = !isVisible }) {
                    Text(
                        stringResource(if (isVisible) R.string.auth_hide else R.string.auth_show),
                    )
                }
            }
        } else {
            null
        },
        visualTransformation = if (isPassword && !isVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboard,
            imeAction = if (onDone == null) ImeAction.Next else ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    )
}
