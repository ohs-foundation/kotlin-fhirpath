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

import dev.ohs.fhir.model.r4.Code as R4Code
import dev.ohs.fhir.model.r4.CodeableConcept as R4CodeableConcept
import dev.ohs.fhir.model.r4.Coding as R4Coding
import dev.ohs.fhir.model.r4.Decimal as R4Decimal
import dev.ohs.fhir.model.r4.Enumeration as R4Enumeration
import dev.ohs.fhir.model.r4.Extension as R4Extension
import dev.ohs.fhir.model.r4.FhirDecimal as R4FhirDecimal
import dev.ohs.fhir.model.r4.Observation as R4Observation
import dev.ohs.fhir.model.r4.Patient as R4Patient
import dev.ohs.fhir.model.r4.Quantity as R4Quantity
import dev.ohs.fhir.model.r4.String as R4String
import dev.ohs.fhir.model.r4.Uri as R4Uri
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus as R4ObservationStatus
import dev.ohs.fhir.model.r4b.Code as R4BCode
import dev.ohs.fhir.model.r4b.CodeableConcept as R4BCodeableConcept
import dev.ohs.fhir.model.r4b.Decimal as R4BDecimal
import dev.ohs.fhir.model.r4b.Enumeration as R4BEnumeration
import dev.ohs.fhir.model.r4b.FhirDecimal as R4BFhirDecimal
import dev.ohs.fhir.model.r4b.Observation as R4BObservation
import dev.ohs.fhir.model.r4b.Quantity as R4BQuantity
import dev.ohs.fhir.model.r4b.String as R4BString
import dev.ohs.fhir.model.r4b.terminologies.ObservationStatus as R4BObservationStatus
import dev.ohs.fhir.model.r5.Code as R5Code
import dev.ohs.fhir.model.r5.CodeableConcept as R5CodeableConcept
import dev.ohs.fhir.model.r5.Decimal as R5Decimal
import dev.ohs.fhir.model.r5.Enumeration as R5Enumeration
import dev.ohs.fhir.model.r5.FhirDecimal as R5FhirDecimal
import dev.ohs.fhir.model.r5.Observation as R5Observation
import dev.ohs.fhir.model.r5.Quantity as R5Quantity
import dev.ohs.fhir.model.r5.String as R5String
import dev.ohs.fhir.model.r5.terminologies.ObservationStatus as R5ObservationStatus
import kotlin.test.Test
import kotlin.test.assertEquals

class TreeNavigationTest {
  private val engineR4 = FhirPathEngine.forR4()
  private val engineR4B = FhirPathEngine.forR4B()
  private val engineR5 = FhirPathEngine.forR5()

  private val r4Quantity =
    R4Quantity(
      value = R4Decimal(value = R4FhirDecimal.fromString("5")),
      code = R4Code(value = "kg"),
      system = R4Uri(value = "http://unitsofmeasure.org"),
    )

  private val r4Observation =
    R4Observation(
      status = R4Enumeration(value = R4ObservationStatus.Final),
      code = R4CodeableConcept(text = R4String(value = "weight")),
      value = R4Observation.Value.Quantity(r4Quantity),
    )

  @Test
  fun `children unwraps choice element values`() {
    val result =
      engineR4.evaluateExpression("Observation.children().ofType(Quantity)", r4Observation)
    assertEquals(listOf(r4Quantity), result.toList())
  }

  @Test
  fun `descendants traverses into choice element values`() {
    val result =
      engineR4.evaluateExpression(
        "Observation.descendants().ofType(code).select(getValue())",
        r4Observation,
      )
    assertEquals(listOf("final", "kg"), result.toList())
  }

  @Test
  fun `descendants traverses into extension choice element values`() {
    val patient =
      R4Patient(
        extension =
          listOf(
            R4Extension(
              url = "http://example.org/ext",
              value =
                R4Extension.Value.CodeableConcept(
                  R4CodeableConcept(coding = listOf(R4Coding(code = R4Code(value = "abc"))))
                ),
            )
          )
      )

    val result =
      engineR4.evaluateExpression(
        "Patient.extension.descendants().ofType(Coding).code.getValue()",
        patient,
      )
    assertEquals(listOf("abc"), result.toList())
  }

  @Test
  fun `children and descendants unwrap choice elements in R4B`() {
    val quantity =
      R4BQuantity(
        value = R4BDecimal(value = R4BFhirDecimal.fromString("5")),
        code = R4BCode(value = "kg"),
      )
    val observation =
      R4BObservation(
        status = R4BEnumeration(value = R4BObservationStatus.Final),
        code = R4BCodeableConcept(text = R4BString(value = "weight")),
        value = R4BObservation.Value.Quantity(quantity),
      )

    assertEquals(
      listOf(quantity),
      engineR4B.evaluateExpression("Observation.children().ofType(Quantity)", observation).toList(),
    )
    assertEquals(
      listOf("final", "kg"),
      engineR4B
        .evaluateExpression(
          "Observation.descendants().ofType(code).select(getValue())",
          observation,
        )
        .toList(),
    )
  }

  @Test
  fun `children and descendants unwrap choice elements in R5`() {
    val quantity =
      R5Quantity(
        value = R5Decimal(value = R5FhirDecimal.fromString("5")),
        code = R5Code(value = "kg"),
      )
    val observation =
      R5Observation(
        status = R5Enumeration(value = R5ObservationStatus.Final),
        code = R5CodeableConcept(text = R5String(value = "weight")),
        value = R5Observation.Value.Quantity(quantity),
      )

    assertEquals(
      listOf(quantity),
      engineR5.evaluateExpression("Observation.children().ofType(Quantity)", observation).toList(),
    )
    assertEquals(
      listOf("final", "kg"),
      engineR5
        .evaluateExpression(
          "Observation.descendants().ofType(code).select(getValue())",
          observation,
        )
        .toList(),
    )
  }
}
