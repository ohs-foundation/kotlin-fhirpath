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

package dev.ohs.fhir.fhirpath

import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val fhirPathEngine = FhirPathEngine.forR4()

class MathTest {

  // Math functions

  @Test
  fun `ceiling on Long value`() {
    val result =
      fhirPathEngine.evaluateExpression("%val.ceiling()", null, variables = mapOf("val" to 100L))
    assertEquals(listOf(100L), result.toList())
  }

  @Test
  fun `ceiling on Quantity value`() {
    val result = fhirPathEngine.evaluateExpression("(1.4 'mg').ceiling()", null)
    assertEquals(listOf(FhirPathQuantity(FhirPathDecimal.fromInt(2), "'mg'")), result.toList())
  }

  @Test
  fun `exp overflow returns empty`() {
    assertEquals(emptyList<Any>(), fhirPathEngine.evaluateExpression("(1000).exp()", null).toList())
  }

  @Test
  fun `floor on Long value`() {
    val result =
      fhirPathEngine.evaluateExpression("%val.floor()", null, variables = mapOf("val" to 100L))
    assertEquals(listOf(100L), result.toList())
  }

  @Test
  fun `floor on Quantity value`() {
    val result = fhirPathEngine.evaluateExpression("(1.4 'mg').floor()", null)
    assertEquals(listOf(FhirPathQuantity(FhirPathDecimal.fromInt(1), "'mg'")), result.toList())
  }

  @Test
  fun `ln of negative number returns empty`() {
    assertEquals(emptyList<Any>(), fhirPathEngine.evaluateExpression("(-1).ln()", null).toList())
  }

  @Test
  fun `ln of zero returns empty`() {
    assertEquals(emptyList<Any>(), fhirPathEngine.evaluateExpression("0.ln()", null).toList())
  }

  @Test
  fun `log throws on negative input`() {
    assertFailsWith<IllegalStateException> {
      fhirPathEngine.evaluateExpression("(-1).log(10)", null)
    }
  }

  @Test
  fun `log throws on zero input`() {
    assertFailsWith<IllegalStateException> { fhirPathEngine.evaluateExpression("0.log(10)", null) }
  }

  @Test
  fun `log throws on negative base`() {
    assertFailsWith<IllegalStateException> { fhirPathEngine.evaluateExpression("10.log(-2)", null) }
  }

  @Test
  fun `log throws on zero base`() {
    assertFailsWith<IllegalStateException> { fhirPathEngine.evaluateExpression("10.log(0)", null) }
  }

  @Test
  fun `log with base one returns empty`() {
    assertEquals(emptyList<Any>(), fhirPathEngine.evaluateExpression("10.log(1)", null).toList())
  }

  @Test
  fun `power with positive integer exponent returns decimal`() {
    assertEquals(
      listOf(FhirPathDecimal.fromInt(8)),
      fhirPathEngine.evaluateExpression("2.power(3)", null).toList(),
    )
  }

  @Test
  fun `power with negative integer exponent returns decimal`() {
    assertEquals(
      listOf(FhirPathDecimal.fromString("0.5")),
      fhirPathEngine.evaluateExpression("2.power(-1)", null).toList(),
    )
  }

  @Test
  fun `power of zero to negative exponent returns empty`() {
    assertEquals(emptyList<Any>(), fhirPathEngine.evaluateExpression("0.power(-1)", null).toList())
  }

  @Test
  fun `power overflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine.evaluateExpression("10.0.power(1000)", null).toList(),
    )
  }

  @Test
  fun `round on Quantity value`() {
    val result = fhirPathEngine.evaluateExpression("(1.234 'mg').round(2)", null)
    assertEquals(
      listOf(FhirPathQuantity(FhirPathDecimal.fromString("1.23"), "'mg'")),
      result.toList(),
    )
  }

  @Test
  fun `truncate on Long value`() {
    val result =
      fhirPathEngine.evaluateExpression("%val.truncate()", null, variables = mapOf("val" to 100L))
    assertEquals(listOf(100L), result.toList())
  }

  @Test
  fun `truncate on Quantity value`() {
    val result = fhirPathEngine.evaluateExpression("(-1.6 'mg').truncate()", null)
    assertEquals(listOf(FhirPathQuantity(FhirPathDecimal.fromInt(-1), "'mg'")), result.toList())
  }

  // Math operators

  @Test
  fun `arithmetic operators fail on multi-item operands`() {
    for (op in listOf("*", "/", "+", "-", "div", "mod")) {
      assertFailsWith<IllegalStateException> {
        fhirPathEngine.evaluateExpression("(1 | 2) $op 3", null)
      }
      assertFailsWith<IllegalStateException> {
        fhirPathEngine.evaluateExpression("1 $op (2 | 3)", null)
      }
    }
  }

  @Test
  fun `multiplication integer overflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine.evaluateExpression("2147483647 * 2", null).toList(),
    )
  }

  @Test
  fun `multiplication long overflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine
        .evaluateExpression("%max * 2", null, variables = mapOf("max" to Long.MAX_VALUE))
        .toList(),
    )
  }

  @Test
  fun `addition integer overflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine.evaluateExpression("2147483647 + 1", null).toList(),
    )
  }

  @Test
  fun `addition long overflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine
        .evaluateExpression("%max + 1", null, variables = mapOf("max" to Long.MAX_VALUE))
        .toList(),
    )
  }

  @Test
  fun `subtraction integer underflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine
        .evaluateExpression("%min - 1", null, variables = mapOf("min" to Int.MIN_VALUE))
        .toList(),
    )
  }

  @Test
  fun `subtraction long underflow returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine
        .evaluateExpression("%min - 1", null, variables = mapOf("min" to Long.MIN_VALUE))
        .toList(),
    )
  }

  @Test
  fun `div on Long operands returns Long`() {
    val result =
      fhirPathEngine.evaluateExpression(
        "%a div %b",
        null,
        variables = mapOf("a" to 5_000_000_000L, "b" to 2L),
      )
    assertEquals(listOf(2_500_000_000L), result.toList())
  }

  @Test
  fun `div on Long and Int operands returns Long`() {
    val result = fhirPathEngine.evaluateExpression("%a div 2", null, variables = mapOf("a" to 5L))
    assertEquals(listOf(2L), result.toList())
  }

  @Test
  fun `div on decimal operands returns truncated decimal quotient`() {
    assertEquals(
      listOf(FhirPathDecimal.fromInt(7)),
      fhirPathEngine.evaluateExpression("5.5 div 0.7", null).toList(),
    )
  }

  @Test
  fun `mod on decimal operands returns decimal remainder`() {
    assertEquals(
      listOf(FhirPathDecimal.fromString("0.6")),
      fhirPathEngine.evaluateExpression("5.5 mod 0.7", null).toList(),
    )
  }
}
