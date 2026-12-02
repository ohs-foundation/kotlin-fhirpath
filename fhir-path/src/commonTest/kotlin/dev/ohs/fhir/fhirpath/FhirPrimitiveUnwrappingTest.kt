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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private val engineR4 = FhirPathEngine.forR4()

private const val INACTIVE_PATIENT_JSON =
  """
  {
    "resourceType": "Patient",
    "id": "p-inactive",
    "identifier": [
      { "system": "http://example.org/StructureDefinition/my-patient" }
    ],
    "extension": [
      {
        "url": "http://example.org/StructureDefinition/my-patient",
        "valueString": "ext-val"
      },
      {
        "url": "http://example.org/unit",
        "valueString": "g"
      }
    ],
    "active": false,
    "multipleBirthInteger": 2,
    "name": [
      { "family": "Alpha", "given": ["Ann"] },
      { "family": "Beta", "given": ["Ben"] },
      { "family": "Gamma", "given": ["Gus"] }
    ]
  }
  """

private const val ACTIVE_PATIENT_JSON =
  """
  {
    "resourceType": "Patient",
    "id": "p-active",
    "active": true,
    "multipleBirthInteger": 1,
    "name": [{ "family": "Delta" }]
  }
  """

class FhirPrimitiveUnwrappingTest {

  private val inactivePatient =
    json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(INACTIVE_PATIENT_JSON)
  private val activePatient =
    json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(ACTIVE_PATIENT_JSON)

  @Test
  fun `boolean operators unwrap FHIR boolean values`() {
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.not()", inactivePatient).toList(),
    )
    assertEquals(listOf(false), engineR4.evaluateExpression("active.not()", activePatient).toList())
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active and true", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active and true", activePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active or false", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active or false", activePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active xor true", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active xor true", activePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active implies false", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active implies false", activePatient).toList(),
    )
  }

  @Test
  fun `where, exists, all, and iif unwrap FHIR boolean criteria`() {
    assertEquals(
      listOf("no"),
      engineR4.evaluateExpression("iif(active, 'yes', 'no')", inactivePatient).toList(),
    )
    assertEquals(
      listOf("yes"),
      engineR4.evaluateExpression("iif(active, 'yes', 'no')", activePatient).toList(),
    )
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("Patient.where(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(activePatient),
      engineR4.evaluateExpression("Patient.where(active)", activePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("Patient.exists(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("Patient.exists(active)", activePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("Patient.all(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("Patient.all(active)", activePatient).toList(),
    )
  }

  @Test
  fun `allTrue, anyTrue, allFalse, and anyFalse unwrap FHIR booleans`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.allTrue()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.allTrue()", activePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.anyTrue()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.anyTrue()", activePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.allFalse()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.allFalse()", activePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.anyFalse()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.anyFalse()", activePatient).toList(),
    )
  }

  @Test
  fun `math, polarity, string concat, subsetting, substring, boundary, extension, and toQuantity unwrap FHIR primitives`() {
    assertEquals(
      listOf(2),
      engineR4.evaluateExpression("5 div multipleBirth", inactivePatient).toList(),
    )
    assertEquals(
      listOf(1),
      engineR4.evaluateExpression("5 mod multipleBirth", inactivePatient).toList(),
    )
    assertEquals(
      listOf(-2),
      engineR4.evaluateExpression("-multipleBirth", inactivePatient).toList(),
    )
    assertEquals(listOf(2), engineR4.evaluateExpression("+multipleBirth", inactivePatient).toList())
    assertEquals(
      listOf("Alpha!"),
      engineR4.evaluateExpression("name.first().family & '!'", inactivePatient).toList(),
    )

    assertEquals(
      listOf("Gamma"),
      engineR4.evaluateExpression("name[multipleBirth].family", inactivePatient).toList(),
    )
    assertEquals(emptyList(), engineR4.evaluateExpression("name[99]", inactivePatient).toList())
    assertEquals(emptyList(), engineR4.evaluateExpression("name[-1]", inactivePatient).toList())
    assertEquals(
      listOf("Gamma"),
      engineR4.evaluateExpression("name.skip(multipleBirth).family", inactivePatient).toList(),
    )
    assertEquals(
      listOf("Alpha", "Beta"),
      engineR4.evaluateExpression("name.take(multipleBirth).family", inactivePatient).toList(),
    )
    assertEquals(
      listOf("ph"),
      engineR4
        .evaluateExpression(
          "name.first().family.substring(multipleBirth, multipleBirth)",
          inactivePatient,
        )
        .toList(),
    )
    assertEquals(
      listOf(FhirPathDecimal.fromString("1.45")),
      engineR4.evaluateExpression("1.5.lowBoundary(multipleBirth)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(FhirPathDecimal.fromString("1.55")),
      engineR4.evaluateExpression("1.5.highBoundary(multipleBirth)", inactivePatient).toList(),
    )
    assertEquals(
      listOf("ext-val"),
      engineR4
        .evaluateExpression("Patient.extension(identifier.first().system).value", inactivePatient)
        .toList(),
    )
    assertEquals(
      listOf(true),
      engineR4
        .evaluateExpression(
          "(1 'kg').toQuantity(Patient.extension('http://example.org/unit').value) = 1000 'g'",
          inactivePatient,
        )
        .toList(),
    )
    assertEquals(
      listOf(true),
      engineR4
        .evaluateExpression(
          "(1 'kg').convertsToQuantity(Patient.extension('http://example.org/unit').value)",
          inactivePatient,
        )
        .toList(),
    )
  }
}
