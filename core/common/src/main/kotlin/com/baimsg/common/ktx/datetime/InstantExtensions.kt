package com.baimsg.common.ktx.datetime

/**
 * Create by Baimsg on 2025/4/26
 *
 */

import android.icu.text.MessageFormat
import android.icu.text.RelativeDateTimeFormatter
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import kotlinx.coroutines.delay
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaZoneOffset
import kotlinx.datetime.toLocalDateTime
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.time.Clock.System.now
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinDuration
import kotlin.time.toKotlinInstant

/**
 * 格式化当前本地时间
 * @param offsetHours 偏移小时数
 */
public fun formatCurrentLocalTime(offsetHours: Double): String = DateTimeFormatter.ofPattern("MMMM d, h:mm a").format(
    ZonedDateTime.now(
        UtcOffset(
            hours = offsetHours.toInt(),
            minutes = (offsetHours - offsetHours.toInt()).hours.inWholeMinutes.toInt()
        ).toJavaZoneOffset()
    )
)

/**
 * 等待到下一分钟
 */
public suspend fun delayUntilNextMinute(): Unit = delay(
    now().let { now -> (now + 1.minutes).startOfMinute() - now }
)

public fun LocalDate.previous(dayOfWeek: DayOfWeek): LocalDate = this + DatePeriod(
    days = when {
        this.dayOfWeek.isoDayNumber > dayOfWeek.isoDayNumber ->
            this.dayOfWeek.isoDayNumber - dayOfWeek.isoDayNumber

        this.dayOfWeek.isoDayNumber < dayOfWeek.isoDayNumber ->
            dayOfWeek.isoDayNumber - this.dayOfWeek.isoDayNumber - 7

        else -> 0
    }
)

public fun Instant.plus(
    days: Int = 0,
    weeks: Int = 0,
    months: Int = 0,
    years: Int = 0,
    zone: TimeZone = TimeZone.currentSystemDefault(),
): Instant = toLocalDateTime(zone).let {
    (LocalDate(it.year, it.month, it.day) + DatePeriod(days = days + weeks * 7, months = months, years = years)).atTime(it.time)
}.toInstant(zone)

public fun Instant.startOfMinute(): Instant = toJavaInstant().truncatedTo(ChronoUnit.MINUTES).toKotlinInstant()

public fun Instant.startOfDay(zone: TimeZone = TimeZone.currentSystemDefault()): Instant = toLocalDateTime(zone).date.atStartOfDayIn(zone)

public fun Instant.startOfWeek(zone: TimeZone = TimeZone.currentSystemDefault()): Instant =
    toLocalDateTime(zone).date.previous(DayOfWeek.SUNDAY).atStartOfDayIn(zone)

public fun Instant.startOfMonth(zone: TimeZone = TimeZone.currentSystemDefault()): Instant = toLocalDateTime(zone).let {
    LocalDate(it.year, it.month, 1)
}.atStartOfDayIn(zone)

public fun Instant.startOfYear(zone: TimeZone = TimeZone.currentSystemDefault()): Instant =
    LocalDate(toLocalDateTime(zone).year, 1, 1).atStartOfDayIn(zone)

public fun Instant.monthYear(): String = DateTimeFormatter.ofPattern("MMM yyyy")
    .format(toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime())!!

public fun Instant.dayMonthYear(): String = DateTimeFormatter.ofPattern("MMMM d, yyyy")
    .format(toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime())!!

public fun Instant.dayOfMonth(): String = MessageFormat.format("{0,ordinal}", toLocalDateTime(TimeZone.currentSystemDefault()).day)!!
public fun Instant.day(): Int = toLocalDateTime(TimeZone.currentSystemDefault()).day
public fun Instant.minute(): Int = toLocalDateTime(TimeZone.currentSystemDefault()).minute
public fun Instant.hour(): Int = toLocalDateTime(TimeZone.currentSystemDefault()).hour
public fun Instant.nameOfDayOfWeek(): String = DateTimeFormatter.ofPattern("EEE")
    .format(toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime())!!

public fun Instant.at(
    hour: Int = 0,
    minute: Int = 0,
    second: Int = 0,
    zone: TimeZone = TimeZone.currentSystemDefault()
): Instant = toLocalDateTime(zone)
    .date
    .atTime(LocalTime(hour, minute, second))
    .toInstant(zone)

public fun Instant.format(pattern: String): String = DateTimeFormatter.ofPattern(pattern)
    .format(toLocalDateTime(TimeZone.currentSystemDefault()).toJavaLocalDateTime())

public fun Instant.isToday(zone: TimeZone = TimeZone.currentSystemDefault()): Boolean =
    toLocalDateTime(zone).date == now().toLocalDateTime(zone).date

public fun Instant.isTomorrow(zone: TimeZone = TimeZone.currentSystemDefault()): Boolean = toLocalDateTime(zone).let {
    it.date == ((now() + 1.days).toLocalDateTime(zone).date)
}

public fun Instant.isYesterday(zone: TimeZone = TimeZone.currentSystemDefault()): Boolean = toLocalDateTime(zone).let {
    it.date == ((now() - 1.days).toLocalDateTime(zone).date)
}

public fun Instant.isThisYear(zone: TimeZone = TimeZone.currentSystemDefault()): Boolean =
    toLocalDateTime(zone).year == now().toLocalDateTime(zone).year

public fun Instant.formatDate(): String = format("EEEE, MMMM d")

public fun Instant.formatTime(): String = format("h:mm a")

public fun Instant.formatDateStamp(): String = format("MM/dd")

public fun Instant.timeAgo(): String = Duration.between(
    toJavaInstant(),
    now().toJavaInstant()
).toKotlinDuration().let {
    val formatter = RelativeDateTimeFormatter.getInstance(AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault())

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        when {
            it < 1.minutes -> formatter.format(
                RelativeDateTimeFormatter.Direction.PLAIN,
                RelativeDateTimeFormatter.AbsoluteUnit.NOW
            )

            it < 1.hours -> formatter.format(
                -it.inWholeMinutes.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.MINUTE
            )

            it < 1.days -> formatter.format(
                -it.inWholeHours.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.HOUR
            )

            it < 30.days -> formatter.format(
                -it.inWholeDays.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.DAY
            )

            it < 365.days -> formatter.format(
                -(it.inWholeDays / 30).toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.MONTH
            )

            else -> formatter.format(
                -(it.inWholeDays / 365).toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.YEAR
            )
        }
    } else {
        when {
            it < 1.minutes -> formatter.format(
                RelativeDateTimeFormatter.Direction.PLAIN,
                RelativeDateTimeFormatter.AbsoluteUnit.NOW
            )

            it < 1.hours -> formatter.format(
                it.inWholeMinutes.toDouble(),
                RelativeDateTimeFormatter.Direction.LAST,
                RelativeDateTimeFormatter.RelativeUnit.MINUTES
            )

            it < 1.days -> formatter.format(
                it.inWholeHours.toDouble(),
                RelativeDateTimeFormatter.Direction.LAST,
                RelativeDateTimeFormatter.RelativeUnit.HOURS
            )

            it < 30.days -> formatter.format(
                it.inWholeDays.toDouble(),
                RelativeDateTimeFormatter.Direction.LAST,
                RelativeDateTimeFormatter.RelativeUnit.DAYS
            )

            it < 365.days -> formatter.format(
                (it.inWholeDays / 30).toDouble(),
                RelativeDateTimeFormatter.Direction.LAST,
                RelativeDateTimeFormatter.RelativeUnit.MONTHS
            )

            else -> formatter.format(
                (it.inWholeDays / 365).toDouble(),
                RelativeDateTimeFormatter.Direction.LAST,
                RelativeDateTimeFormatter.RelativeUnit.YEARS
            )
        }
    }
}!!

public fun Instant.timeUntil(): String = Duration.between(
    now().toJavaInstant(),
    toJavaInstant()
).toKotlinDuration().let {
    val formatter = RelativeDateTimeFormatter.getInstance(AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault())

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        when {
            it < 1.minutes -> formatter.format(
                RelativeDateTimeFormatter.Direction.PLAIN,
                RelativeDateTimeFormatter.AbsoluteUnit.NOW
            )

            it < 1.hours -> formatter.format(
                it.inWholeMinutes.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.MINUTE
            )

            it < 1.days -> formatter.format(
                it.inWholeHours.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.HOUR
            )

            it < 30.days -> formatter.format(
                it.inWholeDays.toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.DAY
            )

            it < 365.days -> formatter.format(
                (it.inWholeDays / 30).toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.MONTH
            )

            else -> formatter.format(
                (it.inWholeDays / 365).toDouble(),
                RelativeDateTimeFormatter.RelativeDateTimeUnit.YEAR
            )
        }
    } else {
        when {
            it < 1.minutes -> formatter.format(
                RelativeDateTimeFormatter.Direction.PLAIN,
                RelativeDateTimeFormatter.AbsoluteUnit.NOW
            )

            it < 1.hours -> formatter.format(
                it.inWholeMinutes.toDouble(),
                RelativeDateTimeFormatter.Direction.NEXT,
                RelativeDateTimeFormatter.RelativeUnit.MINUTES
            )

            it < 1.days -> formatter.format(
                it.inWholeHours.toDouble(),
                RelativeDateTimeFormatter.Direction.NEXT,
                RelativeDateTimeFormatter.RelativeUnit.HOURS
            )

            it < 30.days -> formatter.format(
                it.inWholeDays.toDouble(),
                RelativeDateTimeFormatter.Direction.NEXT,
                RelativeDateTimeFormatter.RelativeUnit.DAYS
            )

            it < 365.days -> formatter.format(
                (it.inWholeDays / 30).toDouble(),
                RelativeDateTimeFormatter.Direction.NEXT,
                RelativeDateTimeFormatter.RelativeUnit.MONTHS
            )

            else -> formatter.format(
                (it.inWholeDays / 365).toDouble(),
                RelativeDateTimeFormatter.Direction.NEXT,
                RelativeDateTimeFormatter.RelativeUnit.YEARS
            )
        }
    }
}!!
