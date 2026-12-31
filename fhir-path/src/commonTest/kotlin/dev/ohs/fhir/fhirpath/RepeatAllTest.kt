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

import dev.ohs.fhir.model.r4.Enumeration
import dev.ohs.fhir.model.r4.Questionnaire
import dev.ohs.fhir.model.r4.String as FhirString
import dev.ohs.fhir.model.r4.terminologies.PublicationStatus
import dev.ohs.fhir.model.r4.terminologies.QuestionnaireItemType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val fhirPathEngine = FhirPathEngine.forR4()

private fun questionnaire(vararg items: Questionnaire.Item): Questionnaire =
  Questionnaire(status = Enumeration(value = PublicationStatus.Draft), item = items.toList())

private fun item(linkId: String, vararg children: Questionnaire.Item): Questionnaire.Item =
  Questionnaire.Item(
    linkId = FhirString(value = linkId),
    type = Enumeration(value = QuestionnaireItemType.Group),
    item = children.toList(),
  )

class RepeatAllTest {

  @Test
  fun `repeatAll on empty collection returns empty`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine.evaluateExpression("{}.repeatAll(item)", null).toList(),
    )
  }

  @Test
  fun `repeatAll traverses nested tree without including initial receiver`() {
    val resource = questionnaire(item("1", item("1.1", item("1.1.1")), item("1.2")))

    assertEquals(
      listOf(FhirString(value = "1.1"), FhirString(value = "1.2"), FhirString(value = "1.1.1")),
      fhirPathEngine
        .evaluateExpression("Questionnaire.item.repeatAll(item).linkId", resource)
        .toList(),
    )
  }

  @Test
  fun `repeatAll does not expose outer index variable`() {
    assertEquals(
      emptyList<Any>(),
      fhirPathEngine
        .evaluateExpression("(1).select(repeatAll(iif(\$index.exists(), 99, {})))", null)
        .toList(),
    )
  }

  @Test
  fun `repeatAll preserves and re-evaluates duplicate projected items`() {
    assertEquals(
      listOf(2, 2, 3, 3, 3, 3),
      fhirPathEngine
        .evaluateExpression(
          "(1).repeatAll(iif(\$this < 3, (\$this + 1).combine(\$this + 1), {}))",
          null,
        )
        .toList(),
    )
  }

  @Test
  fun `repeatAll preserves duplicate complex FHIR elements across branches`() {
    val duplicateChild = item("shared")
    val resource = questionnaire(item("g1", duplicateChild), item("g2", duplicateChild))

    assertEquals(
      listOf(
        FhirString(value = "g1"),
        FhirString(value = "g2"),
        FhirString(value = "shared"),
        FhirString(value = "shared"),
      ),
      fhirPathEngine.evaluateExpression("Questionnaire.repeatAll(item).linkId", resource).toList(),
    )
  }

  @Test
  fun `repeatAll throws on non-terminating constant projection`() {
    val resource = questionnaire(item("1"))

    assertFailsWith<IllegalStateException> {
      fhirPathEngine.evaluateExpression("Questionnaire.repeatAll('item')", resource)
    }
  }

  @Test
  fun `repeatAll throws on non-terminating primitive projection`() {
    assertFailsWith<IllegalStateException> {
      fhirPathEngine.evaluateExpression("'abc'.repeatAll(replace('a', 'A'))", null)
    }
  }

  @Test
  fun `repeatAll throws when called without arguments`() {
    assertFailsWith<IllegalStateException> {
      fhirPathEngine.evaluateExpression("(1).repeatAll()", null)
    }
  }
}
