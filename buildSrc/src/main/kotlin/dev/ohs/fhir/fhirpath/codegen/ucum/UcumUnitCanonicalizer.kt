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
 * Separates unit components in the unit expression.
 *
 * For example, `F/m` will be separated into `F` and `/m`.
 */
private val UNIT_COMPONENT_SEPARATOR = Regex("(?=[./])")

private val MATH_CONTEXT = MathContext.DECIMAL128

/**
 * Represents a parsed component in a UCUM unit definition expression.
 *
 * Components are either references to another unit (optionally with a metric prefix and integer
 * exponent, e.g. `kg-1`, `m3`, `/s2`) or pure numeric factors/divisors (e.g. `4`, `/12`, `/360`).
 */
private sealed interface UnitComponent {
  /** A unit reference with optional metric prefix power of 10 and integer exponent. */
  data class UnitRef(val prefixPowerOfTen: Int, val code: String, val power: Int) : UnitComponent

  /** A pure numeric factor (`power == 1`) or divisor (`power == -1`), e.g. `4` or `/12`. */
  data class NumericFactor(val value: BigDecimal, val power: Int) : UnitComponent
}

/**
 * Represents a unit using a scalar and a map of irreducible unit codes to their exponents.
 *
 * For example, the Newtonian constant of gravitation `[G]` is defined in the UCUM specification by
 * the scalar value `6.67430e-11` and the unit string `m3.kg-1.s-2`.
 *
 * Its canonical representation has the scalar value `6.67430e-14` and the base units `{"m": 3, "g":
 * -1, "s": -2}`: derived units and prefixes are resolved to base units (`kg-1` becomes `g` with
 * exponent `-1`), and the scalar value is adjusted accordingly (`6.67430e-11 * 10^-3`).
 *
 * Dimensionless units (such as `%` or `mol`) have an empty [baseUnits] map and serialize to `"1"`.
 * Special (non-linear, e.g. `Cel`, `[degF]`, `[pH]`) and root arbitrary units (e.g. `[iU]`,
 * `[arb'U]`) retain their own code as an irreducible dimension so incompatible units are never
 * equated.
 */
internal data class CanonicalUnitRepresentation(
  val baseUnits: Map<String, Int>,
  val scalar: BigDecimal,
) {
  /**
   * Reconstitutes the canonical base unit string from [baseUnits] (e.g., `g-1.m3.s-2` for `[G]`, or
   * `1` for dimensionless units).
   * - Components are sorted alphabetically by code (`g`, `m`, `s`) for a deterministic output.
   * - An exponent of `1` is omitted, matching UCUM's own tables (e.g., `g`, `m.s-2`).
   */
  fun getBaseUnitString(): String {
    if (baseUnits.isEmpty()) return "1"
    return baseUnits.entries
      .sortedBy { it.key }
      .joinToString(".") { (code, power) -> if (power == 1) code else "$code$power" }
  }
}

internal class UcumUnitCanonicalizer(root: Root) {
  private val unitMap = root.units.associateBy { it.Code }
  private val sortedUnitCodes =
    (root.baseUnits.map { it.Code } + unitMap.keys).sortedByDescending { it.length }
  private val sortedMetricUnitCodes =
    (root.baseUnits.map { it.Code } + unitMap.values.filter { it.isMetricUnit }.map { it.Code })
      .sortedByDescending { it.length }
  private val sortedPrefixes =
    root.prefixes.filter { it.power != null }.sortedByDescending { it.Code.length }

  /** Memoized canonical representations, pre-seeded with all irreducible units. */
  private val cache = mutableMapOf<String, CanonicalUnitRepresentation>()

  init {
    for (baseUnit in root.baseUnits) {
      cache[baseUnit.Code] = CanonicalUnitRepresentation(mapOf(baseUnit.Code to 1), BigDecimal.ONE)
    }
    for (unit in root.units) {
      when {
        // Non-linear special units (e.g. Cel, [degF], [pH], Np, B) cannot be reduced linearly.
        unit.isSpecialUnit -> {
          cache[unit.Code] = CanonicalUnitRepresentation(mapOf(unit.Code to 1), BigDecimal.ONE)
        }
        // Root arbitrary units (e.g. [iU], [arb'U], [CFU]) are irreducible dimensions; aliases such
        // as `[IU] = 1 [iU]` are derived normally and share the root's canonical dimension.
        unit.isRootArbitraryUnit -> {
          val scalar = unit.value.value?.let(::BigDecimal) ?: BigDecimal.ONE
          cache[unit.Code] = CanonicalUnitRepresentation(mapOf(unit.Code to 1), scalar)
        }
      }
    }
  }

  fun canonicalize(code: String): CanonicalUnitRepresentation {
    cache[code]?.let {
      return it
    }

    val unit = checkNotNull(unitMap[code]) { "Unknown UCUM unit '$code'" }
    var scalar = unit.value.value?.let(::BigDecimal) ?: BigDecimal.ONE
    val baseUnits = mutableMapOf<String, Int>()

    for (component in parseComponents(unit)) {
      when (component) {
        is UnitComponent.NumericFactor -> {
          scalar = scalar.multiplyByPower(component.value, component.power)
        }
        is UnitComponent.UnitRef -> {
          val resolved = canonicalize(component.code)
          for ((baseCode, basePower) in resolved.baseUnits) {
            baseUnits[baseCode] = (baseUnits[baseCode] ?: 0) + basePower * component.power
          }
          // Apply the component's canonical scalar and metric prefix, both raised to its exponent
          // (e.g. `/h` divides by 3600, `[in_i]3` cubes 0.0254, `dm3` scales by 10^-3).
          scalar =
            scalar
              .multiplyByPower(resolved.scalar, component.power)
              .scaleByPowerOfTen(component.prefixPowerOfTen * component.power)
        }
      }
    }

    return CanonicalUnitRepresentation(baseUnits.filterValues { it != 0 }, scalar).also {
      cache[code] = it
    }
  }

  private fun parseComponents(unit: UcumSchemaUnit): List<UnitComponent> {
    val unitExpression =
      checkNotNull(unit.value.Unit) { "Missing unit expression for UCUM unit '${unit.Code}'" }
    return unitExpression
      .split(UNIT_COMPONENT_SEPARATOR)
      .filterNot { it.isBlank() }
      .map { component ->
        component.toUnitComponent()
          ?: error("Failed to parse UCUM component '$component' in unit '${unit.Code}'")
      }
  }

  /**
   * Parses a single unit component (e.g. `m`, `Hz`, `/s2`, `kg-1`, `/12`) into a [UnitComponent].
   *
   * Checks exact unit codes before attempting prefix stripping so units like `Pa` (pascal) and `cd`
   * (candela) are not misparsed as prefixed units (`P`+`a`, `c`+`d`).
   */
  private fun String.toUnitComponent(): UnitComponent? {
    val (sign, term) = stripOperator()

    term.toUnitAndPower(sortedUnitCodes)?.let { (code, power) ->
      return UnitComponent.UnitRef(prefixPowerOfTen = 0, code = code, power = power * sign)
    }

    term.toBigDecimalOrNull()?.let { number ->
      return UnitComponent.NumericFactor(value = number, power = sign)
    }

    for (prefix in sortedPrefixes) {
      if (!term.startsWith(prefix.Code)) continue
      val termWithoutPrefix = term.removePrefix(prefix.Code)
      val (code, power) = termWithoutPrefix.toUnitAndPower(sortedMetricUnitCodes) ?: continue
      return UnitComponent.UnitRef(
        prefixPowerOfTen = prefix.power!!,
        code = code,
        power = power * sign,
      )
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
  private fun String.toUnitAndPower(candidateCodes: List<String>): Pair<String, Int>? {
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

private fun BigDecimal.multiplyByPower(factor: BigDecimal, power: Int): BigDecimal =
  multiply(factor.pow(power, MATH_CONTEXT), MATH_CONTEXT)
