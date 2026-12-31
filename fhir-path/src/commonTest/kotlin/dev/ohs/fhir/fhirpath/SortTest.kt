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

import dev.ohs.fhir.model.r4.HumanName
import dev.ohs.fhir.model.r4.Patient
import dev.ohs.fhir.model.r4.String as FhirString
import kotlin.test.Test
import kotlin.test.assertEquals

private val fhirPathEngine = FhirPathEngine.forR4()

class SortTest {

  @Test
  fun `sort with asc qualifier`() {
    assertEquals(
      listOf(1, 2, 3),
      fhirPathEngine.evaluateExpression("(3 | 1 | 2).sort(\$this asc)", null).toList(),
    )
  }

  @Test
  fun `sort with desc qualifier`() {
    assertEquals(
      listOf("c", "b", "a"),
      fhirPathEngine.evaluateExpression("('b' | 'a' | 'c').sort(\$this desc)", null).toList(),
    )
  }

  @Test
  fun `sort with multiple key selectors`() {
    val patient =
      Patient(
        name =
          listOf(
            HumanName(
              id = "1",
              family = FhirString(value = "Adams"),
              given = listOf(FhirString(value = "Zoe")),
            ),
            HumanName(
              id = "2",
              family = FhirString(value = "Baker"),
              given = listOf(FhirString(value = "Bob")),
            ),
            HumanName(
              id = "3",
              family = FhirString(value = "Baker"),
              given = listOf(FhirString(value = "Alice")),
            ),
          )
      )

    assertEquals(
      listOf("3", "2", "1"),
      fhirPathEngine.evaluateExpression("name.sort(family desc, given asc).id", patient).toList(),
    )
  }

  @Test
  fun `sort with asc places empty key first`() {
    val patient =
      Patient(
        name = listOf(HumanName(id = "1", family = FhirString(value = "a")), HumanName(id = "2"))
      )

    assertEquals(
      listOf("2", "1"),
      fhirPathEngine.evaluateExpression("name.sort(family asc).id", patient).toList(),
    )
  }

  @Test
  fun `sort with desc places empty key last`() {
    val patient =
      Patient(
        name = listOf(HumanName(id = "1"), HumanName(id = "2", family = FhirString(value = "a")))
      )

    assertEquals(
      listOf("2", "1"),
      fhirPathEngine.evaluateExpression("name.sort(family desc).id", patient).toList(),
    )
  }
}
