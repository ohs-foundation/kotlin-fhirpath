/*
 * Copyright 2026 Open Health Stack Foundation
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
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import dev.ohs.fhir.fhirpath.decimalPlaces
import dev.ohs.fhir.fhirpath.operators.DECIMAL_MODE
import dev.ohs.fhir.fhirpath.toBigDecimalPreservingScale
import dev.ohs.fhir.fhirpath.toPlainStringPreservingDecimalPlaces

/**
 * The internal representation of the FHIRPath `System.Decimal` type.
 *
 * Like [FhirPathDate], [FhirPathDateTime] and [FhirPathTime], this is the engine's own type rather
 * than the model's: kotlin-fhir ships a separate `FhirDecimal` class per FHIR version, and the
 * version neutral engine converts each of them at the boundary through its wire string, exactly as
 * it does for dates. It mirrors `FhirDecimal`: a precision preserving number backed by an ionspin
 * [BigDecimal] that is kept internal, so trailing zeros survive (`1.50` has two decimal places).
 *
 * Division uses FHIRPath's [DECIMAL_MODE] so non-terminating quotients round instead of throwing.
 */
public class FhirPathDecimal private constructor(internal val bigDecimal: BigDecimal) :
  Comparable<FhirPathDecimal> {

  /** Digits to the right of the decimal point, including trailing zeros. */
  public val decimalPlaces: Long
    get() = bigDecimal.decimalPlaces

  internal operator fun plus(other: FhirPathDecimal) =
    FhirPathDecimal(bigDecimal + other.bigDecimal)

  internal operator fun minus(other: FhirPathDecimal) =
    FhirPathDecimal(bigDecimal - other.bigDecimal)

  internal operator fun times(other: FhirPathDecimal) =
    FhirPathDecimal(bigDecimal * other.bigDecimal)

  internal operator fun div(other: FhirPathDecimal) =
    FhirPathDecimal(bigDecimal.divide(other.bigDecimal, DECIMAL_MODE))

  internal operator fun unaryMinus() = FhirPathDecimal(-bigDecimal)

  internal fun divideAndRemainder(other: FhirPathDecimal): Pair<FhirPathDecimal, FhirPathDecimal> {
    // ionspin's BigDecimal.divrem does not truncate to a whole-number quotient (e.g. 5.5 divrem 0.7
    // produces 7.8 and 0.04 instead of 7 and 0.6), so scale both operands to BigInteger first.
    val scaleFactor =
      BigDecimal.fromIntWithExponent(
        1,
        maxOf(bigDecimal.decimalPlaces, other.bigDecimal.decimalPlaces),
      )
    val quotient =
      BigDecimal.fromBigInteger(
        (bigDecimal * scaleFactor).toBigInteger() / (other.bigDecimal * scaleFactor).toBigInteger()
      )
    val remainder = bigDecimal - quotient * other.bigDecimal
    return FhirPathDecimal(quotient) to FhirPathDecimal(remainder)
  }

  internal fun isZero() = bigDecimal.isZero()

  internal fun abs() = FhirPathDecimal(bigDecimal.abs())

  internal fun ceil() = FhirPathDecimal(bigDecimal.ceil())

  internal fun floor() = FhirPathDecimal(bigDecimal.floor())

  internal fun truncate() = FhirPathDecimal(BigDecimal.fromBigInteger(bigDecimal.toBigInteger()))

  internal fun round(decimalPlaces: Long, roundingMode: RoundingMode) =
    FhirPathDecimal(bigDecimal.roundToDigitPositionAfterDecimalPoint(decimalPlaces, roundingMode))

  public fun intValue(): Int = bigDecimal.intValue()

  public fun longValue(): Long = bigDecimal.longValue()

  public fun doubleValue(): Double = bigDecimal.doubleValue()

  override fun compareTo(other: FhirPathDecimal): Int = bigDecimal.compareTo(other.bigDecimal)

  /** Numeric equality, so `1.0 = 1.00` as the specification requires. */
  override fun equals(other: Any?): Boolean =
    other is FhirPathDecimal && bigDecimal == other.bigDecimal

  override fun hashCode(): Int = bigDecimal.hashCode()

  /** The plain decimal text with its decimal places preserved, e.g. `1.50`. */
  override fun toString(): String = bigDecimal.toPlainStringPreservingDecimalPlaces()

  public companion object {
    public val ZERO: FhirPathDecimal = FhirPathDecimal(BigDecimal.ZERO)
    public val ONE: FhirPathDecimal = FhirPathDecimal(BigDecimal.ONE)

    /** Parses a decimal string, preserving its decimal places (`"1.50"` keeps two). */
    public fun fromString(string: String): FhirPathDecimal =
      FhirPathDecimal(string.toBigDecimalPreservingScale())

    internal fun fromBigDecimal(bigDecimal: BigDecimal): FhirPathDecimal =
      FhirPathDecimal(bigDecimal)

    public fun fromInt(int: Int): FhirPathDecimal = FhirPathDecimal(BigDecimal.fromInt(int))

    public fun fromLong(long: Long): FhirPathDecimal = FhirPathDecimal(BigDecimal.fromLong(long))

    public fun fromDouble(double: Double): FhirPathDecimal =
      FhirPathDecimal(BigDecimal.fromDouble(double))
  }
}

internal fun Int.toFhirPathDecimal(): FhirPathDecimal = FhirPathDecimal.fromInt(this)

internal fun Long.toFhirPathDecimal(): FhirPathDecimal = FhirPathDecimal.fromLong(this)

internal fun Double.toFhirPathDecimal(): FhirPathDecimal = FhirPathDecimal.fromDouble(this)
