/*
 * Copyright 2027 Open Health Stack Foundation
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

private val fhirPathEngine = FhirPathEngine.forR4()

private fun evaluate(expression: String) =
  fhirPathEngine.evaluateExpression(expression, null).toList()

/**
 * Runs on every platform, so each regex engine must give the same results. See
 * [specification](https://hl7.org/fhirpath/STU3/en/#matchesregex--string--boolean).
 */
class RegexFunctionsTest {

  @Test
  fun `matches finds the pattern anywhere in the string`() =
    assertEquals(listOf(true), evaluate("'N8000123123'.matches('N[0-9]{8}')"))

  @Test
  fun `matches respects anchors`() =
    assertEquals(listOf(false), evaluate("'N8000123123'.matches('^N[0-9]{8}\$')"))

  @Test
  fun `matches dot matches a character`() =
    assertEquals(listOf(true), evaluate("'abc'.matches('a.c')"))

  @Test
  fun `matches dot matches a new line`() =
    assertEquals(listOf(true), evaluate("'a\\nc'.matches('a.c')"))

  @Test
  fun `matchesFull matches the whole string`() =
    assertEquals(listOf(true), evaluate("'N8000123123'.matchesFull('N[0-9]{10}')"))

  @Test
  fun `matchesFull is false when only part of the string matches`() =
    assertEquals(listOf(false), evaluate("'N8000123123'.matchesFull('N[0-9]{8}')"))

  @Test
  fun `matchesFull dot matches a new line`() =
    assertEquals(listOf(true), evaluate("'a\\nc'.matchesFull('a.c')"))

  @Test
  fun `replaceMatches replaces each match`() =
    assertEquals(listOf("\"aa\"ab\"aa\""), evaluate("'aaabaa'.replaceMatches('aa', '\"aa\"')"))

  @Test
  fun `replaceMatches dot matches a new line`() =
    assertEquals(listOf("x"), evaluate("'a\\nc'.replaceMatches('a.c', 'x')"))

  @Test
  fun `replaceMatches substitutes named groups`() =
    assertEquals(
      listOf("30-11-1972"),
      evaluate(
        "'11/30/1972'.replaceMatches(" +
          "'\\\\b(?<month>\\\\d{1,2})/(?<day>\\\\d{1,2})/(?<year>\\\\d{2,4})\\\\b', " +
          "'\${day}-\${month}-\${year}')"
      ),
    )
}
