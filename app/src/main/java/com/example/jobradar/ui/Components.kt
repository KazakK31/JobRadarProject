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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = vacancy.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    SalaryText(vacancy.salary)
                }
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
            CompanyRow(vacancy)
            VacancyTags(vacancy)
            if (status != null && isSent) StageTrack(status)
            item.application?.note?.ifEmpty { null }?.let { NoteText(it) }
            if (onRespond != null && !isSent) {
                Button(onClick = onRespond, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.action_respond))
                }
            }
        }
    }
}

@Composable
fun SalaryText(salary: Salary?, modifier: Modifier = Modifier) {
    Text(
        text = salaryText(salary),
        style = if (salary != null) {
            MaterialTheme.typography.titleLarge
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
    val locale = LocalConfiguration.current.locales[0]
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
                    vacancy.locations.joinToString(", ") { translateCountry(it, locale) }.ifBlank { stringResource(R.string.location_anywhere) },
                    vacancy.publishedAt?.toDay(),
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
    if (vacancy.level == null && !vacancy.isRemote && !vacancy.forKazakhstan) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        vacancy.level?.let { Tag(stringResource(it.label)) }
        if (vacancy.isRemote) Tag(stringResource(R.string.tag_remote))
        if (vacancy.forKazakhstan) Tag(stringResource(R.string.tag_kazakhstan), isAccent = true)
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
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outline
            },
        )
    }
}

/** Шкала отклика: отклик отправлен → интервью → оффер. Отказ красит её в красный. */
@Composable
fun StageTrack(status: ApplicationStatus, modifier: Modifier = Modifier) {
    val isRejected = status == ApplicationStatus.REJECTED
    val stages = listOf(
        ApplicationStatus.APPLIED,
        ApplicationStatus.INTERVIEW,
        ApplicationStatus.OFFER,
    )
    val activeColor =
        if (isRejected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            stages.forEach { stage ->
                val isPassed = isRejected || stage.ordinal <= status.ordinal
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPassed) activeColor else MaterialTheme.colorScheme.surfaceVariant,
                        ),
                )
            }
        }
        Text(
            text = stringResource(status.label),
            style = MaterialTheme.typography.labelLarge,
            color = activeColor,
        )
    }
}

/** Пока вакансии загружаются, видны мерцающие заготовки карточек. */
@Composable
fun LoadingCards(modifier: Modifier = Modifier) {
    val loadingText = stringResource(R.string.loading)
    val alpha by rememberInfiniteTransition(label = "loading").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "alpha",
    )
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .semantics { contentDescription = loadingText },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(4) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .alpha(alpha),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Bone(widthPart = 0.8f, height = 18.dp)
                    Bone(widthPart = 0.5f, height = 24.dp)
                    Bone(widthPart = 0.65f, height = 40.dp)
                }
            }
        }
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

@Composable
fun LoadingView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        CircularProgressIndicator()
        Text(stringResource(R.string.loading), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Одно сообщение на весь экран: ошибка, пустой список, подсказка. */
@Composable
fun MessageView(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(32.dp),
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
