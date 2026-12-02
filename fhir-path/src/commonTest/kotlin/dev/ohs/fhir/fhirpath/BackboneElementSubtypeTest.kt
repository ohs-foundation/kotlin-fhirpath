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

import kotlin.test.Test
import kotlin.test.assertEquals

private val r4Engine = FhirPathEngine.forR4()
private val r4bEngine = FhirPathEngine.forR4B()
private val r5Engine = FhirPathEngine.forR5()

/**
 * Tests type resolution for `BackboneElement` subtypes across FHIR versions.
 *
 * In FHIR R4 and R4B, reusable complex types such as `Dosage` and `Timing` inherit from
 * `BackboneElement`; in R5, they inherit from `BackboneType` instead, while resource-nested
 * elements (e.g. `Patient.contact`) continue to inherit from `BackboneElement`.
 */
class BackboneElementSubtypeTest {

  @Test
  fun `resolves concrete complex type for BackboneElement subtypes in R4 and R4B`() {
    val r4Dosage = dev.ohs.fhir.model.r4.Dosage(timing = dev.ohs.fhir.model.r4.Timing())
    val r4bDosage = dev.ohs.fhir.model.r4b.Dosage(timing = dev.ohs.fhir.model.r4b.Timing())

    for ((engine, dosage) in listOf(r4Engine to r4Dosage, r4bEngine to r4bDosage)) {
      assertEquals(listOf(true), engine.evaluateExpression("\$this is Dosage", dosage).toList())
      assertEquals(
        listOf(true),
        engine.evaluateExpression("\$this is BackboneElement", dosage).toList(),
      )
      assertEquals(
        listOf(1),
        engine.evaluateExpression("(\$this as Dosage).count()", dosage).toList(),
      )
      assertEquals(listOf(1), engine.evaluateExpression("ofType(Dosage).count()", dosage).toList())
      assertEquals(listOf("Dosage"), engine.evaluateExpression("type().name", dosage).toList())
      assertEquals(listOf(true), engine.evaluateExpression("timing is Timing", dosage).toList())
      assertEquals(
        listOf(true),
        engine.evaluateExpression("timing is BackboneElement", dosage).toList(),
      )
      assertEquals(
        listOf("Timing"),
        engine.evaluateExpression("timing.type().name", dosage).toList(),
      )
    }
  }

  @Test
  fun `resolves Dosage and Timing without BackboneElement subtyping in R5`() {
    val r5Dosage = dev.ohs.fhir.model.r5.Dosage(timing = dev.ohs.fhir.model.r5.Timing())

    assertEquals(listOf(true), r5Engine.evaluateExpression("\$this is Dosage", r5Dosage).toList())
    assertEquals(
      listOf(false),
      r5Engine.evaluateExpression("\$this is BackboneElement", r5Dosage).toList(),
    )
    assertEquals(
      listOf(1),
      r5Engine.evaluateExpression("(\$this as Dosage).count()", r5Dosage).toList(),
    )
    assertEquals(
      listOf(1),
      r5Engine.evaluateExpression("ofType(Dosage).count()", r5Dosage).toList(),
    )
    assertEquals(listOf("Dosage"), r5Engine.evaluateExpression("type().name", r5Dosage).toList())
    assertEquals(listOf(true), r5Engine.evaluateExpression("timing is Timing", r5Dosage).toList())
    assertEquals(
      listOf(false),
      r5Engine.evaluateExpression("timing is BackboneElement", r5Dosage).toList(),
    )
    assertEquals(
      listOf("Timing"),
      r5Engine.evaluateExpression("timing.type().name", r5Dosage).toList(),
    )
  }

  @Test
  fun `resource backbone elements continue to resolve as BackboneElement across all FHIR versions`() {
    val r4Patient =
      dev.ohs.fhir.model.r4.Patient(contact = listOf(dev.ohs.fhir.model.r4.Patient.Contact()))
    val r4bPatient =
      dev.ohs.fhir.model.r4b.Patient(contact = listOf(dev.ohs.fhir.model.r4b.Patient.Contact()))
    val r5Patient =
      dev.ohs.fhir.model.r5.Patient(contact = listOf(dev.ohs.fhir.model.r5.Patient.Contact()))

    for ((engine, patient) in
      listOf(r4Engine to r4Patient, r4bEngine to r4bPatient, r5Engine to r5Patient)) {
      assertEquals(
        listOf(true),
        engine.evaluateExpression("contact.first() is BackboneElement", patient).toList(),
      )
      assertEquals(
        listOf(false),
        engine.evaluateExpression("contact.first() is Dosage", patient).toList(),
      )
      assertEquals(
        listOf("BackboneElement"),
        engine.evaluateExpression("contact.first().type().name", patient).toList(),
      )
    }
  }
}
