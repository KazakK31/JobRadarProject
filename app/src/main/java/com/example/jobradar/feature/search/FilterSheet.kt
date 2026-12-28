package com.example.jobradar.feature.search

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.jobradar.R
import com.example.jobradar.model.Level
import com.example.jobradar.model.TENGE
import com.example.jobradar.model.VacancyFilter
import com.example.jobradar.ui.currencySign
import com.example.jobradar.ui.label

/** Панель фильтров. Изменения применяются только по кнопке «Показать». */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    filter: VacancyFilter,
    onApply: (VacancyFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    var salary by rememberSaveable { mutableStateOf(filter.minSalary?.toString().orEmpty()) }
    var maxSalary by rememberSaveable { mutableStateOf(filter.maxSalary?.toString().orEmpty()) }
    var onlyWithSalary by rememberSaveable { mutableStateOf(filter.onlyWithSalary) }
    var onlyKazakhstan by rememberSaveable { mutableStateOf(filter.onlyKazakhstan) }
    var level by rememberSaveable { mutableStateOf(filter.level) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.filters), style = MaterialTheme.typography.titleLarge)

            SalaryField(salary, { salary = it }, R.string.filter_salary, R.string.filter_salary_help)
            SalaryField(
                maxSalary, { maxSalary = it }, R.string.filter_max, R.string.filter_max_help,
            )

            SwitchRow(R.string.filter_only_salary, onlyWithSalary) { onlyWithSalary = it }
            SwitchRow(R.string.filter_kazakhstan, onlyKazakhstan) { onlyKazakhstan = it }

            Text(stringResource(R.string.filter_level), style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                Level.entries.forEach { option ->
                    FilterChip(
                        selected = level == option,
                        onClick = { level = if (level == option) null else option },
                        label = { Text(stringResource(option.label)) },
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { onApply(VacancyFilter.NONE.copy(sortBySalary = filter.sortBySalary)) }) {
                    Text(stringResource(R.string.action_reset_filters))
                }
                Button(
                    onClick = {
                        onApply(
                            VacancyFilter(
                                minSalary = salary.toIntOrNull()?.takeIf { it > 0 },
                                maxSalary = maxSalary.toIntOrNull()?.takeIf { it > 0 },
                                onlyWithSalary = onlyWithSalary,
                                level = level,
                                onlyKazakhstan = onlyKazakhstan,
                                sortBySalary = filter.sortBySalary,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(R.string.action_show))
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(@StringRes title: Int, isOn: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Нажать можно на всю строку, а не только на переключатель.
        modifier = Modifier.toggleable(value = isOn, role = Role.Switch, onValueChange = onChange),
    ) {
        Text(stringResource(title), modifier = Modifier.weight(1f))
        Switch(checked = isOn, onCheckedChange = null)
    }
}

@Composable
private fun SalaryField(
    value: String,
    onChange: (String) -> Unit,
    @StringRes title: Int,
    @StringRes help: Int,
) {
    OutlinedTextField(
        value = value,
        // Только цифры и не больше 8 знаков, чтобы число поместилось в Int.
        onValueChange = { text -> onChange(text.filter { it in '0'..'9' }.take(8)) },
        label = { Text(stringResource(title)) },
        suffix = { Text(currencySign(TENGE)) },
        supportingText = { Text(stringResource(help)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}
