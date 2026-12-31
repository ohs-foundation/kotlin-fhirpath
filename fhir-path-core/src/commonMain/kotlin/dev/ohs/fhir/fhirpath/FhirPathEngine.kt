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

public class FhirPathEngine
@InternalFhirPathApi
public constructor(
  @property:InternalFhirPathApi public val fhirPathTypeResolver: FhirPathTypeResolver,
  private val fhirModelNavigator: FhirModelNavigator,
  public val config: Config = Config(),
) {
  public class Config @InternalFhirPathApi public constructor() {
    public var strictMode: Boolean = false
    public var cacheParsedExpressions: Boolean = true

    /** Evaluates terminology functions such as `memberOf`, or null if there is none. */
    public var terminologyService: TerminologyService? = null

    /**
     * Resolves a reference for the FHIRPath function
     * [`resolve()`](https://hl7.org/fhir/fhirpath.html#functions): returns the resource it refers
     * to, or null if there is none. A reference to a contained resource (`#id`) or to the container
     * resource (`#`) is found by the engine and does not reach this callback.
     */
    public var resolveReference: ((reference: String) -> Any?)? = null
  }

  // Parse trees are immutable and reused across resources, so cache them by expression string.
  // The map is replaced rather than mutated, so a concurrent reader always sees a whole snapshot
  // and a write lost to a race costs only a re-parse.
  @Volatile private var parsedExpressionCache = emptyMap<String, fhirpathParser.ExpressionContext>()

  /**
   * Evaluates a FHIRPath expression against a single FHIR resource.
   *
   * @param expression The FHIRPath string to evaluate (e.g., "Patient.name.given").
   * @param context The value of `%context`: the initial FHIR resource or element to run the
   *   expression against.
   * @param resource The value of `%resource`: the resource containing [context]. Defaults to
   *   [context]. Set it when [context] is an element within a resource, e.g. a
   *   `QuestionnaireResponse.item` within its `QuestionnaireResponse`.
   * @param rootResource The value of `%rootResource`: the container resource of [resource] when it
   *   is a contained resource. Defaults to [resource].
   * @param variables Environment variables accessible via `%name` syntax in the expression. A
   *   [Collection] value is exposed as a FHIRPath collection (with `null` items omitted), `null`
   *   evaluates to an empty collection, and any other value evaluates to a single-item collection.
   * @param traceHandler Receives the name and traced values of each `trace()` call in this
   *   evaluation, or null to ignore `trace()` calls.
   * @return A collection of elements as the result of the evaluation.
   */
  public fun evaluateExpression(
    expression: String,
    context: Any?,
    resource: Any? = context,
    rootResource: Any? = resource,
    variables: Map<String, Any?> = emptyMap(),
    traceHandler: ((name: String, values: List<Any>) -> Unit)? = null,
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
        context = context,
        resource = resource,
        rootResource = rootResource,
        variables = variables,
        traceHandler = traceHandler,
        resolveReference = config.resolveReference,
      )

    return evaluator.visit(parsedExpression)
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

  public companion object
}
