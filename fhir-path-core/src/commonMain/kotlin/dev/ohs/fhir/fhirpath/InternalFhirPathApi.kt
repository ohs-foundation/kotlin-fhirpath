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

/**
 * Marks internal API shared between `fhir-path-core` and `fhir-path-r4`, `fhir-path-r4b`, and
 * `fhir-path-r5`.
 *
 * Because Kotlin's `internal` visibility does not cross Gradle module boundaries, cross-module
 * internal API must be `public`. Requiring opt-in prevents accidental external use while sibling
 * modules opt in via Gradle. Annotated API is excluded from ABI validation and may change or be
 * removed in any release without notice.
 */
@RequiresOptIn(
  message = "Internal kotlin-fhirpath API. It can change in any release without notice.",
  level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(
  AnnotationTarget.CLASS,
  AnnotationTarget.CONSTRUCTOR,
  AnnotationTarget.FUNCTION,
  AnnotationTarget.PROPERTY,
)
public annotation class InternalFhirPathApi
