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

import dev.ohs.fhir.model.r4.Resource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

private val jsonR4 = Json { ignoreUnknownKeys = true }

private const val PATIENT_JSON =
  """{
  "resourceType": "Patient",
  "id": "example",
  "name": [
    {
      "use": "official",
      "family": "Chalmers",
      "given": [
        "Peter",
        "James"
      ]
    },
    {
      "use": "usual",
      "given": [
        "Jim"
      ]
    },
    {
      "use": "maiden",
      "family": "Windsor",
      "given": [
        "Peter",
        "James"
      ]
    }
  ]
}"""

private fun loadPatient(): Resource {
  return jsonR4.decodeFromString(PATIENT_JSON)
}

private val engine = FhirPathEngine.forR4()

/** Evaluates [expression] on [base] and returns the traced values it emits, by trace name. */
private fun traceOf(expression: String, base: Any?): Map<String, List<Any>> {
  val traces = mutableMapOf<String, List<Any>>()
  engine.evaluateExpression(expression, base) { name, values ->
    traces[name] = traces[name].orEmpty() + values
  }
  return traces
}

class TraceTest {

  @Test
  fun `trace captures values without projection`() {
    val traces = traceOf("name.trace('names').given", loadPatient())

    assertEquals(3, traces["names"]!!.size)
  }

  @Test
  fun `trace captures values with projection`() {
    val traces = traceOf("name.trace('families', family).given", loadPatient())

    assertEquals(listOf("Chalmers", "Windsor"), traces["families"])
  }

  @Test
  fun `trace projection supports index variable`() {
    val traces =
      traceOf("name.trace('indexed', \$index.toString() & ':' & family).given", loadPatient())

    assertEquals(listOf("0:Chalmers", "1:", "2:Windsor"), traces["indexed"])
  }

  @Test
  fun `multiple traces with different labels`() {
    val traces =
      traceOf("name.trace('all').where(use = 'official').trace('official').given", loadPatient())

    assertEquals(3, traces["all"]!!.size)
    assertEquals(1, traces["official"]!!.size)
  }

  @Test
  fun `no trace in expression does not invoke handler`() {
    val traces = traceOf("name.given", loadPatient())

    assertTrue(traces.isEmpty())
  }

  @Test
  fun `trace handler only receives values from its own evaluation`() {
    val patient = loadPatient()
    val first = mutableListOf<String>()
    val second = mutableListOf<String>()

    engine.evaluateExpression("name.trace('first')", patient) { name, _ -> first.add(name) }
    engine.evaluateExpression("name.trace('second')", patient) { name, _ -> second.add(name) }

    assertEquals(listOf("first"), first)
    assertEquals(listOf("second"), second)
  }

  @Test
  fun `trace does not alter evaluation result`() {
    val patient = loadPatient()
    val withTrace = engine.evaluateExpression("name.trace('t').given.count()", patient) { _, _ -> }
    val withoutTrace = engine.evaluateExpression("name.given.count()", patient)

    assertEquals(withoutTrace.toList(), withTrace.toList())
  }

  @Test
  fun `trace without a handler returns its input`() {
    val result = engine.evaluateExpression("name.trace('t', family).given.count()", loadPatient())

    assertEquals(listOf(5), result.toList())
  }
}
