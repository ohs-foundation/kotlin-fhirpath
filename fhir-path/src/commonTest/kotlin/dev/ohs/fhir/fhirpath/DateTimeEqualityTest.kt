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

import kotlin.test.Test
import kotlin.test.assertEquals

private val fhirPathEngine = FhirPathEngine.forR4()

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
}
