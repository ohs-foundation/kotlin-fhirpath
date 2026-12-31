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
import kotlin.test.assertFails

private val fhirPathEngine = FhirPathEngine.forR4()

class GrammarTest {

  @Test
  fun `long literal evaluates to Long`() {
    assertEquals(listOf(45L), fhirPathEngine.evaluateExpression("45L", null).toList())
  }

  @Test
  fun `negative long literal evaluates to negative Long`() {
    assertEquals(listOf(-5L), fhirPathEngine.evaluateExpression("-5L", null).toList())
  }

  @Test
  fun `minimum long literal evaluates without overflow`() {
    assertEquals(
      listOf(Long.MIN_VALUE),
      fhirPathEngine.evaluateExpression("-9223372036854775808L", null).toList(),
    )
  }

  @Test
  fun `minimum integer literal evaluates without overflow`() {
    assertEquals(
      listOf(Int.MIN_VALUE),
      fhirPathEngine.evaluateExpression("-2147483648", null).toList(),
    )
  }

  @Test
  fun `escaped double quote in string literal unescapes`() {
    assertEquals(listOf("\""), fhirPathEngine.evaluateExpression("'\\\"'", null).toList())
  }

  @Test
  fun `asc keyword is usable as identifier`() {
    assertEquals(
      listOf(1),
      fhirPathEngine.evaluateExpression("%asc", null, variables = mapOf("asc" to 1)).toList(),
    )
  }

  @Test
  fun `desc keyword is usable as identifier`() {
    assertEquals(
      listOf(1),
      fhirPathEngine.evaluateExpression("%desc", null, variables = mapOf("desc" to 1)).toList(),
    )
  }

  @Test
  fun `sort keyword is usable as identifier`() {
    assertEquals(
      listOf(1),
      fhirPathEngine.evaluateExpression("%sort", null, variables = mapOf("sort" to 1)).toList(),
    )
  }

  @Test
  fun `trailing tokens after expression fail to parse`() {
    assertFails { fhirPathEngine.evaluateExpression("1 2", null) }
  }

  @Test
  fun `instance selector throws unsupported error`() {
    assertFails { fhirPathEngine.evaluateExpression("Quantity { value: 5 }", null) }
  }
}
