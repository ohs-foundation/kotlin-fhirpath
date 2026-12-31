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

import dev.ohs.fhir.fhirpath.terminology.TerminologyService
import dev.ohs.fhir.model.r4.Resource
import dev.ohs.fhir.model.r4.Uri
import dev.ohs.fhir.model.r4.ValueSet
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.serialization.json.Json

private val jsonR4 = Json { ignoreUnknownKeys = true }

private val engine =
  FhirPathEngine.forR4 {
    terminologyService =
      TerminologyService.forR4(memberOfValueSets.map { jsonR4.decodeFromString<ValueSet>(it) })
  }

/** Case id to the expected result and the reason it differs from the HL7 engine's. */
private val differencesFromHl7Engine: Map<String, Pair<String, String>> =
  mapOf(
    "S006" to
      ("false" to
        "The HL7 engine cannot validate a code whose system it does not know, reports that as a warning, and memberOf treats a warning as true.")
  ) +
    listOf("S049", "S050", "S051", "S052", "S053").associateWith {
      "empty" to
        "The value set selects by filter or takes a whole code system. The HL7 engine evaluates it from the CodeSystem resource; ValueSetTerminologyService has no code system."
    }

private fun evaluate(engine: FhirPathEngine, case: MemberOfCase): String {
  val resource: Resource = jsonR4.decodeFromString(case.resource)
  val result = engine.evaluateExpression(case.expression, resource)
  return if (result.isEmpty()) "empty" else result.joinToString(",")
}

private const val ALPHA = "http://example.org/fhirpath-memberof/CodeSystem/alpha"

private const val TEST_VALUE_SET = "http://example.org/fhirpath-memberof/ValueSet/test"

/** A value set at [TEST_VALUE_SET] with the given `compose` and `expansion` JSON. */
private fun valueSet(body: String): ValueSet =
  jsonR4.decodeFromString(
    """{"resourceType":"ValueSet","url":"$TEST_VALUE_SET","status":"active",$body}"""
  )

/**
 * A value set whose compose lists the code A1, with a modifier extension on the named element of
 * the compose, and optionally an expansion that contains the code A2.
 */
private fun valueSetWithModifierExtension(element: String, expansion: Boolean): ValueSet {
  fun modifierExtension(on: String) =
    if (on == element) {
      """"modifierExtension":[{"url":"http://example.org/fhirpath-memberof/modifier","valueBoolean":true}],"""
    } else ""
  val compose =
    """{${modifierExtension("compose")}"include":[{${modifierExtension("include")}"system":"$ALPHA","concept":[{${modifierExtension("concept")}"code":"A1"}]}]}"""
  val expansionJson =
    if (expansion) {
      ""","expansion":{"timestamp":"2026-01-01T00:00:00Z","contains":[{"system":"$ALPHA","code":"A2"}]}"""
    } else ""
  return valueSet(""""compose":$compose$expansionJson""")
}

private fun engineFor(valueSet: ValueSet): FhirPathEngine =
  FhirPathEngine.forR4 { terminologyService = TerminologyService.forR4(listOf(valueSet)) }

/** Evaluates `memberOf` for a Coding with the code in the [ALPHA] code system. */
private fun evaluate(engine: FhirPathEngine, code: String): String =
  evaluate(
    engine,
    MemberOfCase(
      id = "",
      note = "",
      resource =
        """{"resourceType":"Observation","status":"final","code":{"coding":[{"system":"$ALPHA","code":"$code"}]}}""",
      expression = "Observation.code.coding.memberOf('$TEST_VALUE_SET')",
      hl7Result = "",
    ),
  )

class MemberOfTest {

  @Test
  fun memberOf_matchesHl7Engine() {
    val mismatches =
      memberOfCases.mapNotNull { case ->
        val expected = differencesFromHl7Engine[case.id]?.first ?: case.hl7Result
        val actual = evaluate(engine, case)
        if (actual == expected) null
        else "${case.id} ${case.note}: expected $expected but was $actual"
      }
    assertEquals(emptyList(), mismatches, mismatches.joinToString("\n", prefix = "\n"))
  }

  @Test
  fun memberOf_valueSetsImportingEachOther_returnsEmpty() {
    fun valueSet(name: String, imports: String) =
      jsonR4.decodeFromString<ValueSet>(
        """{"resourceType":"ValueSet","url":"http://example.org/$name","status":"active","compose":{"include":[{"valueSet":["http://example.org/$imports"]}]}}"""
      )
    val engine =
      FhirPathEngine.forR4 {
        terminologyService =
          TerminologyService.forR4(listOf(valueSet("a", "b"), valueSet("b", "a")))
      }
    val result =
      engine.evaluateExpression(
        "Observation.code.coding.memberOf('http://example.org/a')",
        jsonR4.decodeFromString<Resource>(memberOfCases.first().resource),
      )
    assertEquals(emptyList(), result.toList())
  }

  @Test
  fun memberOf_r4b() {
    val valueSets =
      memberOfValueSets.map { jsonR4.decodeFromString<dev.ohs.fhir.model.r4b.ValueSet>(it) }
    val engine = FhirPathEngine.forR4B { terminologyService = TerminologyService.forR4B(valueSets) }
    val case = memberOfCases.first()
    val resource = jsonR4.decodeFromString<dev.ohs.fhir.model.r4b.Resource>(case.resource)
    assertEquals(listOf<Any>(true), engine.evaluateExpression(case.expression, resource).toList())
  }

  @Test
  fun memberOf_r5() {
    val valueSets =
      memberOfValueSets.map { jsonR4.decodeFromString<dev.ohs.fhir.model.r5.ValueSet>(it) }
    val engine = FhirPathEngine.forR5 { terminologyService = TerminologyService.forR5(valueSets) }
    val case = memberOfCases.first()
    val resource = jsonR4.decodeFromString<dev.ohs.fhir.model.r5.Resource>(case.resource)
    assertEquals(listOf<Any>(true), engine.evaluateExpression(case.expression, resource).toList())
  }

  @Test
  fun memberOf_inputWithoutCode_unknownValueSet_returnsEmpty() {
    // A Coding without a system, a Coding without a code and a CodeableConcept without codings.
    val results =
      listOf("S007", "S008", "S012").map { id ->
        val case = memberOfCases.first { it.id == id }
        val expression =
          case.expression.substringBefore(".memberOf(") +
            ".memberOf('http://example.org/fhirpath-memberof/ValueSet/does-not-exist')"
        evaluate(engine, case.copy(expression = expression))
      }
    assertEquals(listOf("empty", "empty", "empty"), results)
  }

  @Test
  fun memberOf_composeWithModifierExtension_withoutExpansion_returnsEmpty() {
    val results =
      listOf("compose", "include", "concept").map { element ->
        evaluate(engineFor(valueSetWithModifierExtension(element, expansion = false)), "A1")
      }
    assertEquals(listOf("empty", "empty", "empty"), results)
  }

  @Test
  fun memberOf_composeWithModifierExtension_withExpansion_answersFromExpansion() {
    val engine = engineFor(valueSetWithModifierExtension("compose", expansion = true))
    // A1 is in the compose only, A2 in the expansion only.
    assertEquals(listOf("false", "true"), listOf(evaluate(engine, "A1"), evaluate(engine, "A2")))
  }

  @Test
  fun memberOf_codeStoredAsEnumeration() {
    val gender = "http://hl7.org/fhir/administrative-gender"
    val engine =
      engineFor(
        valueSet(""""compose":{"include":[{"system":"$gender","concept":[{"code":"male"}]}]}""")
      )
    val results =
      listOf("male", "female").map { code ->
        val patient =
          jsonR4.decodeFromString<Resource>("""{"resourceType":"Patient","gender":"$code"}""")
        engine.evaluateExpression("Patient.gender.memberOf('$TEST_VALUE_SET')", patient).toList()
      }
    assertEquals(listOf<List<Any>>(listOf(true), listOf(false)), results)
  }

  @Test
  fun memberOf_valueSetAsFhirUri() {
    val case = memberOfCases.first { it.id == "S001" }
    val url = case.expression.substringAfter(".memberOf('").substringBefore("')")
    val result =
      engine.evaluateExpression(
        case.expression.substringBefore(".memberOf(") + ".memberOf(%valueSet)",
        jsonR4.decodeFromString<Resource>(case.resource),
        variables = mapOf("valueSet" to Uri(value = url)),
      )
    assertEquals(listOf<Any>(true), result.toList())
  }

  @Test
  fun memberOf_withoutTerminologyService_returnsEmpty() {
    val results = memberOfCases.map { evaluate(FhirPathEngine.forR4(), it) }.distinct()
    assertEquals(listOf("empty"), results)
  }
}
