/*
 * Copyright 2026-2027 Open Health Stack Foundation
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

package dev.ohs.fhir.fhirpath

import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import kotlin.test.Test
import kotlin.test.assertEquals

private val fhirPathEngine = FhirPathEngine.forR4()

@OptIn(InternalFhirPathApi::class)
class UcumCanonicalFormTest {
  private fun quantity(value: Int, unit: String) =
    FhirPathQuantity(value = FhirPathDecimal.fromInt(value), unit = unit)

  private fun evaluate(expression: String) =
    fhirPathEngine.evaluateExpression(expression, null).toList()

  @Test fun baseUnit() = assertEquals(quantity(1, "'g'"), quantity(1, "'g'").toEqualCanonicalized())

  @Test
  fun prefixedBaseUnit() =
    assertEquals(quantity(1000, "'g'"), quantity(1, "'kg'").toEqualCanonicalized())

  @Test
  fun derivedUnit() =
    assertEquals(quantity(1000, "'g.m.s-2'"), quantity(1, "'N'").toEqualCanonicalized())

  @Test
  fun prefixedDerivedUnit() =
    assertEquals(quantity(1_000_000, "'g.m.s-2'"), quantity(1, "'kN'").toEqualCanonicalized())

  @Test
  fun definiteCalendarDuration() =
    assertEquals(quantity(604_800, "'s'"), quantity(1, "week").toEqualCanonicalized())

  @Test
  fun variableCalendarDurationNotEqualCanonicalized() =
    assertEquals(quantity(1, "year"), quantity(1, "year").toEqualCanonicalized())

  @Test
  fun variableCalendarDurationEquivalentCanonicalized() =
    assertEquals(quantity(31_557_600, "'s'"), quantity(1, "year").toEquivalentCanonicalized())

  @Test
  fun monthAndYearHaveDistinctScalars() {
    assertEquals(listOf(false), evaluate("1 'mo' = 1 'a'"))
    assertEquals(listOf(true), evaluate("12 'mo' = 1 'a'"))
    assertEquals(listOf(false), evaluate("1 month ~ 1 year"))
    assertEquals(listOf(true), evaluate("12 months ~ 1 year"))
    assertEquals(quantity(2_629_800, "'s'"), quantity(1, "'mo'").toEqualCanonicalized())
  }

  @Test
  fun equivalenceRoundsInTheLessGranularUnit() {
    assertEquals(listOf(true), evaluate("4 'g' ~ 4040 'mg'"))
    assertEquals(listOf(true), evaluate("21 'mm' ~ 2 'cm'"))
    assertEquals(listOf(true), evaluate("1 '[in_i]' ~ 2.5 'cm'"))
    assertEquals(listOf(true), evaluate("1 '[gal_us]' ~ 3.785 'L'"))
    assertEquals(listOf(true), evaluate("1 year ~ 11 months"))
    assertEquals(listOf(true), evaluate("4 'g' ~ 4000 'mg'"))
    assertEquals(listOf(true), evaluate("2.1 'cm' ~ 21 'mm'"))
    assertEquals(listOf(true), evaluate("1 'm' ~ 100 'cm'"))
    assertEquals(listOf(true), evaluate("1.0 'm' ~ 104 'cm'"))
    assertEquals(listOf(false), evaluate("1 'g' ~ 1 'm'"))
    assertEquals(listOf(false), evaluate("4 'g' = 4040 'mg'"))
  }

  @Test
  fun convertedValueIsOnlyAsPreciseAsTheConversion() {
    assertEquals(listOf(true), evaluate("4040 'mg' ~ 4 'g'"))
    assertEquals(listOf(true), evaluate("1 'mm' ~ 0.0014 'm'"))
    assertEquals(listOf(false), evaluate("1 'mm' ~ 0.002 'm'"))
  }

  @Test
  fun notEquivalentNegatesQuantityEquivalence() {
    assertEquals(listOf(false), evaluate("4 'g' !~ 4040 'mg'"))
    assertEquals(listOf(false), evaluate("21 'mm' !~ 2 'cm'"))
    assertEquals(listOf(false), evaluate("1 '[in_i]' !~ 2.5 'cm'"))
    assertEquals(listOf(false), evaluate("1 year !~ 11 months"))
    assertEquals(listOf(true), evaluate("1 'g' !~ 1 'm'"))
  }

  @Test
  fun equivalenceConvertsWithoutLosingDigits() {
    val tiny = "0." + "0".repeat(400) + "1 'g'"
    val tinyInMilligrams = "0." + "0".repeat(397)
    val cases =
      listOf(
        "1234567890123456 'g' ~ 1234567890123456000 'mg'" to true,
        "9007199254740993 'kg' ~ 9007199254740993000 'g'" to true,
        "47839435812.838914 'min' ~ 797323930.2139819 'h'" to true,
        "0.1 'g' ~ 999.99999999999994 'mg'" to false,
        "1 'g' ~ 9999.9999999999999 'mg'" to false,
        "2 'g' ~ 1499.999999999999 'mg'" to false,
        "100000000000000000 'h' ~ 6000000000000000060 'min'" to false,
        "1234567.89012345678 'mg' ~ 1234.56789012345999 'g'" to false,
        "123456789012345678901234567890 'mg' ~ 123456789012345678901234567.89 'g'" to true,
        "0.666666666666666 'h' ~ 40 'min'" to false,
        "0.666666666666667 'h' ~ 40 'min'" to true,
        "4 'g' ~ 4040 'mg'" to true,
        "21 'mm' ~ 2 'cm'" to true,
        "1 '[in_i]' ~ 2.5 'cm'" to true,
        "1 year ~ 11 months" to true,
        "4 'g' = 4040 'mg'" to false,
        "2 'g' ~ 1500 'mg'" to true,
        "1 'g' ~ 1500 'mg'" to false,
        "-2 'g' ~ -1500 'mg'" to true,
        "$tiny ~ ${tinyInMilligrams}1 'mg'" to true,
        "$tiny ~ ${tinyInMilligrams}2 'mg'" to false,
      )
    for ((expression, expected) in cases) {
      assertEquals(listOf(expected), evaluate(expression), expression)
    }
  }

  @Test
  fun decimalScalarsAvoidIntermediateFloatingPointDrift() {
    assertEquals(listOf(true), evaluate("1000 'L' = 1 'm3'"))
    assertEquals(listOf(true), evaluate("1 '[in_i]' = 2.54 'cm'"))
    assertEquals(listOf(true), evaluate("1000 'mg' = 1 'g'"))
  }

  @Test
  fun customaryMassAndVolumeUnitsUseCorrectScalars() {
    assertEquals(listOf(false), evaluate("1 '[oz_av]' = 1 '[lb_av]'"))
    assertEquals(listOf(true), evaluate("16 '[oz_av]' = 1 '[lb_av]'"))
    assertEquals(listOf(false), evaluate("1 '[tsp_us]' = 1 '[gal_us]'"))
    assertEquals(listOf(true), evaluate("3 '[tsp_us]' = 1 '[tbs_us]'"))
    assertEquals(listOf(true), evaluate("768 '[tsp_us]' = 1 '[gal_us]'"))
  }

  @Test
  fun componentExponentsApplyToPositiveAndNegativePowers() {
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromString("0.00064516"), unit = "'m2'"),
      quantity(1, "'[sin_i]'").toEqualCanonicalized(),
    )
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromString("0.000016387064"), unit = "'m3'"),
      quantity(1, "'[cin_i]'").toEqualCanonicalized(),
    )
    // Farad = C / V; V has canonical scalar 1000, so dividing by V scales by 10^-3.
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromString("0.001"), unit = "'C2.g-1.m-2.s2'"),
      quantity(1, "'F'").toEqualCanonicalized(),
    )
    assertEquals(listOf(true), evaluate("1 'F' = (1 'C' / 1 'V')"))
  }

  @Test
  fun percentAndMoleScalarsAreCorrect() {
    assertEquals(listOf(true), evaluate("50 '%' = 0.5 '1'"))
    assertEquals(
      FhirPathQuantity(
        value = FhirPathDecimal.fromString("602214076000000000000000"),
        unit = "'1'",
      ),
      quantity(1, "'mol'").toEqualCanonicalized(),
    )
  }

  @Test
  fun exactUnitCodesMatchBeforePrefixStripping() {
    assertEquals(listOf(true), evaluate("1 'bar' = 100000 'Pa'"))
    assertEquals(listOf(true), evaluate("1 'kPa' = 1000 'Pa'"))
    assertEquals(listOf(true), evaluate("1 'daL' = 10 'L'"))
    assertEquals(listOf(true), evaluate("1 'atm' > 1 'bar'"))
    assertEquals(listOf(false), evaluate("(1 'Pa').comparable(1 's')"))
    assertEquals(listOf(false), evaluate("(1 'cd').comparable(1 's')"))
    assertEquals(listOf(false), evaluate("(1 'lm').comparable(1 's')"))
  }

  @Test
  fun specialUnitsAreIrreducibleAndSupportMetricPrefixesWhereMetric() {
    // Non-linear special unit conversions (e.g. Cel <-> [degF] <-> K) are not yet implemented, so
    // each special unit remains an irreducible dimension rather than collapsing to an empty base.
    assertEquals(listOf(false), evaluate("(37 'Cel').comparable(98.6 '[degF]')"))
    assertEquals(emptyList(), evaluate("37 'Cel' = 37 '[degF]'"))
    assertEquals(listOf(false), evaluate("(7 '[pH]').comparable(7 'Cel')"))
    assertEquals(listOf(true), evaluate("10 'dB' = 1 'B'"))
  }

  @Test
  fun arbitraryUnitsPreserveDistinctDimensionsAndAllowMetricPrefixesWhereMetric() {
    assertEquals(listOf(true), evaluate("1 '[iU]' = 1 '[IU]'"))
    assertEquals(listOf(true), evaluate("1 'm[iU]' = 0.001 '[iU]'"))
    assertEquals(listOf(false), evaluate("(1 '[iU]').comparable(1 'bit')"))
    assertEquals(listOf(false), evaluate("(1 '[iU]').comparable(1 '[CFU]')"))
    assertEquals(quantity(1, "'[arb'U]'"), quantity(1, "'[arb'U]'").toEqualCanonicalized())
  }

  @Test
  fun onlyOuterQuotesAreRemovedFromUnitCodes() {
    // Arcminute (`'`) and arcsecond (`''`) are themselves made of apostrophes.
    assertEquals("'rad'", quantity(1, "'''").toEqualCanonicalized().unit)
    assertEquals("'rad'", quantity(1, "''''").toEqualCanonicalized().unit)
  }

  @Test
  fun nonMetricUnitsRejectPrefixes() {
    assertEquals(listOf(true), evaluate("'1 \\'kPa\\''.convertsToQuantity()"))
    assertEquals(listOf(false), evaluate("'1 \\'k[lb_av]\\''.convertsToQuantity()"))
    assertEquals(listOf(false), evaluate("'1 \\'k%\\''.convertsToQuantity()"))
    assertEquals(listOf(false), evaluate("(1 'k[lb_av]').comparable(1 '[lb_av]')"))
    assertEquals(emptyList(), evaluate("1 'k[lb_av]' = 1000 '[lb_av]'"))
  }
}
