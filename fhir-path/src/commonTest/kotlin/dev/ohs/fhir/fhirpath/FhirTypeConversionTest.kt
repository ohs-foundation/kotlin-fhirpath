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
import dev.ohs.fhir.fhirpath.types.FhirPathDecimal
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private val engineR4 = FhirPathEngine.forR4()
private val engineR4B = FhirPathEngine.forR4B()
private val engineR5 = FhirPathEngine.forR5()

private data class VersionedFixture(
  val version: String,
  val engine: FhirPathEngine,
  val resource: Any,
)

private fun decodeAcrossVersions(resourceJson: String): List<VersionedFixture> =
  listOf(
    VersionedFixture(
      "R4",
      engineR4,
      json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(resourceJson),
    ),
    VersionedFixture(
      "R4B",
      engineR4B,
      json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(resourceJson),
    ),
    VersionedFixture(
      "R5",
      engineR5,
      json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(resourceJson),
    ),
  )

private fun assertEvaluatesAcrossVersions(
  fixtures: List<VersionedFixture>,
  expression: String,
  expected: List<Any>,
) {
  for ((version, engine, resource) in fixtures) {
    assertEquals(
      expected,
      engine.evaluateExpression(expression, resource).toList(),
      "Unexpected result for $version: $expression",
    )
  }
}

private val patientFixtures =
  decodeAcrossVersions(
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
  )

private val extensionOnlyInstantFixtures =
  decodeAcrossVersions(
    """
    {
      "resourceType": "Patient",
      "meta": {
        "_lastUpdated": {
          "extension": [
            { "url": "http://example.org/ext", "valueString": "unknown" }
          ]
        }
      }
    }
    """
  )

private val quantitySubtypeFixtures =
  decodeAcrossVersions(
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
  )

private val decimalObservationFixtures =
  decodeAcrossVersions(
    """
    {
      "resourceType": "Observation",
      "status": "final",
      "code": {},
      "valueQuantity": { "value": 0.90, "code": "kg" }
    }
    """
  )

private val integer64ParamsR5 =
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

/**
 * Tests FHIR-to-FHIRPath system type conversions across R4, R4B, and R5.
 *
 * See [FHIR Types in FHIRPath](https://hl7.org/fhir/R5/fhirpath.html#types).
 */
class FhirTypeConversionTest {

  // instant -> System.DateTime

  @Test
  fun `instant unwraps to DateTime`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "meta.lastUpdated.getValue()",
      listOf(FhirPathDateTime.fromString("2024-06-15T10:30:00Z")),
    )
  }

  @Test
  fun `instant compares with DateTime literal`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "meta.lastUpdated > @2020-01-01T00:00:00Z",
      listOf(true),
    )
  }

  @Test
  fun `instant equals DateTime literal across timezone offsets`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "meta.lastUpdated = @2024-06-15T06:30:00-04:00",
      listOf(true),
    )
  }

  @Test
  fun `instant without value preserves extensions`() {
    assertEvaluatesAcrossVersions(
      extensionOnlyInstantFixtures,
      "meta.lastUpdated.extension('http://example.org/ext').value.getValue()",
      listOf("unknown"),
    )
  }

  // canonical -> System.String

  @Test
  fun `canonical unwraps to String`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "meta.profile.getValue()",
      listOf("http://example.org/StructureDefinition/my-patient"),
    )
  }

  @Test
  fun `canonical compares with String literal`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "meta.profile = 'http://example.org/StructureDefinition/my-patient'",
      listOf(true),
    )
  }

  // url -> System.String

  @Test
  fun `url unwraps to String`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "photo.url.getValue()",
      listOf("https://example.org/photo.jpg"),
    )
  }

  @Test
  fun `url compares with String literal`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "photo.url = 'https://example.org/photo.jpg'",
      listOf(true),
    )
  }

  // xhtml -> System.String

  @Test
  fun `xhtml unwraps to String`() {
    assertEvaluatesAcrossVersions(
      patientFixtures,
      "text.`div`.getValue()",
      listOf("<div xmlns=\"http://www.w3.org/1999/xhtml\">Hello</div>"),
    )
  }

  @Test
  fun `xhtml works with string functions`() {
    assertEvaluatesAcrossVersions(patientFixtures, "text.`div`.contains('Hello')", listOf(true))
  }

  // integer64 -> System.Long (R5 only)

  @Test
  fun `R5 integer64 unwraps to Long`() {
    assertEquals(
      listOf(9_000_000_000L),
      engineR5.evaluateExpression("parameter.value.getValue()", integer64ParamsR5).toList(),
    )
  }

  @Test
  fun `R5 integer64 equals Long`() {
    assertEquals(
      listOf(true),
      engineR5
        .evaluateExpression("parameter.value = '9000000000'.toLong()", integer64ParamsR5)
        .toList(),
    )
  }

  @Test
  fun `R5 integer64 compares with Long`() {
    assertEquals(
      listOf(true),
      engineR5
        .evaluateExpression("parameter.value > '5000000000'.toLong()", integer64ParamsR5)
        .toList(),
    )
  }

  // Quantity subtypes -> System.Quantity

  @Test
  fun `Age unwraps to Quantity`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'age').value.toQuantity()",
      listOf(FhirPathQuantity(value = FhirPathDecimal.fromInt(30), unit = "a")),
    )
  }

  @Test
  fun `Age compares with Quantity literal`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'age').value = 30 'a'",
      listOf(true),
    )
  }

  @Test
  fun `Duration unwraps to Quantity`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'duration').value.toQuantity()",
      listOf(FhirPathQuantity(value = FhirPathDecimal.fromInt(2), unit = "h")),
    )
  }

  @Test
  fun `Duration compares with Quantity literal using unit conversion`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'duration').value = 120 'min'",
      listOf(true),
    )
  }

  @Test
  fun `Count unwraps to Quantity`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'count').value.toQuantity()",
      listOf(FhirPathQuantity(value = FhirPathDecimal.fromInt(5), unit = "1")),
    )
  }

  @Test
  fun `Count compares with Quantity literal`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'count').value = 5 '1'",
      listOf(true),
    )
  }

  @Test
  fun `Distance unwraps to Quantity`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'distance').value.toQuantity()",
      listOf(FhirPathQuantity(value = FhirPathDecimal.fromInt(1), unit = "km")),
    )
  }

  @Test
  fun `Distance compares with Quantity literal using unit conversion`() {
    assertEvaluatesAcrossVersions(
      quantitySubtypeFixtures,
      "parameter.where(name = 'distance').value = 1000 'm'",
      listOf(true),
    )
  }

  // decimal / Quantity decimal precision -> System.Decimal / System.Quantity

  @Test
  fun `decimal preserves trailing zeros when converted to Decimal`() {
    for ((version, engine, resource) in decimalObservationFixtures) {
      val result =
        engine.evaluateExpression("Observation.value.value.getValue()", resource).single()
      val decimal = assertIs<FhirPathDecimal>(result, "Expected FhirPathDecimal for $version")
      assertEquals("0.90", decimal.toString(), "Unexpected decimal string for $version")
      assertEquals(2, decimal.decimalPlaces, "Unexpected decimalPlaces for $version")
    }
  }

  @Test
  fun `Quantity with decimal value preserves precision when converted to Quantity`() {
    for ((version, engine, resource) in decimalObservationFixtures) {
      val result = engine.evaluateExpression("Observation.value.toQuantity()", resource).single()
      val quantity = assertIs<FhirPathQuantity>(result, "Expected FhirPathQuantity for $version")
      assertEquals(
        FhirPathDecimal.fromString("0.90"),
        quantity.value,
        "Unexpected quantity value for $version",
      )
      assertEquals(2, quantity.value?.decimalPlaces, "Unexpected decimalPlaces for $version")
      assertEquals("kg", quantity.unit, "Unexpected unit for $version")
    }
  }
}
