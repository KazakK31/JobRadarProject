package com.example.jobradar.feature.details

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.model.Application
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import com.example.jobradar.model.VacancyItem
import com.example.jobradar.ui.CompanyRow
import com.example.jobradar.ui.FavoriteButton
import com.example.jobradar.ui.GlowButton
import com.example.jobradar.ui.Ink
import com.example.jobradar.ui.LoadingCards
import com.example.jobradar.ui.MessageView
import com.example.jobradar.ui.PillButton
import com.example.jobradar.ui.StageTrack
import com.example.jobradar.ui.VacancyTags
import com.example.jobradar.ui.glow
import com.example.jobradar.ui.label
import com.example.jobradar.ui.salaryText

@Composable
fun DetailsScreen(
    state: DetailsUiState,
    onBack: () -> Unit,
    onStatusClick: (ApplicationStatus) -> Unit,
    onSaveNote: (String) -> Unit,
    onRemove: () -> Unit,
    onRespond: (Vacancy) -> Unit,
) {
    var confirmRemove by rememberSaveable { mutableStateOf(false) }
    val item = (state as? DetailsUiState.Ready)?.item

    Column(modifier = Modifier.fillMaxSize()) {
        TopRow(
            canRemove = item?.application != null,
            onBack = onBack,
            onRemoveClick = { confirmRemove = true },
        )
        Box(modifier = Modifier.weight(1f)) {
            when (state) {
                DetailsUiState.Loading -> LoadingCards(Modifier.fillMaxSize())
                DetailsUiState.NotFound -> MessageView(
                    title = stringResource(R.string.not_found_title),
                    text = stringResource(R.string.not_found_text),
                    modifier = Modifier.fillMaxSize(),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                )
                is DetailsUiState.Ready -> VacancyContent(state.item, onStatusClick, onSaveNote)
            }
        }
        if (item != null) {
            RespondBar(
                item = item,
                onFavoriteClick = {
                    when {
                        item.application == null -> onStatusClick(ApplicationStatus.SAVED)
                        item.application.note.isEmpty() -> onRemove()
                        else -> confirmRemove = true // с заметкой сначала переспросим
                    }
                },
                onRespond = { onRespond(item.vacancy) },
            )
        }
    }

    if (confirmRemove) {
        RemoveDialog(
            onConfirm = {
                confirmRemove = false
                onRemove()
            },
            onDismiss = { confirmRemove = false },
        )
    }
}

@Composable
private fun TopRow(canRemove: Boolean, onBack: () -> Unit, onRemoveClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        PillButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            description = stringResource(R.string.action_back),
            onClick = onBack,
        )
        if (canRemove) {
            PillButton(
                icon = Icons.Filled.Delete,
                description = stringResource(R.string.action_remove),
                onClick = onRemoveClick,
            )
        }
    }
}

@Composable
private fun VacancyContent(
    item: VacancyItem,
    onStatusClick: (ApplicationStatus) -> Unit,
    onSaveNote: (String) -> Unit,
) {
    val vacancy = item.vacancy
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // На планшете текст не растягивается на всю ширину, иначе его трудно читать.
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(vacancy.title, style = MaterialTheme.typography.headlineMedium)
            SalaryCard(vacancy)
            CompanyRow(vacancy)
            VacancyTags(vacancy)
            ApplicationBlock(item.application, onStatusClick, onSaveNote)
            Text(
                text = stringResource(R.string.description),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = vacancy.description.ifBlank { stringResource(R.string.no_description) },
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

/** Главное в вакансии: зарплата на светящейся карточке. */
@Composable
private fun SalaryCard(vacancy: Vacancy) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .glow()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.salary_month),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
        )
        Text(
            text = salaryText(vacancy.salary),
            style = MaterialTheme.typography.headlineSmall,
            color = Ink,
        )
        if (vacancy.salary != null && vacancy.source == SourceId.HIMALAYAS) {
            Text(
                text = stringResource(R.string.salary_note),
                style = MaterialTheme.typography.bodySmall,
                color = Ink,
            )
        }
    }
}

/** Всегда видна внизу: откликнуться можно, не прокручивая описание. */
@Composable
private fun RespondBar(item: VacancyItem, onFavoriteClick: () -> Unit, onRespond: () -> Unit) {
    val status = item.application?.status
    val isSent = status != null && status != ApplicationStatus.SAVED
    if (isSent && item.vacancy.url.isEmpty()) return // у примера нет сайта, открывать нечего
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shadowElevation = 12.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            GlowButton(
                text = stringResource(
                    if (isSent) R.string.action_open_again else R.string.action_respond,
                ),
                onClick = onRespond,
                modifier = Modifier.weight(1f),
            )
            if (!isSent) FavoriteButton(isFavorite = status != null, onClick = onFavoriteClick)
        }
    }
}

@Composable
private fun RemoveDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.remove_title)) },
        text = { Text(stringResource(R.string.remove_text)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.action_remove)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

/** Этап отклика и личная заметка. */
@Composable
private fun ApplicationBlock(
    application: Application?,
    onStatusClick: (ApplicationStatus) -> Unit,
    onSaveNote: (String) -> Unit,
) {
    val savedNote = application?.note.orEmpty()
    // Ключ savedNote: после сохранения поле начинает с нового текста из базы.
    var note by rememberSaveable(savedNote) { mutableStateOf(savedNote) }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.my_application), style = MaterialTheme.typography.titleMedium)
            if (application != null && application.status != ApplicationStatus.SAVED) {
                StageTrack(application.status)
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                ApplicationStatus.entries.forEach { status ->
                    FilterChip(
                        selected = application?.status == status,
                        onClick = { onStatusClick(status) },
                        label = { Text(stringResource(status.label)) },
                        shape = CircleShape,
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(stringResource(R.string.note)) },
                placeholder = { Text(stringResource(R.string.note_hint)) },
                minLines = 2,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                onClick = { onSaveNote(note) },
                enabled = note.trim() != savedNote,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(stringResource(R.string.action_save_note))
            }
        }
    }
}
