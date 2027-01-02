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

private val json = Json { ignoreUnknownKeys = true }

private val observation: Resource =
  json.decodeFromString(
    """{"resourceType": "Observation", "status": "final", "code": {"text": "x"},
    "effectiveDateTime": "2026-01-01T11:00:00+01:00"}"""
  )

/**
 * Tests for the equals, not equals and equivalent operators on Date, DateTime and Time values. See
 * [specification](https://hl7.org/fhirpath/STU3/en/#-equals).
 */
class DateTimeEqualityTest {

  private fun evaluate(expression: String) =
    fhirPathEngine.evaluateExpression(expression, null).toList()

  @Test
  fun `equals on dates with different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@2012-01 = @2012"))
    assertEquals(emptyList(), evaluate("@2012 = @2012-01"))
    assertEquals(emptyList(), evaluate("@2012-01 = @2012-01-01"))
  }

  @Test
  fun `not equals on dates with different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@2012-01 != @2012"))
  }

  @Test
  fun `equals on dates differing at a shared precision with different precisions returns false`() {
    assertEquals(listOf(false), evaluate("@2012-01 = @2013"))
    assertEquals(listOf(true), evaluate("@2012-01 != @2013"))
    assertEquals(listOf(false), evaluate("@2012-01-01 = @2012-02"))
    assertEquals(listOf(true), evaluate("@2012-01-01 != @2012-02"))
  }

  @Test
  fun `equals on dates with the same precision compares the values`() {
    assertEquals(listOf(true), evaluate("@2012 = @2012"))
    assertEquals(listOf(true), evaluate("@2012-01-01 = @2012-01-01"))
    assertEquals(listOf(false), evaluate("@2012 = @2013"))
    assertEquals(listOf(false), evaluate("@2012-01-01 = @2012-01-02"))
  }

  @Test
  fun `equals on times with different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@T10:30 = @T10:30:00"))
    assertEquals(emptyList(), evaluate("@T10:30:00 = @T10:30"))
    assertEquals(emptyList(), evaluate("@T10 = @T10:30"))
  }

  @Test
  fun `not equals on times with different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@T10:30 != @T10:30:00"))
  }

  @Test
  fun `equals on times differing at a shared precision with different precisions returns false`() {
    assertEquals(listOf(false), evaluate("@T10:30 = @T11"))
    assertEquals(listOf(true), evaluate("@T10:30 != @T11"))
    assertEquals(listOf(false), evaluate("@T10:30:00 = @T10:31"))
    assertEquals(listOf(true), evaluate("@T10:30:00 != @T10:31"))
  }

  @Test
  fun `equals on times with the same precision compares the values`() {
    assertEquals(listOf(true), evaluate("@T10:30 = @T10:30"))
    assertEquals(listOf(false), evaluate("@T10:30 = @T10:31"))
  }

  @Test
  fun `equals on a time with seconds and a time with milliseconds compares as decimal`() {
    assertEquals(listOf(true), evaluate("@T10:30:00 = @T10:30:00.0"))
    assertEquals(listOf(false), evaluate("@T10:30:00 = @T10:30:00.1"))
  }

  @Test
  fun `equals on DateTimes with different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@2012-01-01T10:30:31 = @2012-01-01T10:30"))
  }

  @Test
  fun `equivalent on dates and times with different precisions returns false`() {
    assertEquals(listOf(false), evaluate("@2012-01 ~ @2012"))
    assertEquals(listOf(false), evaluate("@T10:30 ~ @T10:30:00"))
  }

  @Test
  fun `equals on DateTimes with different offsets compares the instant`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00:00Z = @2026-01-01T11:00:00+01:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:30:00+05:30 = @2026-01-01T05:00:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00:00Z = @2026-01-01T10:00:00+01:00"))
  }

  @Test
  fun `equivalent on DateTimes with different offsets compares the instant`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00:00Z ~ @2026-01-01T11:00:00+01:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:30:00+05:30 ~ @2026-01-01T05:00:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00:00Z ~ @2026-01-01T10:00:00+01:00"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00:00Z !~ @2026-01-01T11:00:00+01:00"))
  }

  @Test
  fun `equivalent on DateTimes with Z and a zero offset returns true`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00:00Z ~ @2026-01-01T10:00:00+00:00"))
  }

  @Test
  fun `equivalent on DateTimes with the same value and offset returns true`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00:00+01:00 ~ @2026-01-01T10:00:00+01:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00+01:00 ~ @2026-01-01T10:00+01:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00:00 ~ @2026-01-01T10:00:00"))
  }

  @Test
  fun `equivalent on DateTimes with different precisions returns false`() {
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00:00Z ~ @2026-01-01T10:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00:00 ~ @2026-01-01T10:00"))
    assertEquals(emptyList(), evaluate("@2026-01-01T10:00:00Z = @2026-01-01T10:00Z"))
  }

  @Test
  fun `equivalent on a DateTime read from a resource compares the instant`() {
    assertEquals(
      listOf(true),
      fhirPathEngine
        .evaluateExpression("Observation.effective ~ @2026-01-01T10:00:00Z", observation)
        .toList(),
    )
  }

  @Test
  fun `equals on partial DateTimes with Z and a zero offset returns true`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00Z = @2026-01-01T10:00+00:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00Z = @2026-01-01T10:00-00:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+00:00 = @2026-01-01T10-00:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10Z ~ @2026-01-01T10-00:00"))
  }

  @Test
  fun `equals on partial DateTimes with the same value and offset returns true`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00+01:00 = @2026-01-01T10:00+01:00"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+05:30 = @2026-01-01T10+05:30"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+05:30 = @2026-01-01T11+05:30"))
  }

  @Test
  fun `equals on partial DateTimes with different offsets compares the instant`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00+01:00 = @2026-01-01T09:00Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+01:00 = @2026-01-01T09Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10:30+05:30 = @2026-01-01T05:00Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T00+01:00 = @2025-12-31T23Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00+01:00 = @2026-01-01T10:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+01:00 = @2026-01-01T10Z"))
  }

  @Test
  fun `equivalent on partial DateTimes with different offsets compares the instant`() {
    assertEquals(listOf(true), evaluate("@2026-01-01T10:00+01:00 ~ @2026-01-01T09:00Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+01:00 ~ @2026-01-01T09Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+01:00 ~ @2026-01-01T10Z"))
  }

  @Test
  fun `equals on hour precision DateTimes with no common offset returns empty if the hours overlap`() {
    assertEquals(emptyList(), evaluate("@2026-01-01T10+05:30 = @2026-01-01T04Z"))
    assertEquals(emptyList(), evaluate("@2025-01-01T00+05:30 = @2025-01-01T00+05:45"))
    // @2026-01-01T05+05:30 runs from 23:30 on December 31 to 00:30 on January 1 in UTC
    assertEquals(emptyList(), evaluate("@2026-01-01T05+05:30 = @2026-01-01T00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+05:30 ~ @2026-01-01T04Z"))
    assertEquals(listOf(false), evaluate("@2025-01-01T00+05:30 ~ @2025-01-01T00+05:45"))
    assertEquals(listOf(false), evaluate("@2026-01-01T05+05:30 ~ @2026-01-01T00Z"))
  }

  @Test
  fun `equals on partial DateTimes with offsets and different precisions returns empty`() {
    assertEquals(emptyList(), evaluate("@2026-01-01T10:00Z = @2026-01-01T10Z"))
    assertEquals(emptyList(), evaluate("@2026-01-01T10:00+01:00 = @2026-01-01T09Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00Z ~ @2026-01-01T10Z"))
  }

  @Test
  fun `equals on partial DateTimes with offsets and different precisions returns false if a higher field differs`() {
    assertEquals(listOf(false), evaluate("@2026-01-01T10Z = @2026-01-02T10:00Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+01:00 = @2026-01-01T11:30+01:00"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+01:00 = @2026-01-03T10:00Z"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10Z != @2026-01-02T10:00Z"))
  }

  @Test
  fun `equals on hour precision DateTimes with no common offset returns false if the months differ`() {
    assertEquals(listOf(false), evaluate("@2026-01-01T10+05:30 = @2026-03-01T10Z"))
    assertEquals(listOf(false), evaluate("@2026-03-01T10Z = @2026-01-01T10+05:30"))
    assertEquals(listOf(true), evaluate("@2026-01-01T10+05:30 != @2026-03-01T10Z"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10+05:30 ~ @2026-03-01T10Z"))
  }

  @Test
  fun `equals on hour precision DateTimes with no common offset returns false if the hour spans two days`() {
    // @2026-01-02T05+05:30 runs from 23:30 on January 1 to 00:30 on January 2 in UTC
    assertEquals(listOf(false), evaluate("@2026-01-02T05+05:30 = @2026-01-01T10Z"))
    assertEquals(listOf(true), evaluate("@2026-01-02T05+05:30 != @2026-01-01T10Z"))
  }

  @Test
  fun `equals on partial DateTimes with and without an offset returns empty if the offset decides`() {
    assertEquals(emptyList(), evaluate("@2026-01-01T10:00Z = @2026-01-01T10:00"))
    assertEquals(emptyList(), evaluate("@2026-01-01T10Z = @2026-01-01T10"))
    assertEquals(listOf(false), evaluate("@2026-01-01T10:00Z ~ @2026-01-01T10:00"))
  }
}
