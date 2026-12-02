package com.example.andari.ui.diseno

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.dateWithTimeIntervalSince1970
import kotlin.time.Instant

actual fun formatoFecha(fecha: Instant): String =
    NSDateFormatter().apply { dateFormat = "dd/MM/yyyy" }
        .stringFromDate(NSDate.dateWithTimeIntervalSince1970(fecha.toEpochMilliseconds() / 1000.0))
