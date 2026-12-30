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
import dev.ohs.fhir.fhirpath.types.FhirPathQuantity
import dev.ohs.fhir.model.r4.Code
import dev.ohs.fhir.model.r4.CodeableConcept
import dev.ohs.fhir.model.r4.Decimal
import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Extension
import dev.ohs.fhir.model.r4.FhirDecimal
import dev.ohs.fhir.model.r4.HumanName
import dev.ohs.fhir.model.r4.Observation
import dev.ohs.fhir.model.r4.Patient
import dev.ohs.fhir.model.r4.Quantity
import dev.ohs.fhir.model.r4.String as FhirString
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.terminologies.AdministrativeGender
import dev.ohs.fhir.model.r4.terminologies.ObservationStatus
import dev.ohs.fhir.model.r4.terminologies.QuantityComparator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private val engineR4 = FhirPathEngine.forR4()

private val lowQuantity =
  Quantity(
    value = Decimal(value = FhirDecimal.fromString("80")),
    comparator = Enumeration(value = QuantityComparator.LessThan),
    system = Uri(value = "http://unitsofmeasure.org"),
    code = Code(value = "mm[Hg]"),
  )

private val highQuantity =
  Quantity(
    value = Decimal(value = FhirDecimal.fromString("120")),
    comparator = Enumeration(value = QuantityComparator.GreaterThan),
    system = Uri(value = "http://unitsofmeasure.org"),
    code = Code(value = "mm[Hg]"),
  )

private val componentObservation =
  Observation(
    status = Enumeration(value = ObservationStatus.Final),
    code = CodeableConcept(),
    component =
      listOf(
        Observation.Component(
          code = CodeableConcept(),
          value = Observation.Component.Value.Quantity(highQuantity),
        ),
        Observation.Component(
          code = CodeableConcept(),
          value = Observation.Component.Value.Quantity(lowQuantity),
        ),
      ),
  )

private val alice = FhirString(id = "a", value = "Alice")
private val bob = FhirString(id = "b", value = "Bob")
private val multiGivenPatient = Patient(name = listOf(HumanName(given = listOf(bob, alice))))

/**
 * Verifies that `FhirPathEngine.evaluateExpression` preserves FHIR model types (such as `Quantity`,
 * `Enumeration`, and FHIR primitives with metadata) in its result collection instead of forcibly
 * converting them to lossy FHIRPath system types.
 */
class FhirResultPreservationTest {

  @Test
  fun `quantity result preserves system code unit and comparator`() {
    val observation =
      Observation(
        status = Enumeration(value = ObservationStatus.Final),
        code = CodeableConcept(),
        value =
          Observation.Value.Quantity(
            Quantity(
              value = Decimal(value = FhirDecimal.fromString("120")),
              comparator = Enumeration(value = QuantityComparator.LessThan),
              unit = FhirString(value = "mmHg"),
              system = Uri(value = "http://unitsofmeasure.org"),
              code = Code(value = "mm[Hg]"),
            )
          ),
      )

    val result = engineR4.evaluateExpression("Observation.value", observation).single()
    val quantity = assertIs<Quantity>(result)
    assertEquals(FhirDecimal.fromString("120"), quantity.value?.value)
    assertEquals(QuantityComparator.LessThan, quantity.comparator?.value)
    assertEquals("mmHg", quantity.unit?.value)
    assertEquals("http://unitsofmeasure.org", quantity.system?.value)
    assertEquals("mm[Hg]", quantity.code?.value)
  }

  @Test
  fun `enumeration result preserves enum type and code system`() {
    val patient = Patient(gender = Enumeration(value = AdministrativeGender.Female))

    val result = engineR4.evaluateExpression("Patient.gender", patient).single()
    val enumeration = assertIs<Enumeration<*>>(result)
    val gender = assertIs<AdministrativeGender>(enumeration.value)
    assertEquals("female", gender.code)
    assertEquals("http://hl7.org/fhir/administrative-gender", gender.system)
  }

  @Test
  fun `primitive result preserves id and extensions`() {
    val extension =
      Extension(
        url = "http://example.org/ext",
        value = Extension.Value.String(FhirString(value = "meta")),
      )
    val patient =
      Patient(
        name =
          listOf(
            HumanName(
              given =
                listOf(FhirString(id = "given-1", extension = listOf(extension), value = "Peter"))
            )
          )
      )

    val result = engineR4.evaluateExpression("Patient.name.given", patient).single()
    val fhirString = assertIs<FhirString>(result)
    assertEquals("Peter", fhirString.value)
    assertEquals("given-1", fhirString.id)
    assertEquals(listOf(extension), fhirString.extension)
  }

  @Test
  fun `min preserves FHIR Quantity`() {
    assertEquals(
      listOf<Any>(lowQuantity),
      engineR4.evaluateExpression("component.value.min()", componentObservation).toList(),
    )
  }

  @Test
  fun `max preserves FHIR Quantity`() {
    assertEquals(
      listOf<Any>(highQuantity),
      engineR4.evaluateExpression("component.value.max()", componentObservation).toList(),
    )
  }

  @Test
  fun `min preserves FHIR primitive`() {
    assertEquals(
      listOf<Any>(alice),
      engineR4.evaluateExpression("name.given.min()", multiGivenPatient).toList(),
    )
  }

  @Test
  fun `max preserves FHIR primitive`() {
    assertEquals(
      listOf<Any>(bob),
      engineR4.evaluateExpression("name.given.max()", multiGivenPatient).toList(),
    )
  }

  @Test
  fun `computed expressions return FHIRPath system types`() {
    val observation =
      Observation(
        status = Enumeration(value = ObservationStatus.Final),
        code = CodeableConcept(),
        value =
          Observation.Value.Quantity(
            Quantity(
              value = Decimal(value = FhirDecimal.fromString("5")),
              system = Uri(value = "http://unitsofmeasure.org"),
              code = Code(value = "mg"),
            )
          ),
      )

    val sum = engineR4.evaluateExpression("Observation.value + 2 'mg'", observation).single()
    assertEquals(FhirPathQuantity(value = FhirPathDecimal.fromInt(7), unit = "mg"), sum)

    val patient = Patient(name = listOf(HumanName(given = listOf(FhirString(value = "Peter")))))
    assertEquals(
      listOf("Pet"),
      engineR4.evaluateExpression("Patient.name.given.substring(0, 3)", patient).toList(),
    )
  }
}
