package com.baimsg.database.converters

import androidx.room.TypeConverter
import com.baimsg.common.data.defaultJson
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Date
import kotlin.time.Instant

/**
 * Create by Baimsg on 2023/4/18
 *
 **/
internal object BaseTypeConverter {

    private val localDateFormat = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    private val JSON by lazy {
        defaultJson()
    }

    @TypeConverter
    fun toLocalDateTime(value: String): LocalDateTime = when (value.isBlank()) {
        true -> LocalDateTime.now()
        else -> LocalDateTime.parse(value, localDateFormat)
    }

    @TypeConverter
    fun fromLocalDateTime(value: LocalDateTime): String = localDateFormat.format(value)

    @TypeConverter
    fun toDate(timestamp: Long): Date = Date(timestamp)

    @TypeConverter
    fun toTimestamp(date: Date): Long = date.time

    @TypeConverter
    fun instantToLong(value: Instant): Long = value.toEpochMilliseconds()

    @TypeConverter
    fun longToInstant(value: Long): Instant = Instant.fromEpochMilliseconds(value)

    @TypeConverter
    fun stringToStrings(value: String): List<String> =
        JSON.decodeFromString(ListSerializer(String.serializer()), value)

    @TypeConverter
    fun stringsToString(value: List<String>): String =
        JSON.encodeToString(ListSerializer(String.serializer()), value)

}
