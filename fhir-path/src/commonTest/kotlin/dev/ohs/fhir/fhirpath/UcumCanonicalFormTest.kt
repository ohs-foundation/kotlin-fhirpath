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

package dev.ohs.fhir.fhirpath

import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import dev.ohs.fhir.fhirpath.types.toFhirPathDecimal
import kotlin.test.Test
import kotlin.test.assertEquals

private val fhirPathEngine = FhirPathEngine.forR4()

class UcumCanonicalFormTest {
  private fun quantity(value: Int, unit: String) =
    FhirPathQuantity(value = value.toFhirPathDecimal(), unit = unit)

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
    assertEquals(quantity(2_629_800, "'s'"), quantity(1, "'mo'").toEqualCanonicalized())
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
  fun squaredAndCubedAreaVolumeUnitsRaiseScalarToPower() {
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromString("0.00064516"), unit = "'m2'"),
      quantity(1, "'[sin_i]'").toEqualCanonicalized(),
    )
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromString("0.000016387064"), unit = "'m3'"),
      quantity(1, "'[cin_i]'").toEqualCanonicalized(),
    )
  }

  @Test
  fun percentAndMoleScalarsAreCorrect() {
    assertEquals(listOf(true), evaluate("50 '%' = 0.5 '1'"))
    assertEquals(
      FhirPathQuantity(value = FhirPathDecimal.fromDouble(6.02214076e23), unit = "'1'"),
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
  fun specialUnitsAreIrreducibleAndNotComparableAcrossDimensions() {
    assertEquals(listOf(false), evaluate("(37 'Cel').comparable(98.6 '[degF]')"))
    assertEquals(emptyList(), evaluate("37 'Cel' = 37 '[degF]'"))
    assertEquals(listOf(false), evaluate("(7 '[pH]').comparable(7 'Cel')"))
  }

  @Test
  fun arbitraryUnitsPreserveDistinctDimensionsAndAllowMetricPrefixesWhereMetric() {
    assertEquals(listOf(true), evaluate("1 '[iU]' = 1 '[IU]'"))
    assertEquals(listOf(true), evaluate("1 'm[iU]' = 0.001 '[iU]'"))
    assertEquals(listOf(false), evaluate("(1 '[iU]').comparable(1 'bit')"))
    assertEquals(listOf(false), evaluate("(1 '[iU]').comparable(1 '[arb\\'U]')"))
  }

  @Test
  fun nonMetricUnitsRejectPrefixesInToQuantity() {
    assertEquals(listOf(true), evaluate("'1 \\'kPa\\''.convertsToQuantity()"))
    assertEquals(listOf(false), evaluate("'1 \\'k[lb_av]\\''.convertsToQuantity()"))
    assertEquals(listOf(false), evaluate("'1 \\'k%\\''.convertsToQuantity()"))
  }
}
