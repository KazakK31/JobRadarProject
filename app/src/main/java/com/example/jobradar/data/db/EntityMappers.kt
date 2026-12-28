package com.example.jobradar.data.db

import com.example.jobradar.model.Application
import com.example.jobradar.model.ApplicationStatus
import com.example.jobradar.model.Level
import com.example.jobradar.model.Salary
import com.example.jobradar.model.SourceId
import com.example.jobradar.model.Vacancy
import java.time.Instant

private const val SEPARATOR = "|"

fun Vacancy.toEntity() = VacancyEntity(
    id = id,
    source = source.name,
    title = title,
    company = company,
    logoUrl = logoUrl,
    location = locations.joinToString(SEPARATOR),
    description = description,
    salaryFrom = salary?.from,
    salaryTo = salary?.to,
    currency = salary?.currency,
    level = level?.name,
    isRemote = isRemote,
    forKazakhstan = forKazakhstan,
    url = url,
    publishedAt = publishedAt?.toEpochMilli(),
    expiresAt = expiresAt?.toEpochMilli(),
)

fun VacancyEntity.toModel() = Vacancy(
    id = id,
    source = SourceId.valueOf(source),
    title = title,
    company = company,
    logoUrl = logoUrl,
    locations = location.split(SEPARATOR).filter { it.isNotBlank() },
    description = description,
    salary = currency?.let { Salary(salaryFrom, salaryTo, it) },
    level = level?.let(Level::valueOf),
    isRemote = isRemote,
    forKazakhstan = forKazakhstan,
    url = url,
    publishedAt = publishedAt?.let(Instant::ofEpochMilli),
    expiresAt = expiresAt?.let(Instant::ofEpochMilli),
)

fun ApplicationEntity.toModel() = Application(
    status = ApplicationStatus.valueOf(status),
    note = note,
    updatedAt = Instant.ofEpochMilli(updatedAt),
)
