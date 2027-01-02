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

package dev.ohs.fhir.fhirpath.operators

import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import dev.ohs.fhir.fhirpath.asComparableOperands
import dev.ohs.fhir.fhirpath.toEqualCanonicalized
import dev.ohs.fhir.fhirpath.toEquivalentCanonicalized
import dev.ohs.fhir.fhirpath.toFhirPathType
import dev.ohs.fhir.fhirpath.types.FhirPathDate
import dev.ohs.fhir.fhirpath.types.FhirPathDateTime
import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import dev.ohs.fhir.fhirpath.types.FhirPathTime
import dev.ohs.fhir.fhirpath.types.FhirPathTypeResolver

/**
 * See [specification](https://hl7.org/fhirpath/STU3/en/#-equals).
 *
 * The FHIRPath specification states every pair of items must be equal for two collections to be
 * equal. However, it does not explicitly state how to account for item comparison results that are
 * empty sets. This can be interpreted as an inconsistency since this definition does not reduce
 * nicely to the special case of collections with a single item. Consider two collections with a
 * single item in each that are incomparable (returns empty set if compared), if we use the
 * definition of equality for collections, we would conclude the two collections are not equal. But
 * the special case states that an empty set should be returned. This nuance results in inconsistent
 * behaviors in different implementations.
 *
 * In our implementation we choose to treat empty sets as inconclusive, and return an empty set if
 * the equality of two collections cannot be decided.
 *
 * See
 * [discussion](https://chat.fhir.org/#narrow/channel/179266-fhirpath/topic/Collection.20equality/with/540473873).
 * Also see: https://jira.hl7.org/browse/FHIR-53076
 */
internal fun equal(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Boolean? {
  if (left.isEmpty() || right.isEmpty()) {
    return null
  }
  if (left.size != right.size) {
    return false
  }

  val pairwiseComparisons = left.zip(right).map { (l, r) -> itemsEqual(l, r, fhirPathTypeResolver) }
  return when {
    pairwiseComparisons.any { it == false } -> false
    pairwiseComparisons.all { it == true } -> true
    else -> null
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-equivalent). */
internal fun equivalent(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Boolean {
  if (left.isEmpty() && right.isEmpty()) {
    return true
  }
  if (left.isEmpty() || right.isEmpty()) {
    return false
  }
  if (left.size != right.size) {
    return false
  }

  val toBeMatched = right.toMutableList()
  for (item in left) {
    val match =
      toBeMatched.firstOrNull { itemsEquivalent(item, it, fhirPathTypeResolver) } ?: return false
    toBeMatched.remove(match)
  }
  return true
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-equals). */
internal fun itemsEqual(
  left: Any,
  right: Any,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Boolean? {
  val (leftFhirPath, rightFhirPath) =
    (left.toFhirPathType(fhirPathTypeResolver) to right.toFhirPathType(fhirPathTypeResolver))
      .asComparableOperands(fhirPathTypeResolver)

  return when {
    leftFhirPath is String && rightFhirPath is String -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is Int && rightFhirPath is Int -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is Long && rightFhirPath is Long -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathDecimal && rightFhirPath is FhirPathDecimal -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is Boolean && rightFhirPath is Boolean -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathDate && rightFhirPath is FhirPathDate -> {
      leftFhirPath.compareTo(rightFhirPath)?.let { it == 0 }
    }
    leftFhirPath is FhirPathDateTime && rightFhirPath is FhirPathDateTime -> {
      // TODO: Handle equivalent timezones (+00:00 = -00:00 = Z)
      leftFhirPath.compareTo(rightFhirPath)?.let { it == 0 }
    }
    leftFhirPath is FhirPathTime && rightFhirPath is FhirPathTime -> {
      leftFhirPath.compareTo(rightFhirPath)?.let { it == 0 }
    }
    leftFhirPath is FhirPathQuantity && rightFhirPath is FhirPathQuantity -> {
      with(leftFhirPath.toEqualCanonicalized() to rightFhirPath.toEqualCanonicalized()) {
        if (first.unit != second.unit) return null
        return first.value == second.value
      }
    }
    else -> {
      leftFhirPath == rightFhirPath
    }
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-equivalent). */
private fun itemsEquivalent(
  left: Any,
  right: Any,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Boolean {
  val (leftFhirPath, rightFhirPath) =
    (left.toFhirPathType(fhirPathTypeResolver) to right.toFhirPathType(fhirPathTypeResolver))
      .asComparableOperands(fhirPathTypeResolver)

  return when {
    leftFhirPath is String && rightFhirPath is String -> {
      leftFhirPath.normalize() == rightFhirPath.normalize()
    }
    leftFhirPath is Int && rightFhirPath is Int -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is Long && rightFhirPath is Long -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathDecimal && rightFhirPath is FhirPathDecimal -> {
      decimalsEquivalent(leftFhirPath, rightFhirPath)
    }
    leftFhirPath is Boolean && rightFhirPath is Boolean -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathDate && rightFhirPath is FhirPathDate -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathDateTime && rightFhirPath is FhirPathDateTime -> {
      // TODO: Handle timezone conversion
      // TODO: Handle equivalent timezones (+00:00 = -00:00 = Z)
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathTime && rightFhirPath is FhirPathTime -> {
      leftFhirPath == rightFhirPath
    }
    leftFhirPath is FhirPathQuantity && rightFhirPath is FhirPathQuantity -> {
      quantitiesEquivalent(leftFhirPath, rightFhirPath)
    }
    // TODO: Handle implicit conversion from Date to DateTime
    // TODO: Handle implicit conversion from Integer and Decimal to Quantity
    else -> {
      leftFhirPath == rightFhirPath
    }
  }
}

/** Whether both decimals are equal once rounded to the precision of the less precise one. */
private fun decimalsEquivalent(left: FhirPathDecimal, right: FhirPathDecimal): Boolean {
  val minLastDigitPosition =
    minOf(left.bigDecimal.lastDigitPosition, right.bigDecimal.lastDigitPosition)
  return left.bigDecimal.roundToDigitPosition(minLastDigitPosition, DECIMAL_MODE.roundingMode) ==
    right.bigDecimal.roundToDigitPosition(minLastDigitPosition, DECIMAL_MODE.roundingMode)
}

/**
 * See [specification](https://hl7.org/fhirpath/STU3/en/#quantity-equivalence).
 *
 * A value converted to the less granular unit is as precise as the digits the conversion produces.
 */
private fun quantitiesEquivalent(left: FhirPathQuantity, right: FhirPathQuantity): Boolean {
  if (left.toEquivalentCanonicalized().unit != right.toEquivalentCanonicalized().unit) return false
  val scale = maxOf(left.unitScale(), right.unitScale())
  return decimalsEquivalent(left.valueIn(scale, right.value!!), right.valueIn(scale, left.value!!))
}

/** The size of this quantity's unit, in canonical units. */
private fun FhirPathQuantity.unitScale(): FhirPathDecimal =
  FhirPathQuantity(value = FhirPathDecimal.ONE, unit = unit).toEquivalentCanonicalized().value!!

/**
 * This quantity's value in the unit of size [scale], to be compared with [other]. The comparison
 * rounds it at the last digit position of [other] at the finest.
 */
private fun FhirPathQuantity.valueIn(scale: FhirPathDecimal, other: FhirPathDecimal) =
  if (unitScale() == scale) value!!
  else exactQuotient(toEquivalentCanonicalized().value!!, scale, other.bigDecimal.lastDigitPosition)

/**
 * Divides [dividend] by [divisor] for `~`, which then rounds the quotient at [digitPosition] or
 * coarser (see [lastDigitPosition]).
 *
 * Plain decimal division keeps 15 significant digits and rounds the rest, so `~` would round twice
 * and can get the wrong answer. In `2 'g' ~ 1499.999999999999 'mg'` the milligrams are just under
 * 1.5 g, so they should round to 1 g. A 15 digit division gives 1.50000000000000 instead, and that
 * rounds to 2 g.
 *
 * So this keeps the digits down to one place past [digitPosition] and cuts the rest instead of
 * rounding it.
 * - If nothing was cut, the quotient is exact and keeps its own precision, like 4040 mg = 4.04 g.
 * - If digits were cut, a 1 goes after the last kept digit, so 1.499999999999999 becomes 1.41. It
 *   still rounds to 1. The 1 marks that digits are missing, so `~` doesn't treat the quotient as a
 *   short exact number with less precision than it has.
 */
private fun exactQuotient(
  dividend: FhirPathDecimal,
  divisor: FhirPathDecimal,
  digitPosition: Long,
): FhirPathDecimal {
  val n = dividend.bigDecimal
  val d = divisor.bigDecimal
  val digits = maxOf(1, digitPosition + 1 + minOf(0, n.exponent - d.exponent))
  val quotient = n.divide(d, DecimalMode(digits, RoundingMode.TOWARDS_ZERO))
  if (quotient.multiply(d, DecimalMode.DEFAULT) == n) {
    return FhirPathDecimal.fromString(quotient.toPlainString())
  }
  val sticky = BigDecimal.fromIntWithExponent(quotient.signum(), quotient.exponent - digits)
  return FhirPathDecimal.fromBigDecimal(quotient.add(sticky, DecimalMode.DEFAULT))
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#string-equivalence). */
private fun String.normalize() = lowercase().replace(Regex("\\s+"), " ").trim()

/**
 * The last digit position with precision. This is used to round the decimal value to the less
 * precise operand whilst determining equivalence.
 *
 * This value is calculated using `precision` and `exponent` of the [BigDecimal]. For values with
 * non-negative exponent, the last digit position is simply the precision. For values with negative
 * exponent, the last digit position is the precision minus the exponent since there are additional
 * zeros that are not accounted for in the precision, but should be accounted for when calculating
 * the last digit position.
 *
 * For example:
 * - 670 has precision 3, and the last digit position is 3
 * - 6.7 has precision 2, and the last digit position is 2
 * - 0.67 has precision 2, and the last digit position is 3
 * - 0.0067 has precision 2, and the last digit position is 5
 */
private val BigDecimal.lastDigitPosition: Long
  get() {
    return if (exponent >= 0) precision else precision - exponent
  }
