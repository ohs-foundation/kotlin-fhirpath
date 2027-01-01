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
    "active": true,
    "gender": "male",
    "name": [{ "family": "Chalmers" }]
  }
  """

private const val BUNDLE_JSON = """{ "resourceType": "Bundle", "type": "collection" }"""
private const val BINARY_JSON = """{ "resourceType": "Binary", "contentType": "text/plain" }"""
private const val PATIENT_WITH_META_JSON =
  """
  {
    "resourceType": "Patient",
    "id": "p1",
    "meta": {
      "profile": ["http://example.org/StructureDefinition/p"],
      "tag": [{ "system": "http://example.org/tags", "code": "t1" }]
    },
    "text": {
      "status": "generated",
      "div": "<div xmlns=\"http://www.w3.org/1999/xhtml\">hi</div>"
    }
  }
  """

private const val BUNDLE_WITH_PATIENT_JSON =
  """{ "resourceType": "Bundle", "id": "b1", "type": "collection", "entry": [{ "resource": $PATIENT_WITH_META_JSON }] }"""

private const val PARAMETERS_JSON =
  """
  {
    "resourceType": "Parameters",
    "parameter": [
      { "name": "age", "valueAge": { "value": 30, "code": "a", "system": "http://unitsofmeasure.org" } }
    ]
  }
  """

class TypeHierarchyTest {

  @Test
  fun `primitives and complex types inherit from Element and Base rather than Resource`() {
    val patientR4 = json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PATIENT_JSON)
    val patientR4B = json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(PATIENT_JSON)
    val patientR5 = json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(PATIENT_JSON)

    for ((engine, patient) in
      listOf(engineR4 to patientR4, engineR4B to patientR4B, engineR5 to patientR5)) {
      assertEquals(listOf(false), engine.evaluateExpression("active is Resource", patient).toList())
      assertEquals(
        listOf(false),
        engine.evaluateExpression("active is DomainResource", patient).toList(),
      )
      assertEquals(listOf(true), engine.evaluateExpression("active is Element", patient).toList())
      assertEquals(listOf(true), engine.evaluateExpression("active is Base", patient).toList())

      assertEquals(
        listOf(false),
        engine.evaluateExpression("name.first() is Resource", patient).toList(),
      )
      assertEquals(
        listOf(false),
        engine.evaluateExpression("name.first() is DomainResource", patient).toList(),
      )
      assertEquals(
        listOf(true),
        engine.evaluateExpression("name.first() is Element", patient).toList(),
      )
      assertEquals(
        listOf(true),
        engine.evaluateExpression("name.first() is Base", patient).toList(),
      )
    }
  }

  @Test
  fun `resources distinguish DomainResource from direct Resource subtypes across FHIR versions`() {
    val versions =
      listOf(
        Triple(
          engineR4,
          json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PATIENT_JSON),
          listOf(
            json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(BUNDLE_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(BINARY_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PARAMETERS_JSON),
          ),
        ),
        Triple(
          engineR4B,
          json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(PATIENT_JSON),
          listOf(
            json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(BUNDLE_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(BINARY_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(PARAMETERS_JSON),
          ),
        ),
        Triple(
          engineR5,
          json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(PATIENT_JSON),
          listOf(
            json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(BUNDLE_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(BINARY_JSON),
            json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(PARAMETERS_JSON),
          ),
        ),
      )

    for ((engine, patient, nonDomainResources) in versions) {
      assertEquals(listOf(true), engine.evaluateExpression("\$this is Resource", patient).toList())
      assertEquals(
        listOf(true),
        engine.evaluateExpression("\$this is DomainResource", patient).toList(),
      )
      assertEquals(listOf(false), engine.evaluateExpression("\$this is Element", patient).toList())
      assertEquals(
        listOf(patient),
        engine.evaluateExpression("\$this as DomainResource", patient).toList(),
      )

      for (resource in nonDomainResources) {
        assertEquals(
          listOf(true),
          engine.evaluateExpression("\$this is Resource", resource).toList(),
        )
        assertEquals(
          listOf(false),
          engine.evaluateExpression("\$this is DomainResource", resource).toList(),
        )
        assertEquals(
          listOf(resource),
          engine.evaluateExpression("\$this as Resource", resource).toList(),
        )
        assertEquals(
          emptyList(),
          engine.evaluateExpression("\$this as DomainResource", resource).toList(),
        )
      }
    }
  }

  @Test
  fun `a leading base type name selects the resource like its own type name does`() {
    val versions =
      listOf(
        Triple(
          engineR4,
          json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PATIENT_WITH_META_JSON),
          json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(BUNDLE_WITH_PATIENT_JSON),
        ),
        Triple(
          engineR4B,
          json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(PATIENT_WITH_META_JSON),
          json.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(BUNDLE_WITH_PATIENT_JSON),
        ),
        Triple(
          engineR5,
          json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(PATIENT_WITH_META_JSON),
          json.decodeFromString<dev.ohs.fhir.model.r5.Resource>(BUNDLE_WITH_PATIENT_JSON),
        ),
      )

    for ((engine, patient, bundle) in versions) {
      val profile = "'http://example.org/StructureDefinition/p'"
      for (path in
        listOf(
          "Resource.meta.profile",
          "DomainResource.meta.profile",
          "Patient.meta.profile",
          "meta.profile",
        )) {
        assertEquals(listOf(true), engine.evaluateExpression("$path = $profile", patient).toList())
      }
      assertEquals(
        listOf(true),
        engine.evaluateExpression("Resource.meta.tag.code = 't1'", patient).toList(),
      )
      assertEquals(
        engine.evaluateExpression("meta", patient).toList(),
        engine.evaluateExpression("Resource.meta", patient).toList(),
      )
      assertEquals(
        engine.evaluateExpression("text", patient).toList(),
        engine.evaluateExpression("DomainResource.text", patient).toList(),
      )
      assertEquals(1, engine.evaluateExpression("DomainResource.text", patient).size)
      assertEquals(
        emptyList(),
        engine.evaluateExpression("Observation.meta.profile", patient).toList(),
      )

      val entryResource = engine.evaluateExpression("entry.resource", bundle).single()
      assertEquals(
        listOf(true),
        engine.evaluateExpression("Resource.id = 'p1'", entryResource, resource = bundle).toList(),
      )
      assertEquals(listOf(true), engine.evaluateExpression("Resource.id = 'b1'", bundle).toList())
      assertEquals(emptyList(), engine.evaluateExpression("DomainResource.id", bundle).toList())

      // A type name only resolves at the start of an expression, not after a dot.
      assertEquals(
        emptyList(),
        engine.evaluateExpression("Bundle.entry.resource.Resource.id", bundle).toList(),
      )
      assertEquals(
        emptyList(),
        engine.evaluateExpression("Bundle.entry.resource.Bundle.id", bundle).toList(),
      )
    }
  }

  @Test
  fun `FHIR and System primitive namespaces are isolated`() {
    val patientR4 = json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PATIENT_JSON)

    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("gender is System.String", patientR4).toList(),
    )
    assertEquals(
      listOf(false),
      engineR4.evaluateExpression("active is System.Boolean", patientR4).toList(),
    )
    assertEquals(listOf(false), engineR4.evaluateExpression("true is FHIR.boolean", null).toList())
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("active.as(System.Boolean)", patientR4).toList(),
    )
    assertEquals(
      emptyList(),
      engineR4.evaluateExpression("active.ofType(System.Boolean)", patientR4).toList(),
    )
    assertEquals(listOf(true), engineR4.evaluateExpression("(10 'mg') is Quantity", null).toList())
  }

  @Test
  fun `as and ofType match subtypes per FHIRPath STU3 specification`() {
    val paramsR4 = json.decodeFromString<dev.ohs.fhir.model.r4.Resource>(PARAMETERS_JSON)
    val patientR4 = json.decodeFromString<dev.ohs.fhir.model.r4.Patient>(PATIENT_JSON)

    assertEquals(1, engineR4.evaluateExpression("parameter.value.as(Quantity)", paramsR4).size)
    assertEquals(1, engineR4.evaluateExpression("parameter.value.ofType(Quantity)", paramsR4).size)
    assertEquals(
      listOf(patientR4.gender!!),
      engineR4.evaluateExpression("gender.as(string)", patientR4).toList(),
    )
    assertEquals(
      listOf(patientR4.gender!!),
      engineR4.evaluateExpression("gender.ofType(string)", patientR4).toList(),
    )

    val dosageR4 = dev.ohs.fhir.model.r4.Dosage()
    assertEquals(
      1,
      engineR4.evaluateExpression("(\$this as BackboneElement).count()", dosageR4).single(),
    )
    assertEquals(
      1,
      engineR4.evaluateExpression("ofType(BackboneElement).count()", dosageR4).single(),
    )
  }

  @Test
  fun `R4 SubstanceAmount inherits through BackboneElement to Element and Base`() {
    val substanceAmount = dev.ohs.fhir.model.r4.SubstanceAmount()

    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("\$this is SubstanceAmount", substanceAmount).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("\$this is BackboneElement", substanceAmount).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("\$this is Element", substanceAmount).toList(),
    )
    assertEquals(
      listOf(true),
      engineR4.evaluateExpression("\$this is Base", substanceAmount).toList(),
    )
  }

  @Test
  fun `R5 data types and xhtml follow the R5 abstract type hierarchy`() {
    val patientR5 =
      dev.ohs.fhir.model.r5.Patient(
        active = dev.ohs.fhir.model.r5.Boolean(value = true),
        name =
          listOf(
            dev.ohs.fhir.model.r5.HumanName(
              family = dev.ohs.fhir.model.r5.String(value = "Chalmers")
            )
          ),
        contact = listOf(dev.ohs.fhir.model.r5.Patient.Contact()),
      )
    val dosageR5 = dev.ohs.fhir.model.r5.Dosage()
    val xhtmlR5 =
      dev.ohs.fhir.model.r5.Xhtml(value = "<div xmlns=\"http://www.w3.org/1999/xhtml\"/>")

    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("active is PrimitiveType", patientR5).toList(),
    )
    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("active is DataType", patientR5).toList(),
    )
    assertEquals(listOf(true), engineR5.evaluateExpression("active is Element", patientR5).toList())
    assertEquals(listOf(true), engineR5.evaluateExpression("active is Base", patientR5).toList())

    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("name.first() is DataType", patientR5).toList(),
    )
    assertEquals(
      listOf(false),
      engineR5.evaluateExpression("name.first() is PrimitiveType", patientR5).toList(),
    )

    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("\$this is BackboneType", dosageR5).toList(),
    )
    assertEquals(listOf(true), engineR5.evaluateExpression("\$this is DataType", dosageR5).toList())
    assertEquals(listOf(true), engineR5.evaluateExpression("\$this is Element", dosageR5).toList())
    assertEquals(
      listOf(false),
      engineR5.evaluateExpression("\$this is BackboneElement", dosageR5).toList(),
    )

    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("contact.first() is BackboneElement", patientR5).toList(),
    )
    assertEquals(
      listOf(true),
      engineR5.evaluateExpression("contact.first() is Element", patientR5).toList(),
    )
    assertEquals(
      listOf(false),
      engineR5.evaluateExpression("contact.first() is DataType", patientR5).toList(),
    )
    assertEquals(
      listOf(false),
      engineR5.evaluateExpression("contact.first() is BackboneType", patientR5).toList(),
    )

    assertEquals(listOf(true), engineR5.evaluateExpression("\$this is Element", xhtmlR5).toList())
    assertEquals(listOf(true), engineR5.evaluateExpression("\$this is Base", xhtmlR5).toList())
    assertEquals(
      listOf(false),
      engineR5.evaluateExpression("\$this is PrimitiveType", xhtmlR5).toList(),
    )
    assertEquals(listOf(false), engineR5.evaluateExpression("\$this is DataType", xhtmlR5).toList())
  }
}
