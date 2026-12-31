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

import dev.ohs.fhir.model.r4.HumanName
import dev.ohs.fhir.model.r4.Patient
import dev.ohs.fhir.model.r4.String as FhirString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val fhirPathEngine = FhirPathEngine.forR4()

class CoalesceTest {

  @Test
  fun `coalesce returns first non-empty argument`() {
    assertEquals(
      listOf("a"),
      fhirPathEngine.evaluateExpression("coalesce('a', 'b')", null).toList(),
    )
  }

  @Test
  fun `coalesce skips empty arguments`() {
    assertEquals(
      listOf("c"),
      fhirPathEngine.evaluateExpression("coalesce({}, {}, 'c')", null).toList(),
    )
  }

  @Test
  fun `coalesce returns empty when all arguments are empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine.evaluateExpression("coalesce({}, {})", null).toList(),
    )
  }

  @Test
  fun `coalesce preserves multi-item collection`() {
    assertEquals(
      listOf(1, 2),
      fhirPathEngine.evaluateExpression("coalesce({}, (1 | 2), 3)", null).toList(),
    )
  }

  @Test
  fun `coalesce short-circuits arguments after first non-empty result`() {
    assertEquals(
      listOf("a"),
      fhirPathEngine.evaluateExpression("coalesce('a', (1 | 2) + 3)", null).toList(),
    )
  }

  @Test
  fun `coalesce evaluates arguments against receiver collection`() {
    val patient = Patient(name = listOf(HumanName(given = listOf(FhirString(value = "Jane")))))

    assertEquals(
      listOf("Jane"),
      fhirPathEngine
        .evaluateExpression("Patient.name.coalesce(family, given).getValue()", patient)
        .toList(),
    )
  }

  @Test
  fun `coalesce preserves outer this variable when invoked on collection`() {
    val patient = Patient(id = "p1", name = listOf(HumanName(id = "n1")))

    assertEquals(
      listOf("p1"),
      fhirPathEngine.evaluateExpression("Patient.name.coalesce(\$this.id)", patient).toList(),
    )
  }

  @Test
  fun `coalesce throws when called with no arguments`() {
    assertFailsWith<IllegalStateException> { fhirPathEngine.evaluateExpression("coalesce()", null) }
  }
}
