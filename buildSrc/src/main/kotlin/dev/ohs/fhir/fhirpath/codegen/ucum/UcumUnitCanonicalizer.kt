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

package dev.ohs.fhir.fhirpath.codegen.ucum

import dev.ohs.fhir.fhirpath.codegen.ucum.schema.Root
import dev.ohs.fhir.fhirpath.codegen.ucum.schema.Unit as UcumSchemaUnit
import java.math.BigDecimal
import java.math.MathContext

/**
 * Splits a UCUM definition expression into components while keeping each leading `.` or `/`
 * operator attached to its immediately following term (e.g. `[pi]/4.[mil_i]2` -> `["[pi]", "/4",
 * ".[mil_i]2"]`).
 *
 * In UCUM syntax, `.` and `/` have equal precedence and associate left-to-right, so `/` inverts
 * only the single term immediately after it.
 */
private val UNIT_COMPONENT_SEPARATOR = Regex("(?=[./])")

private val MATH_CONTEXT = MathContext.DECIMAL128

/**
 * Canonical form of a UCUM unit: a conversion [scalar] and a map of irreducible unit codes to their
 * integer [exponents].
 *
 * For example, the Newtonian constant of gravitation `[G]` is defined in the UCUM specification by
 * the scalar value `6.67430e-11` and the unit string `m3.kg-1.s-2`. Its canonical form has [scalar]
 * `6.67430e-14` (`6.67430e-11 * 10^-3`) and [exponents] `{"m": 3, "g": -1, "s": -2}`.
 *
 * Dimensionless units (such as `%` or `mol`) have empty [exponents] and format as `"1"`. Special
 * (non-linear, e.g. `Cel`, `[degF]`, `[pH]`) and root arbitrary units (e.g. `[iU]`, `[arb'U]`)
 * retain their own code as an irreducible dimension so incompatible units are never equated.
 */
internal data class CanonicalUnit(val exponents: Map<String, Int>, val scalar: BigDecimal) {
  operator fun times(other: CanonicalUnit): CanonicalUnit {
    val combined = exponents.toMutableMap()
    for ((code, power) in other.exponents) {
      combined[code] = (combined[code] ?: 0) + power
    }
    return CanonicalUnit(
      exponents = combined.filterValues { it != 0 },
      scalar = scalar.multiply(other.scalar, MATH_CONTEXT),
    )
  }

  /**
   * Raises this unit to an integer [exponent]. Negative exponents invert the unit (e.g. `/s2` is
   * `s.pow(-2)`); unlike `BigDecimal.pow(Int)`, `BigDecimal.pow(Int, MathContext)` supports them.
   */
  fun pow(exponent: Int): CanonicalUnit =
    CanonicalUnit(
      exponents = exponents.mapValues { (_, power) -> power * exponent }.filterValues { it != 0 },
      scalar = scalar.pow(exponent, MATH_CONTEXT),
    )

  /** Applies a metric prefix (e.g. `k` is `10^3`) exactly, by shifting the decimal point. */
  fun scaleByPowerOfTen(powerOfTen: Int): CanonicalUnit =
    copy(scalar = scalar.scaleByPowerOfTen(powerOfTen))

  /**
   * Formats [exponents] into a canonical UCUM unit string (e.g., `g-1.m3.s-2` for `[G]`, or `1` for
   * dimensionless units).
   * - Components are sorted alphabetically by code (`g`, `m`, `s`) for deterministic output.
   * - An exponent of `1` is omitted, matching UCUM's own tables (e.g., `g`, `m.s-2`).
   */
  fun toUnitString(): String {
    if (exponents.isEmpty()) return "1"
    return exponents.entries
      .sortedBy { it.key }
      .joinToString(".") { (code, power) -> if (power == 1) code else "$code$power" }
  }

  companion object {
    fun irreducible(code: String): CanonicalUnit = CanonicalUnit(mapOf(code to 1), BigDecimal.ONE)

    fun dimensionless(scalar: BigDecimal): CanonicalUnit = CanonicalUnit(emptyMap(), scalar)
  }
}

/**
 * Resolves `<unit>` definitions from `ucum-essence.xml` into their [CanonicalUnit] forms using
 * [MathContext.DECIMAL128] arithmetic and memoization.
 *
 * Recursion terminates at irreducible units:
 * - the 7 UCUM `<base-unit>` entries (`m`, `s`, `g`, `rad`, `K`, `C`, `cd`),
 * - non-linear special units (`isSpecial="yes"`, e.g. `Cel`, `[degF]`, `[pH]`), and
 * - root arbitrary units (`isArbitrary="yes"` with `Unit="1"`, e.g. `[iU]`, `[arb'U]`; aliases such
 *   as `[IU] = 1 [iU]` still reduce to their root arbitrary unit).
 */
internal class UcumUnitCanonicalizer(root: Root) {
  private val unitMap = root.units.associateBy { it.Code }
  // Ordered longest-first so codes and prefixes match greedily (e.g. `mo_g` before `mo`, `da`
  // before
  // `d`).
  private val sortedUnitCodes =
    (root.baseUnits.map { it.Code } + unitMap.keys).sortedByDescending { it.length }
  private val sortedMetricUnitCodes =
    (root.baseUnits.map { it.Code } + unitMap.values.filter { it.isMetricUnit }.map { it.Code })
      .sortedByDescending { it.length }
  private val sortedPrefixes =
    root.prefixes.filter { it.power != null }.sortedByDescending { it.Code.length }

  /** Memoized canonical units, pre-seeded with all irreducible units. */
  private val cache = mutableMapOf<String, CanonicalUnit>()

  init {
    for (baseUnit in root.baseUnits) {
      cache[baseUnit.Code] = CanonicalUnit.irreducible(baseUnit.Code)
    }
    for (unit in root.units) {
      if (unit.isIrreducible()) {
        cache[unit.Code] = CanonicalUnit.irreducible(unit.Code)
      }
    }
  }

  fun canonicalize(code: String): CanonicalUnit {
    cache[code]?.let {
      return it
    }

    val unit = checkNotNull(unitMap[code]) { "Unknown UCUM unit '$code'" }
    val initialScalar = unit.value.value?.let(::BigDecimal) ?: BigDecimal.ONE
    val unitExpression =
      checkNotNull(unit.value.Unit) { "Missing unit expression for UCUM unit '${unit.Code}'" }

    return unitExpression
      .split(UNIT_COMPONENT_SEPARATOR)
      .filterNot { it.isBlank() }
      .fold(CanonicalUnit.dimensionless(initialScalar)) { acc, component ->
        acc * resolveComponent(component, unit.Code)
      }
      .also { cache[code] = it }
  }

  /**
   * Resolves a single UCUM expression component (e.g. `m`, `Hz`, `/s2`, `kg-1`, `/12`) into its
   * [CanonicalUnit], applying any leading `/` inversion, metric prefix, and integer exponent.
   */
  private fun resolveComponent(component: String, ownerCode: String): CanonicalUnit {
    val (sign, term) = component.stripOperator()
    val (unit, power) =
      resolveExactUnit(term)
        ?: resolveNumber(term)
        ?: resolvePrefixedMetricUnit(term)
        ?: error("Failed to parse UCUM component '$component' in unit '$ownerCode'")
    return unit.pow(power * sign)
  }

  private fun resolveExactUnit(term: String): Pair<CanonicalUnit, Int>? =
    term.parseCodeAndPower(sortedUnitCodes)?.let { (code, power) -> canonicalize(code) to power }

  private fun resolveNumber(term: String): Pair<CanonicalUnit, Int>? =
    term.toBigDecimalOrNull()?.let { number -> CanonicalUnit.dimensionless(number) to 1 }

  private fun resolvePrefixedMetricUnit(term: String): Pair<CanonicalUnit, Int>? {
    for (prefix in sortedPrefixes) {
      if (!term.startsWith(prefix.Code)) continue
      val (code, power) =
        term.removePrefix(prefix.Code).parseCodeAndPower(sortedMetricUnitCodes) ?: continue
      return canonicalize(code).scaleByPowerOfTen(prefix.power!!) to power
    }
    return null
  }

  /**
   * Strips the leading `.` or `/` operator and returns `(sign, term)` where `sign` is `1` for `.`
   * or no operator, and `-1` for `/`.
   */
  private fun String.stripOperator(): Pair<Int, String> =
    when {
      startsWith(".") -> 1 to removePrefix(".")
      startsWith("/") -> -1 to removePrefix("/")
      else -> 1 to this
    }

  /**
   * Matches [this] as `<code><optional integer power>` against [candidateCodes] (ordered longest
   * first).
   */
  private fun String.parseCodeAndPower(candidateCodes: List<String>): Pair<String, Int>? {
    for (code in candidateCodes) {
      if (!startsWith(code)) continue
      val power = removePrefix(code)
      if (power.isBlank()) return code to 1
      power.toIntOrNull()?.let {
        return code to it
      }
    }
    return null
  }
}

/**
 * Non-linear special units (e.g. `Cel`, `[degF]`, `[pH]`, `Np`, `B`) and root arbitrary units (e.g.
 * `[iU]`, `[arb'U]`, `[CFU]`, defined against `"1"` rather than aliasing another unit like `[IU]`
 * -> `[iU]`) cannot be reduced to SI base units and act as their own irreducible dimension.
 */
private fun UcumSchemaUnit.isIrreducible(): Boolean =
  isSpecialUnit || (isArbitraryUnit && value.Unit == "1")
