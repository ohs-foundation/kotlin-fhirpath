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

package dev.ohs.fhir.fhirpath.types

import dev.ohs.fhir.fhirpath.InternalFhirPathApi

/**
 * Engine-internal representation of a type in the FHIRPath type system.
 *
 * Used internally for type resolution, type checking, and dispatch (e.g. evaluating operators and
 * functions like `is`, `as`, and `ofType()`). It represents a resolved `typeSpecifier` grammar
 * symbol like `System.Integer` or `FHIR.Patient`.
 *
 * Distinct from [TypeInfo]:
 * - [FhirPathType] is an engine-internal descriptor and is never part of a FHIRPath collection.
 * - [TypeInfo] is a runtime reflection object returned by `type()` as part of a FHIRPath collection
 *   and exposes properties (`.namespace`, `.name`, `.baseType`).
 *
 * Taxonomy:
 * - [FhirPathType]: all valid types in FHIRPath
 *     - [FhirType]: sealed interface representing FHIR model types
 *         - `FhirR4Type` (`FhirR4PrimitiveType`, `FhirR4ComplexType`, `FhirR4ResourceType`)
 *         - `FhirR4BType` (`FhirR4BPrimitiveType`, `FhirR4BComplexType`, `FhirR4BResourceType`)
 *         - `FhirR5Type` (`FhirR5PrimitiveType`, `FhirR5ComplexType`, `FhirR5ResourceType`)
 *     - [FhirPathSystemType]: enum class representing FHIRPath system types
 *
 * In FHIR, primitive types (e.g. FHIR `string`) are defined with underlying FHIRPath system types
 * (e.g. `System.String`). In our implementation, FHIR types are preserved as long as possible to
 * retain metadata (`id`, `extension`), but unwrapped to system types when needed for calculations.
 *
 * See [FHIRPath Specification](https://hl7.org/fhirpath/STU3/en/#types-and-reflection) and
 * [FHIR Types in FHIRPath](https://hl7.org/fhir/R5/fhirpath.html#types).
 */
@InternalFhirPathApi
public interface FhirPathType {
  public val namespace: String
  public val typeName: String

  /**
   * Direct base type within this type hierarchy (e.g. `FHIR.code` -> `FHIR.string`, `FHIR.Age` ->
   * `FHIR.Quantity`, `FHIR.Dosage` -> `FHIR.BackboneElement` in R4/R4B or `FHIR.BackboneType` in
   * R5), or `null` at the root of the hierarchy.
   */
  public val baseType: FhirPathType?
    get() = null

  public fun isSubtypeOf(superType: FhirPathType): Boolean {
    // Unlike other System types such as `Boolean` or `String`—whose FHIR counterparts are
    // lowercase (`boolean`, `string`), so `x is Boolean` resolves to `System.Boolean`—`Quantity`
    // exists in both namespaces with the same casing. Because unqualified names resolve in `FHIR`
    // before `System`, `x is Quantity` resolves to `FHIR.Quantity`. This special case is carved
    // out so `System.Quantity` literals (e.g. `10 'mg'`) still match `Quantity` in `is`, `as`, and
    // `ofType` (note: explicitly qualified `FHIR.Quantity` matches too since `isSubtypeOf` only
    // sees the resolved type).
    if (this == FhirPathSystemType.QUANTITY && superType.typeName == "Quantity") return true
    if (namespace != superType.namespace) return false

    var current: FhirPathType? = this
    while (current != null) {
      if (current == superType) return true
      current = current.baseType
    }
    return false
  }
}

@InternalFhirPathApi
public interface FhirType : FhirPathType {
  override val namespace: String
    get() = "FHIR"

  public val fhirVersion: FhirVersion
  abstract override val typeName: String
}

/** FHIR primitive types (e.g. `string`, `code`, `boolean`). Used by `hasValue()`. */
@InternalFhirPathApi public interface FhirPrimitiveType : FhirType

/**
 * Abstract FHIR base types that have no concrete generated enum entry (e.g. `Base`, `Element`,
 * `DataType`, `PrimitiveType`, `BackboneType`, and R5 `Resource`/`DomainResource`).
 */
@InternalFhirPathApi
public data class FhirAbstractType(
  override val typeName: String,
  override val fhirVersion: FhirVersion,
) : FhirType {
  override val baseType: FhirType?
    get() =
      when (typeName) {
        "Base" -> null
        "Element",
        "Resource" -> FhirAbstractType("Base", fhirVersion)
        "DataType" -> FhirAbstractType("Element", fhirVersion)
        "PrimitiveType",
        "BackboneType" -> FhirAbstractType("DataType", fhirVersion)
        "DomainResource" -> FhirAbstractType("Resource", fhirVersion)
        else -> null
      }

  @InternalFhirPathApi
  public companion object {
    private val R4_TYPES = setOf("Base", "Element")
    private val R4B_TYPES = setOf("Base", "Element", "DataType")
    private val R5_TYPES =
      setOf(
        "Base",
        "Element",
        "DataType",
        "PrimitiveType",
        "BackboneType",
        "Resource",
        "DomainResource",
      )

    public fun fromString(name: String, fhirVersion: FhirVersion): FhirAbstractType? {
      val supported =
        when (fhirVersion) {
          FhirVersion.R4 -> R4_TYPES
          FhirVersion.R4B -> R4B_TYPES
          FhirVersion.R5 -> R5_TYPES
        }
      return if (name in supported) FhirAbstractType(name, fhirVersion) else null
    }
  }
}

@InternalFhirPathApi
public enum class FhirPathSystemType(override val typeName: String) : FhirPathType {
  BOOLEAN("Boolean"),
  STRING("String"),
  INTEGER("Integer"),
  LONG("Long"),
  DECIMAL("Decimal"),
  DATE("Date"),
  DATETIME("DateTime"),
  TIME("Time"),
  QUANTITY("Quantity"),

  /**
   * While not defined as a system type in the FHIRPath specification, this addition gives
   * [TypeInfo] values a resolvable type, allowing expressions such as `(1.type()).type()` to work.
   */
  TYPE_INFO("TypeInfo");

  override val namespace: String = "System"

  @InternalFhirPathApi
  public companion object {
    public fun fromString(value: String): FhirPathSystemType? {
      return entries.find { it.typeName == value }
    }

    public fun fromObject(value: Any): FhirPathSystemType? {
      return when (value) {
        is TypeInfo -> TYPE_INFO
        is Boolean -> BOOLEAN
        is String -> STRING
        is Int -> INTEGER
        is Long -> LONG
        is FhirPathDecimal -> DECIMAL
        is FhirPathDate -> DATE
        is FhirPathDateTime -> DATETIME
        is FhirPathTime -> TIME
        is FhirPathQuantity -> QUANTITY
        else -> null
      }
    }
  }
}
