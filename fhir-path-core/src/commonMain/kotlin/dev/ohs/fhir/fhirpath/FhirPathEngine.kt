/*
 * Copyright 2025-2026 Open Health Stack Foundation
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

import dev.ohs.fhir.fhirpath.model.FhirModelNavigator
import dev.ohs.fhir.fhirpath.parsers.fhirpathLexer
import dev.ohs.fhir.fhirpath.parsers.fhirpathParser
import dev.ohs.fhir.fhirpath.terminology.TerminologyService
import dev.ohs.fhir.fhirpath.types.FhirPathTypeResolver
import kotlin.concurrent.Volatile
import org.antlr.v4.kotlinruntime.BailErrorStrategy
import org.antlr.v4.kotlinruntime.CharStreams
import org.antlr.v4.kotlinruntime.CommonTokenStream
import org.antlr.v4.kotlinruntime.Token

/**
 * Upper bound on the distinct expressions cached per engine. Overflow drops the whole cache instead
 * of evicting single entries, since a caller that exceeds this is not the fixed expression set the
 * cache targets and bounding memory matters more than its hit rate.
 */
private const val MAX_CACHED_EXPRESSIONS = 1_000

class FhirPathEngine(
  private val fhirPathTypeResolver: FhirPathTypeResolver,
  val fhirModelNavigator: FhirModelNavigator,
  val config: Config = Config(),
) {
  class Config {
    var strictMode: Boolean = false
    var cacheParsedExpressions: Boolean = true

    /** Evaluates terminology functions such as `memberOf`, or null if there is none. */
    var terminologyService: TerminologyService? = null

    /**
     * Resolves a reference for the FHIRPath function
     * [`resolve()`](https://hl7.org/fhir/fhirpath.html#functions): returns the resource it refers
     * to, or null if there is none. A reference to a contained resource (`#id`) or to the container
     * resource (`#`) is found by the engine and does not reach this callback.
     */
    var resolveReference: ((reference: String) -> Any?)? = null
  }

  var traces: Map<String, List<TraceEntry>> = emptyMap()
    private set

  // Parse trees are immutable and reused across resources, so cache them by expression string.
  // The map is replaced rather than mutated, so a concurrent reader always sees a whole snapshot
  // and a write lost to a race costs only a re-parse.
  @Volatile private var parsedExpressionCache = emptyMap<String, fhirpathParser.ExpressionContext>()

  /**
   * Evaluates a FHIRPath expression against a single FHIR resource.
   *
   * @param expression The FHIRPath string to evaluate (e.g., "Patient.name.given").
   * @param base The initial FHIR resource or element to run the expression against.
   * @param variables Environment variables accessible via `%name` syntax in the expression. A
   *   [Collection] value is exposed as a FHIRPath collection (with `null` items omitted), `null`
   *   evaluates to an empty collection, and any other value evaluates to a single-item collection.
   * @return A collection of elements as the result of the evaluation.
   */
  fun evaluateExpression(
    expression: String,
    base: Any?,
    variables: Map<String, Any?> = emptyMap(),
  ): Collection<Any> {
    val parsedExpression =
      if (config.cacheParsedExpressions) {
        parsedExpressionCache[expression]
          ?: parseExpression(expression).also {
            val current = parsedExpressionCache
            parsedExpressionCache =
              if (current.size >= MAX_CACHED_EXPRESSIONS) mapOf(expression to it)
              else current + (expression to it)
          }
      } else parseExpression(expression)

    // Create a new evaluator per invocation for thread safety.
    val evaluator =
      FhirPathEvaluator(
        fhirPathTypeResolver = fhirPathTypeResolver,
        fhirModelNavigator = fhirModelNavigator,
        strictMode = config.strictMode,
        terminologyService = config.terminologyService,
        context = base,
        variables = variables,
        resolveReference = config.resolveReference,
      )

    // Convert the items in the result collection from FHIR types to FHIRPath types if it has not
    // occurred in FHIRPath evaluation. Without this conversion, `Patient.name.given` would return
    // results of type FHIR.string but `Patient.name.given.select(substring(0))` would return
    // results of type FHIRPath.string. With this conversion, both expressions would return
    // FHIRPath.string. This is necessary because we lazily convert FHIR types to FHIRPath types in
    // the evaluation in order to preserve data elements such as `id` and `extension` in case they
    // are needed.
    val result = evaluator.visit(parsedExpression).map { it.toFhirPathType(fhirPathTypeResolver) }
    traces = evaluator.traces
    return result
  }

  private fun parseExpression(expression: String): fhirpathParser.ExpressionContext {
    val lexer = fhirpathLexer(CharStreams.fromString(expression))
    val tokenStream = CommonTokenStream(lexer)
    val parser =
      fhirpathParser(tokenStream).apply {
        // Make sure the parser fails for invalid expressions instead of trying to recover
        errorHandler = BailErrorStrategy()
      }

    val parsedExpression = parser.expression()
    // ANTLR may not error on incomplete parsing; verify the whole expression was consumed (EOF).
    if (tokenStream.LA(1) != Token.EOF) {
      error(
        "Expression contains extraneous input that could not be parsed: '${tokenStream[parser.currentToken!!.tokenIndex + 1].text}'"
      )
    }
    return parsedExpression
  }

  companion object
}
