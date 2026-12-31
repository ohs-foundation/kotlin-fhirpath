/*
 * Copyright 2025-2026 Open Health Stack Foundation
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

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.toBigDecimal
import kotlin.text.get
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.YearMonth
import kotlinx.datetime.toInstant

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

  @OptIn(ExperimentalTime::class)
  public fun compareTo(other: FhirPathDateTime): Int? {
    // A value with a timezone offset cannot be compared to a value without a timezone offset
    if ((utcOffset == null) != (other.utcOffset == null)) {
      return null
    }

    if (precision == Precision.SECOND && other.precision == Precision.SECOND) {
      return toInstant().compareTo(other.toInstant())
    }

    // Partial date times with timezone offsets cannot be compared
    // See
    // https://github.com/google/kotlin-fhirpath/tree/main?tab=readme-ov-file#timezone-offset-in-date-time-values
    if (utcOffset != null) return null

    year.compareTo(other.year).let { if (it != 0) return it }

    if ((month == null) != (other.month == null)) return null
    month?.compareTo(other.month!!)?.let { if (it != 0) return it }

    if ((day == null) != (other.day == null)) return null
    day?.compareTo(other.day!!)?.let { if (it != 0) return it }

    if ((hour == null) != (other.hour == null)) return null
    hour?.compareTo(other.hour!!)?.let { if (it != 0) return it }

    if ((minute == null) != (other.minute == null)) return null
    minute?.compareTo(other.minute!!)?.let { if (it != 0) return it }

    if ((second == null) != (other.second == null)) return null
    return 0 // Precision.SECOND is already covered above
  }

  /**
   * Converts the DateTime to an Instant, assuming a zero timezone offset.
   *
   * This function is used to compare two values with explicit timezone offsets, or two values
   * without timezone offsets. In the former case, no timezone offset will be assumed in this
   * function; in the latter case, the same timezone offset will be assumed, producing correct
   * comparison result.
   */
  @OptIn(ExperimentalTime::class)
  private fun toInstant(): Instant {
    val secondBigDecimal = second!!.bigDecimal
    val wholeSecond = secondBigDecimal.toBigInteger()
    val nanoSecond =
      ((secondBigDecimal - BigDecimal.fromBigInteger(wholeSecond)) * 1_000_000_000.toBigDecimal())
        .toBigInteger()
        .intValue()
    return LocalDateTime(year, month!!, day!!, hour!!, minute!!, wholeSecond.intValue(), nanoSecond)
      .toInstant(utcOffset ?: UtcOffset.ZERO)
  }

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
