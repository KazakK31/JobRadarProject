package com.example.jobradar.feature.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import com.example.jobradar.R
import com.example.jobradar.data.settings.AppSettings
import com.example.jobradar.model.SourceId
import com.example.jobradar.ui.LoadingView
import com.example.jobradar.ui.TitleHeader
import com.example.jobradar.ui.label

@Composable
fun SettingsScreen(
    settings: AppSettings?,
    hasHhToken: Boolean,
    onSourceClick: (SourceId) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TitleHeader(stringResource(R.string.tab_settings))
        if (settings == null) {
            LoadingView(Modifier.fillMaxSize())
        } else {
            SettingsList(settings, hasHhToken, onSourceClick, onNotificationsChange, onCheckNow)
        }
    }
}

@Composable
private fun SettingsList(
    settings: AppSettings,
    hasHhToken: Boolean,
    onSourceClick: (SourceId) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onCheckNow: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Column(
            modifier = Modifier.widthIn(max = 720.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SourceBlock(settings.source, hasHhToken, onSourceClick)
            NotificationsBlock(settings.notificationsOn, onNotificationsChange, onCheckNow)
            Text(
                text = stringResource(R.string.attribution),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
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
                    .padding(vertical = 10.dp),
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
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            content()
        }
    }
}
