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

import dev.ohs.fhir.model.r4.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

private val fhirPathEngine = FhirPathEngine.forR4()

private val patient: Resource =
  Json.decodeFromString("""{"resourceType": "Patient", "birthDate": "1974-12-25"}""")

/**
 * Tests for the comparison operators on DateTime values with timezone offsets, and for the field by
 * field comparison they share with the equals and equivalent operators. See
 * [specification](https://hl7.org/fhirpath/STU3/en/#comparison).
 */
class DateTimeComparisonTest {

  private fun evaluate(expression: String) =
    fhirPathEngine.evaluateExpression(expression, patient).toList()

  @Test
  fun `comparison on partial DateTimes with different offsets compares the instant`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00+01:00 < @2026-01-01T10:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00+01:00 > @2026-01-01T10:00Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+01:00 < @2026-01-01T10Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+01:00 < @2026-01-01T09Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+05:30 < @2026-01-01T11+05:30"))
  }

  @Test
  fun `comparison on hour precision DateTimes with no common offset returns empty if the hours overlap`() {
    assertEquals(emptyList(), evaluate("@2026-01-01T10+05:30 < @2026-01-01T04Z"))
    assertEquals(emptyList(), evaluate("@2025-01-01T00+05:30 > @2025-01-01T00+05:45"))
    assertEquals(emptyList(), evaluate("@2026-01-01T05+05:30 >= @2026-01-01T00Z"))
  }

  @Test
  fun `comparison on partial DateTimes with different precisions or one offset returns empty`() {
    assertEquals(emptyList(), evaluate("@2026-01-01T10Z < @2026-01-01T10:00Z"))
    assertEquals(emptyList(), evaluate("@2026-01-01T10:00Z < @2026-01-01T10:00"))
  }

  @Test
  fun `comparison on partial DateTimes with different precisions stops at a differing year`() {
    assertStopsBeforeMissingField("@2025-06-15T10:30", "@2026-01-01T10")
    assertStopsBeforeMissingField("@2025-06-15T10:30Z", "@2026-01-01T10Z")
    // 23:30 on December 31 in UTC
    assertStopsBeforeMissingField("@2025-12-31T22:30-01:00", "@2026-01-01T00Z")
  }

  @Test
  fun `comparison on partial DateTimes with different precisions stops at a differing month`() {
    assertStopsBeforeMissingField("@2026-01-15T10:30", "@2026-02-01T10")
    assertStopsBeforeMissingField("@2026-01-15T10:30+01:00", "@2026-02-01T10+01:00")
    // 23:30 on January 31 in UTC
    assertStopsBeforeMissingField("@2026-02-01T00:30+01:00", "@2026-02-01T00Z")
  }

  @Test
  fun `comparison on partial DateTimes with different precisions stops at a differing day`() {
    assertStopsBeforeMissingField("@2026-01-01T10:30", "@2026-01-02T10")
    assertStopsBeforeMissingField("@2026-01-01T10Z", "@2026-01-02T10:00Z")
    assertStopsBeforeMissingField("@2026-01-01T10+01:00", "@2026-01-03T10:00Z")
  }

  @Test
  fun `comparison on partial DateTimes with different precisions stops at a differing hour`() {
    assertStopsBeforeMissingField("@2026-01-01T10:30", "@2026-01-01T11")
    assertStopsBeforeMissingField("@2026-01-01T10+01:00", "@2026-01-01T11:30+01:00")
    // 05:00 in UTC
    assertStopsBeforeMissingField("@2026-01-01T10:30+05:30", "@2026-01-01T06Z")
  }

  @Test
  fun `comparison on hour precision DateTimes with no common offset stops at a differing month`() {
    assertStopsBeforeMissingField("@2026-01-01T10+05:30", "@2026-03-01T10Z")
  }

  @Test
  fun `comparison on hour precision DateTimes with no common offset orders hours that do not overlap`() {
    // 18:30 on December 31 and 18:15 on January 2 in UTC
    assertStopsBeforeMissingField("@2025-01-01T00+05:30", "@2025-01-03T00+05:45")
    // 10:00 on January 1, and 23:30 on January 1 to 00:30 on January 2 in UTC
    assertStopsBeforeMissingField("@2026-01-01T10Z", "@2026-01-02T05+05:30")
    // 10:00 on December 30, and 23:30 on December 31 to 00:30 on January 1 in UTC
    assertStopsBeforeMissingField("@2025-12-30T10Z", "@2026-01-01T05+05:30")
    // 23:30 to 00:30, and 01:00 to 02:00 in UTC
    assertStopsBeforeMissingField("@2026-01-01T05+05:30", "@2026-01-01T01Z")
  }

  @Test
  fun `comparison on a date and now orders them if every offset agrees`() {
    assertStopsBeforeMissingField("Patient.birthDate", "now()")
    assertEquals(listOf(true), evaluate("now() > Patient.birthDate"))
  }

  @Test
  fun `comparison on DateTimes with and without an offset orders them if every offset agrees`() {
    assertStopsBeforeMissingField("Patient.birthDate", "@1975-01-01T10Z")
    // @2026-01-02T00:00:00 is 10:00 on January 1 in UTC at the earliest, at +14:00
    assertStopsBeforeMissingField("@2026-01-01T09:59:59Z", "@2026-01-02T00:00:00")
    // @2026-01-01T00:00:00 is 14:00 on January 1 in UTC at the latest, at -14:00
    assertStopsBeforeMissingField("@2026-01-01T00:00:00", "@2026-01-01T14:00:01Z")
    // @2026-01-01 runs from 10:00 on December 31 to 14:00 on January 2 in UTC across all offsets
    assertStopsBeforeMissingField("@2025-12-31T09:59:59Z", "@2026-01-01")
    assertStopsBeforeMissingField("@2026-01-01", "@2026-01-02T14:00:00Z")
  }

  @Test
  fun `comparison on DateTimes with and without an offset returns empty if the offset decides`() {
    assertDependsOnOffset("@2026-01-01T10:00:00Z", "@2026-01-01T10:00:00")
    assertDependsOnOffset("Patient.birthDate", "@1974-12-25T10:00:00Z")
    // 08:00 on December 24 at -14:00, 12:00 on December 25 at +14:00
    assertDependsOnOffset("Patient.birthDate", "@1974-12-24T22:00:00Z")
    // Exactly 14 hours apart, so equal at one end of the offsets
    assertDependsOnOffset("@2026-01-01T10:00:00Z", "@2026-01-02T00:00:00")
    assertDependsOnOffset("@2026-01-01T00:00:00", "@2026-01-01T14:00:00Z")
    assertDependsOnOffset("@2025-12-31T10:00:00Z", "@2026-01-01")
    assertDependsOnOffset("@2026-01-01", "@2026-01-02T13:59:59Z")
  }

  /**
   * Asserts the results for [earlier] and [later], which differ before either runs out of fields.
   */
  private fun assertStopsBeforeMissingField(earlier: String, later: String) {
    assertEquals(listOf(false), evaluate("$earlier = $later"))
    assertEquals(listOf(false), evaluate("$earlier ~ $later"))
    assertEquals(listOf(true), evaluate("$earlier < $later"))
    assertEquals(listOf(false), evaluate("$earlier >= $later"))
  }

  /** Asserts the results for [left] and [right], whose order depends on the missing offset. */
  private fun assertDependsOnOffset(left: String, right: String) {
    assertEquals(emptyList(), evaluate("$left = $right"))
    assertEquals(listOf(false), evaluate("$left ~ $right"))
    assertEquals(emptyList(), evaluate("$left < $right"))
    assertEquals(emptyList(), evaluate("$left >= $right"))
  }
}
