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

import dev.ohs.fhir.fhirpath.InternalFhirPathApi
import dev.ohs.fhir.fhirpath.createSecondBigDecimal
import kotlinx.datetime.LocalTime

public class FhirPathTime(
  public val hour: Int,
  public val minute: Int? = null,
  public val second: FhirPathDecimal? = null,
) {
  public enum class Precision {
    HOUR,
    MINUTE,
    SECOND;

    internal companion object {
      fun fromIntegerPrecision(precision: Int): Precision =
        when (precision) {
          2 -> HOUR
          4 -> MINUTE
          else -> if (precision >= 6) SECOND else error("Invalid precision value: $precision")
        }
    }
  }

  public val precision: Precision =
    when {
      second != null -> Precision.SECOND
      minute != null -> Precision.MINUTE
      else -> Precision.HOUR
    }

  /** Returns the character count precision for this Time value. */
  internal val integerPrecision: Int
    get() {
      var p = 2
      if (minute != null) p += 2
      if (second != null) {
        p += 2
        p += second.decimalPlaces.toInt()
      }
      return p
    }

  /**
   * Resolves and validates a target precision parameter for Time operations. Returns null if
   * [requestedPrecision] is invalid for a Time (must be 2, 4, 6, or > 6).
   */
  internal fun resolvePrecision(requestedPrecision: Int? = null): Int? {
    val resolved = requestedPrecision ?: integerPrecision
    return if (resolved in setOf(2, 4, 6) || resolved > 6) resolved else null
  }

  public fun compareTo(other: FhirPathTime): Int? {
    hour.compareTo(other.hour).let { if (it != 0) return it }

    if ((minute == null) != (other.minute == null)) return null
    minute?.compareTo(other.minute!!)?.let { if (it != 0) return it }

    if ((second == null) != (other.second == null)) return null
    second?.compareTo(other.second!!)?.let { if (it != 0) return it }

    return 0
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is FhirPathTime) return false
    return hour == other.hour && minute == other.minute && second == other.second
  }

  override fun hashCode(): Int {
    var result = hour
    result = 31 * result + (minute ?: 0)
    result = 31 * result + (second?.hashCode() ?: 0)
    return result
  }

  override fun toString(): String = "FhirPathTime(hour=$hour, minute=$minute, second=$second)"

  public companion object {
    public fun fromString(string: String): FhirPathTime {
      val regex =
        Regex(
          "^" +
            "(?<hour>\\d{2})" +
            "(:(?<minute>\\d{2}))?" +
            "(:(?<second>\\d{2}(\\.\\d+)?))?" +
            "$"
        )

      val match =
        regex.find(string)
          ?: throw IllegalArgumentException("Invalid FHIRPath Time format: $string")
      val groups = match.groups

      val hour = groups["hour"]!!.value.toInt()
      val minute = groups["minute"]?.value?.toInt()
      val second = groups["second"]?.value?.let { FhirPathDecimal.fromString(it) }

      // Use kotlinx.LocalTime to validate the time components
      try {
        LocalTime(hour, minute ?: 0, second?.bigDecimal?.toBigInteger()?.intValue() ?: 0)
      } catch (e: Exception) {
        throw IllegalArgumentException("Invalid time component in literal: $string", e)
      }
      return FhirPathTime(hour, minute, second)
    }

    @InternalFhirPathApi
    public fun fromLocalTime(localTime: LocalTime): FhirPathTime =
      FhirPathTime(
        hour = localTime.hour,
        minute = localTime.minute,
        second =
          FhirPathDecimal.fromBigDecimal(
            createSecondBigDecimal(localTime.second, localTime.nanosecond)
          ),
      )
  }
}
