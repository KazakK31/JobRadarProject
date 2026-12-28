package com.example.jobradar.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import com.example.jobradar.model.VacancyItem

/**
 * Карточка вакансии: название, зарплата, компания, метки и кнопка отклика.
 * Сердечко и кнопка появляются, только если экран передал для них действие.
 */
@Composable
fun VacancyCard(
    item: VacancyItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFavoriteClick: (() -> Unit)? = null,
    onRespond: (() -> Unit)? = null,
) {
    val vacancy = item.vacancy
    val status = item.application?.status
    val isSent = status != null && status != ApplicationStatus.SAVED
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = vacancy.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (onFavoriteClick != null && !isSent) {
                FavoriteButton(
                    isFavorite = item.application != null,
                    // Вакансию с заметкой одним касанием не удаляем, а открываем.
                    onClick = {
                        if (item.application?.note.isNullOrEmpty()) onFavoriteClick() else onClick()
                    },
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        SalaryText(vacancy.salary)
        CompanyRow(vacancy)
        VacancyTags(vacancy)
        if (status != null && isSent) StageTrack(status)
        item.application?.note?.ifEmpty { null }?.let { NoteText(it) }
        if (onRespond != null && !isSent) {
            Button(
                onClick = onRespond,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.action_respond))
            }
        }
    }
}

@Composable
fun SalaryText(salary: Salary?, modifier: Modifier = Modifier) {
    Text(
        text = salaryText(salary),
        style = if (salary != null) {
            MaterialTheme.typography.headlineSmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = if (salary != null) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier,
    )
}

@Composable
fun CompanyRow(vacancy: Vacancy) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CompanyLogo(vacancy)
        Column {
            Text(
                text = vacancy.company.ifBlank { stringResource(R.string.company_unknown) },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = listOfNotNull(
                    locationText(vacancy.locations),
                    dayText(vacancy.publishedAt),
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Метки переносятся на новую строку, если не помещаются. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VacancyTags(vacancy: Vacancy) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (vacancy.source == SourceId.EXAMPLES) Tag(stringResource(R.string.tag_example))
        vacancy.level?.let { Tag(stringResource(it.label)) }
        if (vacancy.isRemote) Tag(stringResource(R.string.tag_remote))
        if (vacancy.forKazakhstan && vacancy.source == SourceId.HIMALAYAS) Tag(stringResource(R.string.tag_kazakhstan), isAccent = true)
    }
}

@Composable
private fun Tag(text: String, isAccent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = if (isAccent) colors.onTertiaryContainer else colors.onSurfaceVariant,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(if (isAccent) colors.tertiaryContainer else colors.surfaceVariant)
            .padding(horizontal = 9.dp, vertical = 5.dp),
    )
}

@Composable
private fun NoteText(note: String) {
    Text(
        text = note,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun FavoriteButton(isFavorite: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = stringResource(
                if (isFavorite) R.string.action_saved else R.string.action_save,
            ),
            tint = if (isFavorite) {
                Rose
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

/**
 * Шкала отклика: отправлен → интервью → оффер. Светящаяся полоса заполняется по этапам.
 * Отказ закрашивает её розовым.
 */
@Composable
fun StageTrack(status: ApplicationStatus, modifier: Modifier = Modifier) {
    val isRejected = status == ApplicationStatus.REJECTED
    val stages = listOf(
        ApplicationStatus.APPLIED,
        ApplicationStatus.INTERVIEW,
        ApplicationStatus.OFFER,
    )
    val progress = if (isRejected) 1f else (stages.indexOf(status) + 1) / stages.size.toFloat()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(MaterialTheme.shapes.small)
                    .background(if (isRejected) SolidColor(Rose) else GlowBrush),
            )
        }
        if (isRejected) {
            Text(stringResource(status.label), style = MaterialTheme.typography.labelMedium, color = Rose)
        } else {
            Row {
                stages.forEach { stage ->
                    Text(
                        text = stringResource(stage.label),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stage == status) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.outline
                        },
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** Пока вакансии загружаются, видны мерцающие заготовки карточек. */
@Composable
fun LoadingCard(modifier: Modifier = Modifier) {
    val loadingText = stringResource(R.string.loading)
    val alpha by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha",
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(20.dp)
            .alpha(alpha)
            .semantics { contentDescription = loadingText },
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Bone(widthPart = 0.8f, height = 18.dp)
        Bone(widthPart = 0.5f, height = 26.dp)
        Bone(widthPart = 0.65f, height = 44.dp)
    }
}

@Composable
fun LoadingCards(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) { LoadingCard() }
    }
}

@Composable
private fun Bone(widthPart: Float, height: Dp) {
    Box(
        Modifier
            .fillMaxWidth(widthPart)
            .height(height)
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/** Сообщение: ошибка, пустой список, подсказка. */
@Composable
fun MessageView(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp),
        )
        if (actionLabel != null) {
            Button(onClick = onAction, modifier = Modifier.padding(top = 8.dp)) {
                Text(actionLabel)
            }
        }
    }
}
