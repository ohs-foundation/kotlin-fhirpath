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

package dev.ohs.fhir.fhirpath.operators

import com.ionspin.kotlin.bignum.decimal.DecimalMode
import com.ionspin.kotlin.bignum.decimal.RoundingMode
import com.ionspin.kotlin.bignum.integer.BigInteger
import dev.ohs.fhir.fhirpath.toFhirPathType
import dev.ohs.fhir.fhirpath.types.FhirPathDate
import dev.ohs.fhir.fhirpath.types.FhirPathDateTime
import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import dev.ohs.fhir.fhirpath.types.FhirPathTime
import dev.ohs.fhir.fhirpath.types.FhirPathTypeResolver
import dev.ohs.fhir.fhirpath.types.div
import dev.ohs.fhir.fhirpath.types.minus
import dev.ohs.fhir.fhirpath.types.plus
import dev.ohs.fhir.fhirpath.types.times
import dev.ohs.fhir.fhirpath.types.toFhirPathDecimal
import kotlin.time.ExperimentalTime

internal val DECIMAL_MODE =
  DecimalMode(
    decimalPrecision = 15, // TODO: clarify this with the specification
    roundingMode =
      RoundingMode.ROUND_HALF_AWAY_FROM_ZERO, // See https://jira.hl7.org/browse/FHIR-53159
  )

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-multiplication). */
internal fun multiplication(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "* cannot be called on a collection with more than 1 item"
  }
  val leftItem = left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val rightItem = right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()

  return when {
    leftItem is Int && rightItem is Int ->
      (leftItem.toLong() * rightItem.toLong()).toIntOrNull().toListOrEmpty()
    // At least one operand is Long
    leftItem.isIntOrLong() && rightItem.isIntOrLong() ->
      (leftItem.asBigInteger() * rightItem.asBigInteger()).toLongOrNull().toListOrEmpty()
    // At least one operand is Decimal
    leftItem.isNumeric() && rightItem.isNumeric() ->
      listOf(leftItem.asFhirPathDecimal() * rightItem.asFhirPathDecimal())
    leftItem is FhirPathQuantity && rightItem.isNumeric() ->
      listOf(leftItem * rightItem.asFhirPathDecimal())
    leftItem.isNumeric() && rightItem is FhirPathQuantity ->
      listOf(rightItem * leftItem.asFhirPathDecimal())
    leftItem is FhirPathQuantity && rightItem is FhirPathQuantity ->
      (leftItem * rightItem).toListOrEmpty()
    else -> error("Cannot multiply $leftItem and $rightItem")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-division). */
internal fun division(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "/ cannot be called on a collection with more than 1 item"
  }
  val leftItem = left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val rightItem = right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()

  return when {
    leftItem is FhirPathQuantity && rightItem is FhirPathQuantity ->
      (leftItem / rightItem).toListOrEmpty()
    // Quantity / Number: preserve the quantity's unit
    leftItem is FhirPathQuantity && rightItem.isNumeric() ->
      (leftItem / rightItem.asFhirPathDecimal()).toListOrEmpty()
    // Number / Quantity: implicitly promote the number to unit '1'
    leftItem.isNumeric() && rightItem is FhirPathQuantity ->
      (FhirPathQuantity(value = leftItem.asFhirPathDecimal(), unit = "'1'") / rightItem)
        .toListOrEmpty()
    leftItem.isNumeric() && rightItem.isNumeric() -> {
      val rightDecimal = rightItem.asFhirPathDecimal()
      if (rightDecimal.isZero()) emptyList()
      else listOf(leftItem.asFhirPathDecimal() / rightDecimal)
    }
    else -> error("Operand of division must be a number or Quantity")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-addition). */
@OptIn(ExperimentalTime::class)
internal fun addition(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "+ cannot be called on a collection with more than 1 item"
  }
  val leftItem = left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val rightItem = right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()

  return when {
    leftItem is Int && rightItem is Int ->
      (leftItem.toLong() + rightItem.toLong()).toIntOrNull().toListOrEmpty()
    // At least one operand is Long
    leftItem.isIntOrLong() && rightItem.isIntOrLong() ->
      (leftItem.asBigInteger() + rightItem.asBigInteger()).toLongOrNull().toListOrEmpty()
    // At least one operand is Decimal
    leftItem.isNumeric() && rightItem.isNumeric() ->
      listOf(leftItem.asFhirPathDecimal() + rightItem.asFhirPathDecimal())
    leftItem is String && rightItem is String -> listOf(leftItem + rightItem)
    leftItem is FhirPathQuantity && rightItem is FhirPathQuantity ->
      (leftItem + rightItem).toListOrEmpty()
    // Mixed Quantity + Number: implicitly promote the number to unit '1'
    leftItem is FhirPathQuantity && rightItem.isNumeric() ->
      (leftItem + FhirPathQuantity(value = rightItem.asFhirPathDecimal(), unit = "'1'"))
        .toListOrEmpty()
    leftItem.isNumeric() && rightItem is FhirPathQuantity ->
      (FhirPathQuantity(value = leftItem.asFhirPathDecimal(), unit = "'1'") + rightItem)
        .toListOrEmpty()
    leftItem is FhirPathDate && rightItem is FhirPathQuantity -> listOf(leftItem + rightItem)
    leftItem is FhirPathDateTime && rightItem is FhirPathQuantity -> listOf(leftItem + rightItem)
    leftItem is FhirPathTime && rightItem is FhirPathQuantity -> listOf(leftItem + rightItem)
    else -> error("Cannot add $leftItem and $rightItem")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#--subtraction). */
internal fun subtraction(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "- cannot be called on a collection with more than 1 item"
  }
  val leftItem = left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val rightItem = right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()

  return when {
    leftItem is Int && rightItem is Int ->
      (leftItem.toLong() - rightItem.toLong()).toIntOrNull().toListOrEmpty()
    // At least one operand is Long
    leftItem.isIntOrLong() && rightItem.isIntOrLong() ->
      (leftItem.asBigInteger() - rightItem.asBigInteger()).toLongOrNull().toListOrEmpty()
    // At least one operand is Decimal
    leftItem.isNumeric() && rightItem.isNumeric() ->
      listOf(leftItem.asFhirPathDecimal() - rightItem.asFhirPathDecimal())
    leftItem is FhirPathQuantity && rightItem is FhirPathQuantity ->
      (leftItem - rightItem).toListOrEmpty()
    // Mixed Quantity - Number: implicitly promote the number to unit '1'
    leftItem is FhirPathQuantity && rightItem.isNumeric() ->
      (leftItem - FhirPathQuantity(value = rightItem.asFhirPathDecimal(), unit = "'1'"))
        .toListOrEmpty()
    leftItem.isNumeric() && rightItem is FhirPathQuantity ->
      (FhirPathQuantity(value = leftItem.asFhirPathDecimal(), unit = "'1'") - rightItem)
        .toListOrEmpty()
    leftItem is FhirPathDate && rightItem is FhirPathQuantity -> listOf(leftItem - rightItem)
    leftItem is FhirPathDateTime && rightItem is FhirPathQuantity -> listOf(leftItem - rightItem)
    leftItem is FhirPathTime && rightItem is FhirPathQuantity -> listOf(leftItem - rightItem)
    else -> error("Cannot subtract $rightItem from $leftItem")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#div). */
internal fun div(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> =
  divOrMod("div", left, right, fhirPathTypeResolver) { (quotient, _) -> quotient }

/** See [specification](https://hl7.org/fhirpath/STU3/en/#mod). */
internal fun mod(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> =
  divOrMod("mod", left, right, fhirPathTypeResolver) { (_, remainder) -> remainder }

/** See [specification](https://hl7.org/fhirpath/STU3/en/#-string-concatenation). */
internal fun concat(
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "& cannot be called on a collection with more than 1 item"
  }

  val leftString = (left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) as String?) ?: ""
  val rightString = (right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) as String?) ?: ""
  return listOf(leftString + rightString)
}

private fun divOrMod(
  operator: String,
  left: Collection<Any>,
  right: Collection<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
  selectResult: (Pair<FhirPathDecimal, FhirPathDecimal>) -> FhirPathDecimal,
): Collection<Any> {
  check(left.size <= 1 && right.size <= 1) {
    "$operator cannot be called on a collection with more than 1 item"
  }
  val leftItem = left.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val rightItem = right.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  if (!leftItem.isNumeric() || !rightItem.isNumeric()) {
    error("Operand of $operator must be a number")
  }
  val rightDecimal = rightItem.asFhirPathDecimal()
  if (rightDecimal.isZero()) return emptyList()

  val result = selectResult(leftItem.asFhirPathDecimal().divideAndRemainder(rightDecimal))
  if (leftItem is Int && rightItem is Int) return listOf(result.intValue())
  if (leftItem.isIntOrLong() && rightItem.isIntOrLong()) return listOf(result.longValue())
  return listOf(result)
}

private val LONG_RANGE = BigInteger.fromLong(Long.MIN_VALUE)..BigInteger.fromLong(Long.MAX_VALUE)

private fun Any.isIntOrLong(): Boolean = this is Int || this is Long

private fun Any.isNumeric(): Boolean = this is Int || this is Long || this is FhirPathDecimal

private fun Any.asBigInteger(): BigInteger =
  when (this) {
    is Int -> BigInteger.fromInt(this)
    is Long -> BigInteger.fromLong(this)
    else -> error("Expected Int or Long, got $this")
  }

private fun Any.asFhirPathDecimal(): FhirPathDecimal =
  when (this) {
    is Int -> toFhirPathDecimal()
    is Long -> toFhirPathDecimal()
    is FhirPathDecimal -> this
    else -> error("Expected numeric value, got $this")
  }

/**
 * Converts to [Int], or `null` on overflow so the operation returns empty as required by the
 * [specification](https://hl7.org/fhirpath/STU3/en/#math-1).
 */
private fun Long.toIntOrNull(): Int? = if (this in Int.MIN_VALUE..Int.MAX_VALUE) toInt() else null

/**
 * Converts to [Long], or `null` on overflow so the operation returns empty as required by the
 * [specification](https://hl7.org/fhirpath/STU3/en/#math-1).
 */
private fun BigInteger.toLongOrNull(): Long? = if (this in LONG_RANGE) longValue() else null

private fun Any?.toListOrEmpty(): Collection<Any> = if (this != null) listOf(this) else emptyList()
