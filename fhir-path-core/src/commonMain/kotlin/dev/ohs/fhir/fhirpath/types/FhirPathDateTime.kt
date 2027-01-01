/*
 * Copyright 2025-2027 Open Health Stack Foundation
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *       http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package dev.ohs.fhir.fhirpath.types

import kotlin.text.get
import kotlin.time.Duration.Companion.hours
import kotlin.time.ExperimentalTime
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.asTimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

public class FhirPathDateTime(
  public val year: Int,
  public val month: Int? = null,
  public val day: Int? = null,
  public val hour: Int? = null,
  public val minute: Int? = null,
  public val second: FhirPathDecimal? = null,
  public val utcOffset: UtcOffset? = null,
) {
  public enum class Precision {
    YEAR,
    MONTH,
    DAY,
    HOUR,
    MINUTE,
    SECOND;

    internal companion object {
      fun fromIntegerPrecision(precision: Int): Precision =
        when (precision) {
          4 -> YEAR
          6 -> MONTH
          8 -> DAY
          10 -> HOUR
          12 -> MINUTE
          else -> if (precision >= 14) SECOND else error("Invalid precision value: $precision")
        }
    }
  }

  public val precision: Precision =
    when {
      second != null -> Precision.SECOND
      minute != null -> Precision.MINUTE
      hour != null -> Precision.HOUR
      day != null -> Precision.DAY
      month != null -> Precision.MONTH
      else -> Precision.YEAR
    }

  /** Returns the character count precision for this DateTime value. */
  internal val integerPrecision: Int
    get() {
      var p = 4
      if (month != null) p += 2
      if (day != null) p += 2
      if (hour != null) p += 2
      if (minute != null) p += 2
      if (second != null) {
        p += 2
        p += second.decimalPlaces.toInt()
      }
      return p
    }

  /**
   * Resolves and validates a target precision parameter for DateTime operations. Returns null if
   * [requestedPrecision] is invalid for a DateTime (must be 4, 6, 8, 10, 12, 14, or > 14).
   */
  internal fun resolvePrecision(requestedPrecision: Int? = null): Int? {
    val resolved = requestedPrecision ?: integerPrecision
    return if (resolved in setOf(4, 6, 8, 10, 12, 14) || resolved > 14) resolved else null
  }

  /**
   * Compares this value with [other] field by field from the year down, after converting both to a
   * common timezone offset. See https://hl7.org/fhirpath/N1/#datetime-equality
   *
   * Returns null when the order is unknown:
   * - one value has a field the other lacks,
   * - exactly one value has a timezone offset, or
   * - two hour values whose offsets are a fraction of an hour apart cover overlapping hours.
   */
  public fun compareTo(other: FhirPathDateTime): Int? {
    // A value with a timezone offset can't be compared with a value without one.
    if ((utcOffset == null) != (other.utcOffset == null)) return null

    // Hours whose offsets are a fraction of an hour apart have no common hour. Compare the hours
    // they cover instead. Overlapping hours give null.
    val offsetGap = (utcOffset?.totalSeconds ?: 0) - (other.utcOffset?.totalSeconds ?: 0)
    if (precision == Precision.HOUR && other.precision == Precision.HOUR && offsetGap % 3600 != 0) {
      val (start, otherStart) = startInstant() to other.startInstant()
      return if ((start - otherStart).absoluteValue < 1.hours) null else start.compareTo(otherStart)
    }

    // Use the offset of the less precise value, so the more precise one keeps all its fields. On a
    // tie, use the smaller offset so that a.compareTo(b) and b.compareTo(a) agree.
    val offset =
      minOf(
          this,
          other,
          compareBy<FhirPathDateTime>({ it.precision }, { it.utcOffset?.totalSeconds }),
        )
        .utcOffset
    val fields = fieldsAt(offset)
    val otherFields = other.fieldsAt(offset)
    for (i in 0 until maxOf(fields.size, otherFields.size)) {
      if (i == fields.size || i == otherFields.size) return null
      compareValues(fields[i], otherFields[i]).let { if (it != 0) return it }
    }
    return 0
  }

  /**
   * Returns the fields of this value at [offset], year first. Seconds and milliseconds are one
   * decimal field.
   */
  @OptIn(ExperimentalTime::class)
  private fun fieldsAt(offset: UtcOffset?): List<Comparable<*>> {
    val fields = listOfNotNull(year, month, day, hour, minute, second)
    if (hour == null || utcOffset == offset) return fields
    val start = startInstant().toLocalDateTime(offset!!.asTimeZone())
    val startFields = listOf(start.year, start.month.number, start.day, start.hour, start.minute)
    return startFields.take(fields.size) + listOfNotNull(second)
  }

  /** Returns the instant this value starts at. A missing minute counts as zero. */
  @OptIn(ExperimentalTime::class)
  private fun startInstant() =
    LocalDateTime(year, month!!, day!!, hour!!, minute ?: 0).toInstant(utcOffset!!)

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is FhirPathDateTime) return false
    return year == other.year &&
      month == other.month &&
      day == other.day &&
      hour == other.hour &&
      minute == other.minute &&
      second == other.second &&
      utcOffset == other.utcOffset
  }

  override fun hashCode(): Int {
    var result = year
    result = 31 * result + (month ?: 0)
    result = 31 * result + (day ?: 0)
    result = 31 * result + (hour ?: 0)
    result = 31 * result + (minute ?: 0)
    result = 31 * result + (second?.hashCode() ?: 0)
    result = 31 * result + (utcOffset?.hashCode() ?: 0)
    return result
  }

  override fun toString(): String =
    "FhirPathDateTime(year=$year, month=$month, day=$day, hour=$hour, minute=$minute, second=$second, utcOffset=$utcOffset)"

  public companion object {
    public fun fromString(string: String): FhirPathDateTime {
      val regex =
        Regex(
          "^" +
            "(?<year>\\d{4})" +
            "(-(?<month>\\d{2})" +
            "(-(?<day>\\d{2})" +
            "(T(?<hour>\\d{2})" +
            "(:(?<minute>\\d{2})" +
            "(:(?<second>\\d{2}(?:\\.\\d+)?))?)?" +
            "(?<offset>Z|[+\\-]\\d{2}:\\d{2})?)?)?)?" +
            "$"
        )

      val match =
        regex.find(string)
          ?: throw IllegalArgumentException("Invalid FHIRPath DateTime format: $string")
      val groups = match.groups

      val year = groups["year"]!!.value.toInt()
      val month = groups["month"]?.value?.toInt()
      val day = groups["day"]?.value?.toInt()
      val hour = groups["hour"]?.value?.toInt()
      val minute = groups["minute"]?.value?.toInt()
      val second = groups["second"]?.value?.let { FhirPathDecimal.fromString(it) }
      val offset = groups["offset"]?.value?.let { UtcOffset.Companion.parse(it) }

      // Use kotlinx.datetime for robust validation of date and time components
      try {
        if (hour != null) {
          LocalDateTime(
            year,
            month!!,
            day!!,
            hour,
            minute ?: 0,
            second?.bigDecimal?.toBigInteger()?.intValue() ?: 0,
          )
        } else if (day != null) {
          LocalDate(year, month!!, day)
        } else if (month != null) {
          YearMonth(year, month)
        }
      } catch (e: Exception) {
        throw IllegalArgumentException("Invalid date or time component in literal: $string", e)
      }

      return FhirPathDateTime(year, month, day, hour, minute, second, offset)
    }
  }
}
