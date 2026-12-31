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

import dev.ohs.fhir.model.r4.Bundle
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.Device
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.HumanName
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Patient
import dev.ohs.fhir.model.r4.Reference
import dev.ohs.fhir.model.r4.Resource
import dev.ohs.fhir.model.r4.String as FhirString
import dev.ohs.fhir.model.r4.terminologies.BundleType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

private val json = Json { ignoreUnknownKeys = true }

private fun observation(subject: String): Resource =
  json.decodeFromString(
    """
    {
      "resourceType": "Observation",
      "contained": [{"resourceType": "Patient", "id": "p1"}],
      "status": "final",
      "code": {"text": "test"},
      "subject": $subject
    }
    """
  )

private fun carePlan(id: String, goal: String): Resource =
  json.decodeFromString(
    """
    {
      "resourceType": "CarePlan",
      "id": "$id",
      "contained": [
        {
          "resourceType": "Goal",
          "id": "goal",
          "lifecycleStatus": "active",
          "description": {"text": "$goal"},
          "subject": {"reference": "Patient/f001"}
        }
      ],
      "status": "active",
      "intent": "plan",
      "subject": {"reference": "Patient/f001"},
      "goal": [{"reference": "#goal"}]
    }
    """
  )

private fun medicationRequest(medication: String): Resource =
  json.decodeFromString(
    """
    {
      "resourceType": "MedicationRequest",
      "contained": [
        {"resourceType": "Medication", "id": "med1", "code": {"text": "$medication"}}
      ],
      "status": "active",
      "intent": "order",
      "medicationReference": {"reference": "#med1"},
      "subject": {"reference": "Patient/p2"}
    }
    """
  )

private fun bundle(vararg resources: Resource): Resource =
  Bundle(
    type = Enumeration(value = BundleType.Collection),
    entry = resources.map { Bundle.Entry(resource = it) },
  )

/** Tests for `resolve()`; see [specification](https://hl7.org/fhir/R5/fhirpath.html#functions). */
class ResolveTest {
  private val resources =
    mapOf(
      "Patient/p2" to Patient(id = "p2"),
      "http://example.org/fhir/Patient/p3" to Patient(id = "p3"),
      "Device/d1" to Device(id = "d1"),
      "Patient/p4" to
        json.decodeFromString<Resource>(
          """
          {
            "resourceType": "Patient",
            "id": "p4",
            "contained": [{"resourceType": "Practitioner", "id": "pr1"}],
            "generalPractitioner": [{"reference": "#pr1"}]
          }
          """
        ),
    )
  private val calls = mutableListOf<String>()
  private val fhirPathEngine =
    FhirPathEngine.forR4 {
      resolveReference = { reference ->
        calls += reference
        resources[reference]
      }
    }

  private fun ids(expression: String, resource: Resource?) =
    fhirPathEngine.evaluateExpression(expression, resource).values()

  /** The items of a result, with the value of a FHIR string in place of the FHIR string. */
  private fun Collection<Any>.values() = map { (it as? FhirString)?.value ?: it }

  @Test
  fun `resolves a contained resource without calling resolveReference`() {
    assertEquals(
      listOf("p1"),
      ids("Observation.subject.resolve().id", observation("""{"reference": "#p1"}""")),
    )
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `resolves a contained resource when the context is an element of the resource`() {
    val observation = observation("""{"reference": "#p1"}""") as Observation
    listOf("resolve().id", "'#p1'.resolve().id").forEach {
      assertEquals(
        listOf("p1"),
        fhirPathEngine.evaluateExpression(it, observation.subject, resource = observation).toList(),
      )
    }
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `resolves a contained resource without a resolveReference function`() {
    assertEquals(
      listOf("p1"),
      FhirPathEngine.forR4()
        .evaluateExpression(
          "Observation.subject.resolve().id",
          observation("""{"reference": "#p1"}"""),
        )
        .toList(),
    )
  }

  @Test
  fun `ignores a reference to a contained resource that is not there`() {
    assertEquals(
      emptyList(),
      ids("Observation.subject.resolve()", observation("""{"reference": "#p9"}""")),
    )
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `resolves a contained resource in the resource that holds the reference`() {
    val bundle = bundle(carePlan("f002", "Lung surgery"), carePlan("f003", "Abscess removal"))
    assertEquals(
      listOf("Lung surgery", "Abscess removal"),
      ids("Bundle.entry.resource.goal.resolve().description.text", bundle),
    )
    assertEquals(
      listOf("f003"),
      ids(
        "Bundle.entry.resource.where(goal.resolve().description.text = 'Abscess removal').id",
        bundle,
      ),
    )
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `resolves a contained resource when the Reference is the value of a choice element`() {
    assertEquals(
      listOf("warfarin", "amoxicillin"),
      ids(
        "Bundle.entry.resource.medication.resolve().code.text",
        bundle(medicationRequest("warfarin"), medicationRequest("amoxicillin")),
      ),
    )
  }

  @Test
  fun `resolves a contained resource in a resource held by a variable`() {
    val evaluated = medicationRequest("amoxicillin")
    val current = medicationRequest("warfarin")
    fun resolve(expression: String, variable: Any) =
      fhirPathEngine
        .evaluateExpression(expression, evaluated, variables = mapOf("current" to variable))
        .values()

    val resolved = "medication.resolve().code.text"
    assertEquals(listOf("amoxicillin"), resolve(resolved, current))
    assertEquals(listOf("warfarin"), resolve("%current.$resolved", current))
    assertEquals(listOf("warfarin"), resolve("%current.$resolved", listOf(current)))
    assertEquals(listOf("warfarin"), resolve("%current.entry.resource.$resolved", bundle(current)))
    assertEquals(
      listOf("warfarin"),
      resolve("%current.medication.reference.resolve().code.text", current),
    )
  }

  @Test
  fun `ignores a Reference to a contained resource when the Reference is not in a resource`() {
    assertEquals(
      emptyList(),
      fhirPathEngine
        .evaluateExpression(
          "%reference.resolve()",
          observation("""{"reference": "#p1"}"""),
          variables = mapOf("reference" to Reference(reference = FhirString(value = "#p1"))),
        )
        .toList(),
    )
  }

  @Test
  fun `ignores a Reference object used in two resources that contain different resources`() {
    val first = observation("""{"reference": "#p1"}""") as Observation
    val second = first.copy(contained = listOf(Patient(id = "p1", language = Code(value = "fr"))))
    assertEquals(emptyList(), ids("Bundle.entry.resource.subject.resolve()", bundle(first, second)))
  }

  @Test
  fun `resolves a Reference object used in two resources that contain the same resource`() {
    val first = observation("""{"reference": "#p1"}""") as Observation
    val second = first.copy(id = "o2")
    assertEquals(
      listOf("p1", "p1"),
      ids("Bundle.entry.resource.subject.resolve().id", bundle(first, second)),
    )
  }

  @Test
  fun `resolves a contained resource in a resource held by Parameters`() {
    val parameters: Resource =
      json.decodeFromString(
        """
        {
          "resourceType": "Parameters",
          "parameter": [
            {
              "name": "observation",
              "resource": {
                "resourceType": "Observation",
                "contained": [{"resourceType": "Patient", "id": "p1"}],
                "status": "final",
                "code": {"text": "test"},
                "subject": {"reference": "#p1"}
              }
            }
          ]
        }
        """
      )
    assertEquals(
      listOf("p1"),
      ids("Parameters.parameter.resource.subject.resolve().id", parameters),
    )
  }

  @Test
  fun `resolves a reference between two contained resources`() {
    val observation: Resource =
      json.decodeFromString(
        """
        {
          "resourceType": "Observation",
          "contained": [
            {
              "resourceType": "Patient",
              "id": "p1",
              "generalPractitioner": [{"reference": "#pr1"}]
            },
            {"resourceType": "Practitioner", "id": "pr1"}
          ],
          "status": "final",
          "code": {"text": "test"},
          "subject": {"reference": "#p1"}
        }
        """
      )
    val expression = "Observation.subject.resolve().generalPractitioner.resolve().id"
    assertEquals(listOf("pr1"), ids(expression, observation))
    // The container resource is the same when the contained Patient is also a variable.
    val variables = mapOf("patient" to (observation as Observation).contained.first())
    listOf(expression, "%patient.generalPractitioner.resolve().id").forEach {
      assertEquals(
        listOf("pr1"),
        fhirPathEngine.evaluateExpression(it, observation, variables = variables).toList(),
      )
    }
  }

  @Test
  fun `resolves a reference to the container resource`() {
    fun patient(id: String): Resource =
      json.decodeFromString(
        """
        {
          "resourceType": "Patient",
          "id": "$id",
          "contained": [
            {
              "resourceType": "Provenance",
              "target": [{"reference": "#"}],
              "recorded": "2026-01-01T00:00:00Z",
              "agent": [{"who": {"display": "test"}}]
            }
          ]
        }
        """
      )
    assertEquals(listOf("p5"), ids("Patient.contained.target.resolve().id", patient("p5")))
    assertEquals(
      listOf("p6"),
      fhirPathEngine
        .evaluateExpression(
          "%patient.contained.target.resolve().id",
          patient("p5"),
          variables = mapOf("patient" to patient("p6")),
        )
        .toList(),
    )
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `resolves a contained resource of a resource that resolveReference returned`() {
    assertEquals(
      listOf("pr1"),
      ids(
        "Observation.subject.resolve().generalPractitioner.resolve().id",
        observation("""{"reference": "Patient/p4"}"""),
      ),
    )
    assertEquals(listOf("Patient/p4"), calls)
  }

  @Test
  fun `resolves a string to a contained resource of the evaluated resource`() {
    assertEquals(
      listOf("p1"),
      ids("'#p1'.resolve().id", observation("""{"reference": "Patient/p2"}""")),
    )
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `passes a relative reference to resolveReference`() {
    val resource = observation("""{"reference": "Patient/p2"}""")
    assertEquals(listOf("p2"), ids("Observation.subject.resolve().id", resource))
    assertEquals(listOf("Patient/p2"), calls)
  }

  @Test
  fun `passes an absolute reference as it is`() {
    assertEquals(
      listOf("p3"),
      ids(
        "Observation.subject.resolve().id",
        observation("""{"reference": "http://example.org/fhir/Patient/p3"}"""),
      ),
    )
  }

  @Test
  fun `ignores a Reference without a reference`() {
    val resource =
      observation(
        """{"type": "Patient", "identifier": {"system": "urn:example", "value": "123"}}"""
      )
    assertEquals(emptyList(), ids("Observation.subject.resolve()", resource))
    assertEquals(emptyList(), calls)
  }

  @Test
  fun `keeps only references whose target is the given type`() {
    val expression = "Observation.subject.where(resolve() is Patient).reference"
    assertEquals(
      listOf("Patient/p2"),
      ids(expression, observation("""{"reference": "Patient/p2"}""")),
    )
    assertEquals(emptyList(), ids(expression, observation("""{"reference": "Device/d1"}""")))
  }

  @Test
  fun `returns empty for an empty input`() {
    assertEquals(emptyList(), ids("{}.resolve()", null))
  }

  @Test
  fun `resolves a string`() {
    assertEquals(listOf("p2"), ids("'Patient/p2'.resolve().id", null))
    assertEquals(listOf("Patient/p2"), calls)
  }

  @Test
  fun `resolves a FHIR string`() {
    assertEquals(
      listOf("p2"),
      ids(
        "Observation.subject.reference.resolve().id",
        observation("""{"reference": "Patient/p2"}"""),
      ),
    )
  }

  @Test
  fun `resolves a canonical and a url`() {
    val questionnaireResponse: Resource =
      json.decodeFromString(
        """
        {
          "resourceType": "QuestionnaireResponse",
          "status": "completed",
          "questionnaire": "http://example.org/fhir/Questionnaire/q1"
        }
        """
      )
    val documentReference: Resource =
      json.decodeFromString(
        """
        {
          "resourceType": "DocumentReference",
          "status": "current",
          "content": [{"attachment": {"url": "http://example.org/fhir/Binary/b1"}}]
        }
        """
      )
    ids("QuestionnaireResponse.questionnaire.resolve()", questionnaireResponse)
    ids("DocumentReference.content.attachment.url.resolve()", documentReference)
    assertEquals(
      listOf("http://example.org/fhir/Questionnaire/q1", "http://example.org/fhir/Binary/b1"),
      calls,
    )
  }

  @Test
  fun `ignores a reference that resolveReference does not find`() {
    assertEquals(
      emptyList(),
      ids("Observation.subject.resolve()", observation("""{"reference": "Patient/p9"}""")),
    )
  }

  @Test
  fun `ignores what resolveReference returns if it is not a resource`() {
    listOf<Any>("Patient/p2", HumanName()).forEach { returned ->
      assertEquals(
        emptyList(),
        FhirPathEngine.forR4 { resolveReference = { returned } }
          .evaluateExpression(
            "Observation.subject.resolve()",
            observation("""{"reference": "Patient/p2"}"""),
          )
          .toList(),
      )
    }
  }

  @Test
  fun `ignores other references when there is no resolveReference function`() {
    assertEquals(
      emptyList(),
      FhirPathEngine.forR4()
        .evaluateExpression(
          "Observation.subject.resolve()",
          observation("""{"reference": "Patient/p2"}"""),
        )
        .toList(),
    )
  }

  @Test
  fun `ignores an item that is neither a Reference nor a string`() {
    assertEquals(emptyList(), ids("1.resolve()", null))
    assertEquals(emptyList(), calls)
  }
}
