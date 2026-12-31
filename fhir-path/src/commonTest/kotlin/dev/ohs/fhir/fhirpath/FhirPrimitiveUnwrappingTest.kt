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
import dev.ohs.fhir.model.r4.String as FhirString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private val engineR4 = FhirPathEngine.forR4()

private val inactivePatient =
  json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(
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
  )

private val activePatient =
  json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(
    """
    {
      "resourceType": "Patient",
      "id": "p-active",
      "active": true,
      "multipleBirthInteger": 1,
      "name": [{ "family": "Delta" }]
    }
    """
  )

/**
 * Tests that operators and functions lazily unwrap FHIR primitive wrappers to FHIRPath system
 * values before consuming them.
 */
class FhirPrimitiveUnwrappingTest {

  // Boolean operators

  @Test
  fun `not unwraps FHIR boolean`() {
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.not()", inactivePatient).toList(),
    )
    assertEquals(listOf(false), engineR4.evaluateExpression("active.not()", activePatient).toList())
  }

  @Test
  fun `and unwraps FHIR boolean`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active and true", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active and true", activePatient).toList(),
    )
  }

  @Test
  fun `or unwraps FHIR boolean`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active or false", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active or false", activePatient).toList(),
    )
  }

  @Test
  fun `xor unwraps FHIR boolean`() {
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active xor true", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active xor true", activePatient).toList(),
    )
  }

  @Test
  fun `implies unwraps FHIR boolean`() {
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active implies false", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active implies false", activePatient).toList(),
    )
  }

  // Higher-order boolean criteria

  @Test
  fun `iif unwraps FHIR boolean criterion`() {
    assertEquals(
      listOf("no"),
      engineR4.evaluateExpression("iif(active, 'yes', 'no')", inactivePatient).toList(),
    )
    assertEquals(
      listOf("yes"),
      engineR4.evaluateExpression("iif(active, 'yes', 'no')", activePatient).toList(),
    )
  }

  @Test
  fun `where unwraps FHIR boolean criterion`() {
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("Patient.where(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(activePatient),
      engineR4.evaluateExpression("Patient.where(active)", activePatient).toList(),
    )
  }

  @Test
  fun `exists unwraps FHIR boolean criterion`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("Patient.exists(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("Patient.exists(active)", activePatient).toList(),
    )
  }

  @Test
  fun `all unwraps FHIR boolean criterion`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("Patient.all(active)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("Patient.all(active)", activePatient).toList(),
    )
  }

  // Boolean existence aggregates

  @Test
  fun `allTrue unwraps FHIR boolean`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.allTrue()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.allTrue()", activePatient).toList(),
    )
  }

  @Test
  fun `anyTrue unwraps FHIR boolean`() {
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.anyTrue()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.anyTrue()", activePatient).toList(),
    )
  }

  @Test
  fun `allFalse unwraps FHIR boolean`() {
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("active.allFalse()", inactivePatient).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active.allFalse()", activePatient).toList(),
    )
  }

  @Test
  fun `anyFalse unwraps FHIR boolean`() {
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
  fun `allTrue throws on non-boolean item`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name.first().family.allTrue()", inactivePatient)
    }
  }

  // Math, polarity, and string concatenation

  @Test
  fun `div unwraps FHIR integer`() {
    assertEquals(
      listOf(2),
      engineR4.evaluateExpression("5 div multipleBirth", inactivePatient).toList(),
    )
    assertEquals(
      listOf(1),
      engineR4.evaluateExpression("multipleBirth div 2", inactivePatient).toList(),
    )
  }

  @Test
  fun `mod unwraps FHIR integer`() {
    assertEquals(
      listOf(1),
      engineR4.evaluateExpression("5 mod multipleBirth", inactivePatient).toList(),
    )
    assertEquals(
      listOf(2),
      engineR4.evaluateExpression("multipleBirth mod 3", inactivePatient).toList(),
    )
  }

  @Test
  fun `unary minus unwraps FHIR integer`() {
    assertEquals(
      listOf(-2),
      engineR4.evaluateExpression("-multipleBirth", inactivePatient).toList(),
    )
  }

  @Test
  fun `unary plus unwraps FHIR integer`() {
    assertEquals(listOf(2), engineR4.evaluateExpression("+multipleBirth", inactivePatient).toList())
  }

  @Test
  fun `unary plus throws on non-numeric value`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("+name.first().family", inactivePatient)
    }
  }

  @Test
  fun `string concatenation unwraps FHIR string`() {
    assertEquals(
      listOf("Alpha!"),
      engineR4.evaluateExpression("name.first().family & '!'", inactivePatient).toList(),
    )
    assertEquals(
      listOf("!Alpha"),
      engineR4.evaluateExpression("'!' & name.first().family", inactivePatient).toList(),
    )
  }

  // Indexing and subsetting

  @Test
  fun `indexer unwraps FHIR integer`() {
    assertEquals(
      listOf(FhirString(value = "Gamma")),
      engineR4.evaluateExpression("name[multipleBirth].family", inactivePatient).toList(),
    )
  }

  @Test
  fun `indexer returns empty for out-of-bounds index`() {
    assertEquals(emptyList(), engineR4.evaluateExpression("name[99]", inactivePatient).toList())
  }

  @Test
  fun `indexer returns empty for negative index`() {
    assertEquals(emptyList(), engineR4.evaluateExpression("name[-1]", inactivePatient).toList())
  }

  @Test
  fun `indexer returns empty for empty index`() {
    assertEquals(emptyList(), engineR4.evaluateExpression("name[{}]", inactivePatient).toList())
  }

  @Test
  fun `indexer throws on non-integer index`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name['1']", inactivePatient)
    }
  }

  @Test
  fun `indexer throws on multi-item index`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name[0 | 1]", inactivePatient)
    }
  }

  @Test
  fun `skip unwraps FHIR integer`() {
    assertEquals(
      listOf(FhirString(value = "Gamma")),
      engineR4.evaluateExpression("name.skip(multipleBirth).family", inactivePatient).toList(),
    )
  }

  @Test
  fun `skip returns collection unchanged for non-positive count`() {
    assertEquals(
      listOf(FhirString(value = "Alpha"), FhirString(value = "Beta"), FhirString(value = "Gamma")),
      engineR4.evaluateExpression("name.skip(-1).family", inactivePatient).toList(),
    )
    assertEquals(
      listOf(FhirString(value = "Alpha"), FhirString(value = "Beta"), FhirString(value = "Gamma")),
      engineR4.evaluateExpression("name.skip(0).family", inactivePatient).toList(),
    )
  }

  @Test
  fun `skip returns empty for empty count`() {
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("name.skip({})", inactivePatient).toList(),
    )
  }

  @Test
  fun `skip throws on non-integer argument`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name.skip('1')", inactivePatient)
    }
  }

  @Test
  fun `skip throws on multi-item argument`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name.skip(1 | 2)", inactivePatient)
    }
  }

  @Test
  fun `take unwraps FHIR integer`() {
    assertEquals(
      listOf(FhirString(value = "Alpha"), FhirString(value = "Beta")),
      engineR4.evaluateExpression("name.take(multipleBirth).family", inactivePatient).toList(),
    )
  }

  @Test
  fun `take returns empty for non-positive count`() {
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("name.take(-1)", inactivePatient).toList(),
    )
    assertEquals(emptyList(), engineR4.evaluateExpression("name.take(0)", inactivePatient).toList())
  }

  @Test
  fun `take returns empty for empty count`() {
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("name.take({})", inactivePatient).toList(),
    )
  }

  @Test
  fun `take throws on non-integer argument`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name.take('1')", inactivePatient)
    }
  }

  @Test
  fun `take throws on multi-item argument`() {
    assertFailsWith<IllegalStateException> {
      engineR4.evaluateExpression("name.take(1 | 2)", inactivePatient)
    }
  }

  // Function arguments

  @Test
  fun `substring unwraps FHIR integer start and length`() {
    assertEquals(
      listOf("ph"),
      engineR4
        .evaluateExpression(
          "name.first().family.substring(multipleBirth, multipleBirth)",
          inactivePatient,
        )
        .toList(),
    )
  }

  @Test
  fun `substring returns empty string for non-positive length`() {
    assertEquals(
      listOf(""),
      engineR4.evaluateExpression("'abcdefg'.substring(3, -1)", inactivePatient).toList(),
    )
    assertEquals(
      listOf(""),
      engineR4.evaluateExpression("'abcdefg'.substring(3, 0)", inactivePatient).toList(),
    )
  }

  @Test
  fun `lowBoundary unwraps FHIR integer precision`() {
    assertEquals(
      listOf(FhirPathDecimal.fromString("1.45")),
      engineR4.evaluateExpression("1.5.lowBoundary(multipleBirth)", inactivePatient).toList(),
    )
  }

  @Test
  fun `highBoundary unwraps FHIR integer precision`() {
    assertEquals(
      listOf(FhirPathDecimal.fromString("1.55")),
      engineR4.evaluateExpression("1.5.highBoundary(multipleBirth)", inactivePatient).toList(),
    )
  }

  @Test
  fun `extension unwraps FHIR uri argument`() {
    assertEquals(
      listOf(FhirString(value = "ext-val")),
      engineR4
        .evaluateExpression("Patient.extension(identifier.first().system).value", inactivePatient)
        .toList(),
    )
  }

  @Test
  fun `toQuantity unwraps FHIR string unit`() {
    assertEquals(
      listOf(true),
      engineR4
        .evaluateExpression(
          "(1 'kg').toQuantity(Patient.extension('http://example.org/unit').value) = 1000 'g'",
          inactivePatient,
        )
        .toList(),
    )
  }

  @Test
  fun `convertsToQuantity unwraps FHIR string unit`() {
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

  @Test
  fun `trace unwraps FHIR string label`() {
    val labels = mutableListOf<String>()
    engineR4.evaluateExpression("name.trace(name.first().family).given", inactivePatient) { name, _
      ->
      labels.add(name)
    }
    assertTrue("Alpha" in labels)
  }
}
