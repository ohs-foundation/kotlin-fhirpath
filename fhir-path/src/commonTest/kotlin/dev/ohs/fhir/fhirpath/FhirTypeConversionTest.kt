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

import dev.ohs.fhir.fhirpath.types.FhirPathDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private val engineR4 = FhirPathEngine.forR4()
private val engineR4B = FhirPathEngine.forR4B()
private val engineR5 = FhirPathEngine.forR5()

private const val PATIENT_JSON =
  """
  {
    "resourceType": "Patient",
    "id": "example",
    "meta": {
      "lastUpdated": "2024-06-15T10:30:00Z",
      "profile": ["http://example.org/StructureDefinition/my-patient"]
    },
    "text": {
      "status": "generated",
      "div": "<div xmlns=\"http://www.w3.org/1999/xhtml\">Hello</div>"
    },
    "photo": [
      { "url": "https://example.org/photo.jpg" }
    ]
  }
  """

private const val QUANTITY_SUBTYPES_PARAMETERS_JSON =
  """
  {
    "resourceType": "Parameters",
    "parameter": [
      { "name": "age", "valueAge": { "value": 30, "code": "a", "system": "http://unitsofmeasure.org" } },
      { "name": "duration", "valueDuration": { "value": 2, "code": "h", "system": "http://unitsofmeasure.org" } },
      { "name": "count", "valueCount": { "value": 5, "code": "1", "system": "http://unitsofmeasure.org" } },
      { "name": "distance", "valueDistance": { "value": 1, "code": "km", "system": "http://unitsofmeasure.org" } }
    ]
  }
  """

class FhirTypeConversionTest {

  @Test
  fun `instant, canonical, url, and xhtml convert across R4, R4B, and R5`() {
    val patientR4 = json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PATIENT_JSON)
    val patientR4B = json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(PATIENT_JSON)
    val patientR5 = json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(PATIENT_JSON)

    for ((engine, patient) in
      listOf(engineR4 to patientR4, engineR4B to patientR4B, engineR5 to patientR5)) {
      assertEquals(
        listOf(true),
        engine.evaluateExpression("meta.lastUpdated > @2020-01-01T00:00:00Z", patient).toList(),
      )
      assertEquals(
        listOf(FhirPathDateTime.fromString("2024-06-15T10:30:00Z")),
        engine.evaluateExpression("meta.lastUpdated", patient).toList(),
      )
      assertEquals(
        listOf(true),
        engine
          .evaluateExpression(
            "meta.profile = 'http://example.org/StructureDefinition/my-patient'",
            patient,
          )
          .toList(),
      )
      assertEquals(
        listOf(true),
        engine.evaluateExpression("photo.url = 'https://example.org/photo.jpg'", patient).toList(),
      )
      assertEquals(
        listOf(true),
        engine.evaluateExpression("text.`div`.contains('Hello')", patient).toList(),
      )
    }
  }

  @Test
  fun `R5 integer64 converts to System Long`() {
    val paramsR5 =
      json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(
        """
        {
          "resourceType": "Parameters",
          "parameter": [
            { "name": "big", "valueInteger64": "9000000000" }
          ]
        }
        """
      )
    assertEquals(
      listOf(9_000_000_000L),
      engineR5.evaluateExpression("parameter.value", paramsR5).toList(),
    )
    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("parameter.value > '5000000000'.toLong()", paramsR5).toList(),
    )
    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("parameter.value = '9000000000'.toLong()", paramsR5).toList(),
    )
  }

  @Test
  fun `Quantity subtypes Age, Duration, Count, and Distance convert across R4, R4B, and R5`() {
    val paramsR4 =
      json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(QUANTITY_SUBTYPES_PARAMETERS_JSON)
    val paramsR4B =
      json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(QUANTITY_SUBTYPES_PARAMETERS_JSON)
    val paramsR5 =
      json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(QUANTITY_SUBTYPES_PARAMETERS_JSON)

    for ((engine, params) in
      listOf(engineR4 to paramsR4, engineR4B to paramsR4B, engineR5 to paramsR5)) {
      assertEquals(
        listOf(true),
        engine.evaluateExpression("parameter.where(name = 'age').value = 30 'a'", params).toList(),
      )
      assertEquals(
        listOf(true),
        engine
          .evaluateExpression("parameter.where(name = 'duration').value = 120 'min'", params)
          .toList(),
      )
      assertEquals(
        listOf(true),
        engine.evaluateExpression("parameter.where(name = 'count').value = 5 '1'", params).toList(),
      )
      assertEquals(
        listOf(true),
        engine
          .evaluateExpression("parameter.where(name = 'distance').value = 1000 'm'", params)
          .toList(),
      )
    }
  }
}
