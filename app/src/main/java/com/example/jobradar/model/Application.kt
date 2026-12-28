package com.example.jobradar.model

import java.time.Instant

/** Этапы отклика. Порядок важен: по нему рисуется шкала на карточке. */
enum class ApplicationStatus { SAVED, APPLIED, INTERVIEW, OFFER, REJECTED }

data class Application(
    val status: ApplicationStatus,
    val note: String,
    val updatedAt: Instant,
)
