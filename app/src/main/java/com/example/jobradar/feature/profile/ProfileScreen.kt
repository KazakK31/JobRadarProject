package com.example.jobradar.feature.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.jobradar.Language
import com.example.jobradar.R
import com.example.jobradar.model.Account
import com.example.jobradar.model.SourceId
import com.example.jobradar.ui.Ink
import com.example.jobradar.ui.Lavender
import com.example.jobradar.ui.Lemon
import com.example.jobradar.ui.LoadingCards
import com.example.jobradar.ui.Panel
import com.example.jobradar.ui.Rose
import com.example.jobradar.ui.Segments
import com.example.jobradar.ui.TwoLineTitle
import com.example.jobradar.ui.glow
import com.example.jobradar.ui.label

class ProfileActions(
    val onLanguageChange: (Language) -> Unit,
    val onSourceClick: (SourceId) -> Unit,
    val onNotificationsChange: (Boolean) -> Unit,
    val onCheckNow: () -> Unit,
    val onSaveProfile: (name: String, desiredJob: String) -> Unit,
    val onSignInClick: () -> Unit,
    val onLogout: () -> Unit,
    val onDeleteAccount: () -> Unit,
)

@Composable
fun ProfileScreen(state: ProfileUiState?, language: Language, actions: ProfileActions) {
    if (state == null) {
        LoadingCards(Modifier.fillMaxSize().statusBarsPadding())
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TwoLineTitle(
                first = stringResource(R.string.profile_title_1),
                second = stringResource(R.string.profile_title_2),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            if (state.account == null) {
                GuestCard(actions.onSignInClick)
            } else {
                AccountCard(state.account, actions.onSaveProfile)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Counter(state.favorites, R.string.tab_favorites, Rose, Modifier.weight(1f))
                Counter(state.applications, R.string.tab_applications, Lemon, Modifier.weight(1f))
            }
            Block(title = stringResource(R.string.language)) {
                Segments(
                    options = Language.entries,
                    selected = language,
                    onSelect = { if (it != language) actions.onLanguageChange(it) },
                ) { it.title }
            }
            SourceBlock(state.settings.source, state.hasHhToken, actions.onSourceClick)
            NotificationsBlock(
                isOn = state.settings.notificationsOn,
                onChange = actions.onNotificationsChange,
                onCheckNow = actions.onCheckNow,
            )
            if (state.account != null) ExitButtons(actions.onLogout, actions.onDeleteAccount)
            Text(
                text = stringResource(R.string.attribution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GuestCard(onSignInClick: () -> Unit) {
    GlowCard {
        Text(
            text = stringResource(R.string.guest_title),
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
        )
        Text(
            text = stringResource(R.string.guest_text),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
        )
        DarkButton(stringResource(R.string.guest_action), onSignInClick)
    }
}

@Composable
private fun AccountCard(account: Account, onSave: (String, String) -> Unit) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    GlowCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Panel),
            ) {
                Text(
                    text = account.name.first().uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = Lemon,
                )
            }
            Column {
                Text(account.name, style = MaterialTheme.typography.headlineSmall, color = Ink)
                Text(account.email, style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
        }
        Text(
            text = if (account.desiredJob.isEmpty()) {
                stringResource(R.string.job_empty)
            } else {
                stringResource(R.string.job_wanted, account.desiredJob)
            },
            style = MaterialTheme.typography.titleMedium,
            color = Ink,
        )
        DarkButton(stringResource(R.string.action_edit)) { isEditing = true }
    }
    if (isEditing) {
        EditDialog(
            account = account,
            onSave = { name, job ->
                isEditing = false
                onSave(name, job)
            },
            onDismiss = { isEditing = false },
        )
    }
}

@Composable
private fun EditDialog(account: Account, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(account.name) }
    var job by rememberSaveable { mutableStateOf(account.desiredJob) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.action_edit)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.auth_name)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = job,
                    onValueChange = { job = it },
                    label = { Text(stringResource(R.string.auth_job)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, job) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.action_save_changes))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

@Composable
private fun ExitButtons(onLogout: () -> Unit, onDelete: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onLogout, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_logout))
        }
        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.action_delete_account), color = Rose)
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.delete_account_title)) },
            text = { Text(stringResource(R.string.delete_account_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    },
                ) { Text(stringResource(R.string.action_remove), color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun Counter(count: Int, title: Int, color: Color, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Panel)
            .padding(18.dp),
    ) {
        Text(count.toString(), style = MaterialTheme.typography.headlineLarge, color = color)
        Text(stringResource(title), style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
private fun SourceBlock(
    selected: SourceId,
    hasHhToken: Boolean,
    onSourceClick: (SourceId) -> Unit,
) {
    Block(title = stringResource(R.string.source_title)) {
        SourceId.entries.forEach { source ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = source == selected,
                        role = Role.RadioButton,
                        onClick = { onSourceClick(source) },
                    )
                    .padding(vertical = 12.dp),
            ) {
                RadioButton(selected = source == selected, onClick = null)
                Text(stringResource(source.label), modifier = Modifier.padding(start = 12.dp))
            }
        }
        if (!hasHhToken) {
            Text(
                text = stringResource(R.string.hh_no_token),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NotificationsBlock(
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
) {
    val context = LocalContext.current
    var isDenied by rememberSaveable { mutableStateOf(false) }
    // С Android 13 уведомления надо разрешить отдельно.
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        isDenied = !isGranted
        if (isGranted) onChange(true)
    }

    Block(title = stringResource(R.string.notifications_title)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.notifications_text), modifier = Modifier.weight(1f))
            Switch(
                checked = isOn,
                onCheckedChange = { turnOn ->
                    val isAllowed =
                        NotificationManagerCompat.from(context).areNotificationsEnabled()
                    when {
                        !turnOn || isAllowed -> {
                            isDenied = false
                            onChange(turnOn)
                        }
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> isDenied = true
                    }
                },
                modifier = Modifier.padding(start = 12.dp),
            )
        }
        if (isDenied) {
            Text(
                text = stringResource(R.string.notifications_denied),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        OutlinedButton(onClick = onCheckNow, modifier = Modifier.padding(top = 8.dp)) {
            Text(stringResource(R.string.action_check_now))
        }
    }
}

@Composable
private fun Block(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Panel)
            .padding(18.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 10.dp),
        )
        content()
    }
}

@Composable
private fun GlowCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .glow()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) { content() }
}

/** Тёмная кнопка для светлой карточки. */
@Composable
private fun DarkButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Lemon),
    ) { Text(text) }
}
