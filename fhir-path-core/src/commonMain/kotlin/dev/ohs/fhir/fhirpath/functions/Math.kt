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

package dev.ohs.fhir.fhirpath.functions

import dev.ohs.fhir.fhirpath.operators.DECIMAL_MODE
import dev.ohs.fhir.fhirpath.toFhirPathType
import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import dev.ohs.fhir.fhirpath.types.FhirPathTypeResolver
import dev.ohs.fhir.fhirpath.types.abs
import dev.ohs.fhir.fhirpath.types.ceil
import dev.ohs.fhir.fhirpath.types.floor
import dev.ohs.fhir.fhirpath.types.round
import dev.ohs.fhir.fhirpath.types.toFhirPathDecimal
import dev.ohs.fhir.fhirpath.types.truncate
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

/** See [specification](https://hl7.org/fhirpath/STU3/en/#abs--integer--long--decimal--quantity). */
internal fun Collection<Any>.abs(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "abs() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  return when (value) {
    is Int -> listOf(abs(value))
    is Long -> listOf(abs(value))
    is FhirPathDecimal -> listOf(value.abs())
    is FhirPathQuantity -> listOf(value.abs())
    else -> error("abs() can only be applied to numbers")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#ceiling--integer--quantity). */
internal fun Collection<Any>.ceiling(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "ceiling() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  return when (value) {
    is Int,
    is Long -> listOf(value)
    is FhirPathDecimal -> listOf(value.ceil().intValue())
    is FhirPathQuantity -> listOf(value.ceil())
    else -> error("ceiling() can only be applied to numbers")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#exp--decimal). */
internal fun Collection<Any>.exp(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "exp() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val valueDouble =
    when (value) {
      is Int -> value.toDouble()
      is Long -> value.toDouble()
      is FhirPathDecimal -> value.doubleValue()
      else -> error("exp() can only be applied to numbers")
    }
  return exp(valueDouble).toFhirPathDecimalOrEmpty()
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#floor--integer--quantity). */
internal fun Collection<Any>.floor(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "floor() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  return when (value) {
    is Int,
    is Long -> listOf(value)
    is FhirPathDecimal -> listOf(value.floor().intValue())
    is FhirPathQuantity -> listOf(value.floor())
    else -> error("floor() can only be applied to numbers")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#ln--decimal). */
internal fun Collection<Any>.ln(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "ln() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val valueDouble =
    when (value) {
      is Int -> value.toDouble()
      is Long -> value.toDouble()
      is FhirPathDecimal -> value.doubleValue()
      else -> error("ln() can only be applied to numbers")
    }
  return ln(valueDouble).toFhirPathDecimalOrEmpty()
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#logbase--decimal--decimal). */
internal fun Collection<Any>.log(
  params: List<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(size <= 1) { "log() cannot be called on a collection with more than 1 item" }
  val valueDouble =
    when (
      val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
    ) {
      is Int -> value.toDouble()
      is Long -> value.toDouble()
      is FhirPathDecimal -> value.doubleValue()
      else -> error("log() can only be applied to numbers")
    }
  val baseDouble =
    when (
      val param = params.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
    ) {
      is Int -> param.toDouble()
      is Long -> param.toDouble()
      is FhirPathDecimal -> param.doubleValue()
      else -> error("log() can only be applied to numbers")
    }
  check(valueDouble > 0.0) { "log() input must be positive" }
  check(baseDouble > 0.0) { "log() base must be positive" }
  return kotlin.math.log(valueDouble, baseDouble).toFhirPathDecimalOrEmpty()
}

/**
 * See [specification](https://hl7.org/fhirpath/STU3/en/#powerexponent--integer--decimal--decimal)
 */
internal fun Collection<Any>.power(
  params: List<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(size <= 1) { "power() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val exponent = params.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val valueDouble =
    when (value) {
      is Int -> value.toDouble()
      is Long -> value.toDouble()
      is FhirPathDecimal -> value.doubleValue()
      else -> error("power() can only be applied to numbers")
    }
  val exponentDouble =
    when (exponent) {
      is Int -> exponent.toDouble()
      is Long -> exponent.toDouble()
      is FhirPathDecimal -> exponent.doubleValue()
      else -> error("power() can only be applied to numbers")
    }
  // Result is always a Decimal, or empty on overflow or undefined power (e.g. 0^-1, (-1)^0.5)
  return valueDouble.pow(exponentDouble).toFhirPathDecimalOrEmpty()
}

/**
 * See
 * [specification](https://hl7.org/fhirpath/STU3/en/#roundprecision--integer--decimal--quantity).
 */
internal fun Collection<Any>.round(
  params: List<Any>,
  fhirPathTypeResolver: FhirPathTypeResolver,
): Collection<Any> {
  check(size <= 1) { "round() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  val precision =
    params.singleOrNull()?.toFhirPathType(fhirPathTypeResolver)?.let { it as Int } ?: 0
  check(precision >= 0) { "round() precision must be non-negative" }
  return when (value) {
    is Int -> listOf(value.toFhirPathDecimal())
    is Long -> listOf(value.toFhirPathDecimal())
    is FhirPathDecimal -> listOf(value.round(precision.toLong(), DECIMAL_MODE.roundingMode))
    is FhirPathQuantity -> listOf(value.round(precision.toLong()))
    else -> error("round() can only be applied to numbers")
  }
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#sqrt--decimal). */
internal fun Collection<Any>.sqrt(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "sqrt() cannot be called on a collection with more than 1 item" }
  val valueDouble =
    when (
      val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
    ) {
      is Int -> value.toDouble()
      is Long -> value.toDouble()
      is FhirPathDecimal -> value.doubleValue()
      else -> error("sqrt() can only be applied to numbers")
    }
  return sqrt(valueDouble).toFhirPathDecimalOrEmpty()
}

/** See [specification](https://hl7.org/fhirpath/STU3/en/#truncate--integer--quantity). */
internal fun Collection<Any>.truncate(fhirPathTypeResolver: FhirPathTypeResolver): Collection<Any> {
  check(size <= 1) { "truncate() cannot be called on a collection with more than 1 item" }
  val value = this.singleOrNull()?.toFhirPathType(fhirPathTypeResolver) ?: return emptyList()
  return when (value) {
    is Int,
    is Long -> listOf(value)
    is FhirPathDecimal -> listOf(value.truncate().intValue())
    is FhirPathQuantity -> listOf(value.truncate())
    else -> error("truncate() can only be applied to numbers")
  }
}

/**
 * Returns a [FhirPathDecimal], or empty on `NaN` or `Infinity` as required by the specification.
 */
private fun Double.toFhirPathDecimalOrEmpty(): Collection<Any> =
  if (isFinite()) listOf(toFhirPathDecimal()) else emptyList()
