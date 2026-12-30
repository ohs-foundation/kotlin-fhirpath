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

package dev.ohs.fhir.fhirpath.codegen.model

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.FileSpec
import com.squareup.kotlinpoet.FunSpec
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.PropertySpec
import com.squareup.kotlinpoet.TypeSpec
import com.squareup.kotlinpoet.joinToCode
import dev.ohs.fhir.fhirpath.codegen.model.schema.StructureDefinition
import dev.ohs.fhir.fhirpath.codegen.model.schema.StructureDefinition.Kind
import dev.ohs.fhir.fhirpath.codegen.model.schema.sortedSubtypesFirst

object ComplexTypeEnumFileSpecGenerator {
  fun generate(
    modelPackageName: String,
    fhirPathPackageName: String,
    fhirVersion: String,
    structureDefinitions: List<StructureDefinition>,
  ): FileSpec {
    val className = ClassName(fhirPathPackageName, "Fhir${fhirVersion.uppercase()}ComplexType")
    // Subtypes must precede supertypes in order for `fromObject` to return the concrete type.
    val sortedComplexDefinitions = structureDefinitions.sortedSubtypesFirst()

    return FileSpec.builder(className)
      .addType(
        TypeSpec.enumBuilder(className)
          .addModifiers(KModifier.INTERNAL)
          .addSuperinterface(ClassName(fhirPathPackageName, "Fhir${fhirVersion.uppercase()}Type"))
          .primaryConstructor(
            FunSpec.constructorBuilder().addParameter("typeName", String::class).build()
          )
          .addProperty(
            PropertySpec.builder("typeName", String::class, KModifier.OVERRIDE)
              .initializer("typeName")
              .build()
          )
          .apply {
            for (structureDefinition in structureDefinitions) {
              when (structureDefinition.kind) {
                Kind.COMPLEX_TYPE -> {
                  val typeName = structureDefinition.name
                  addEnumConstant(
                    typeName,
                    TypeSpec.anonymousClassBuilder()
                      .addSuperclassConstructorParameter("%S", typeName)
                      .build(),
                  )
                }
                else ->
                  error(
                    "Unexpected kind: ${structureDefinition.kind} for ${structureDefinition.name}"
                  )
              }
            }
          }
          .addProperty(
            structureDefinitions.buildBaseTypePropertySpec(
              fhirPathPackageName = fhirPathPackageName,
              fhirVersion = fhirVersion,
              enumConstantName = { it.name },
            )
          )
          .addType(
            TypeSpec.companionObjectBuilder()
              .addFunction(
                FunSpec.builder("fromString")
                  .addParameter("value", String::class)
                  .returns(className.copy(nullable = true))
                  .addStatement("return entries.find { it.typeName == value }")
                  .build()
              )
              .addFunction(
                FunSpec.builder("fromObject")
                  .addParameter("value", Any::class)
                  .returns(className.copy(nullable = true))
                  .addStatement(
                    "return %L",
                    CodeBlock.builder()
                      .beginControlFlow("when (value)")
                      .apply {
                        for (structureDefinition in sortedComplexDefinitions) {
                          when (structureDefinition.kind) {
                            Kind.COMPLEX_TYPE -> {
                              val typeName = structureDefinition.name
                              addStatement(
                                "is %T -> %N",
                                ClassName(modelPackageName, typeName),
                                typeName,
                              )
                            }
                            else ->
                              error(
                                "Unexpected kind: ${structureDefinition.kind} for ${structureDefinition.name}"
                              )
                          }
                        }
                      }
                      .addStatement("else -> null")
                      .endControlFlow()
                      .build(),
                  )
                  .build()
              )
              .build()
          )
          .build()
      )
      .build()
  }
}

internal fun List<StructureDefinition>.buildBaseTypePropertySpec(
  fhirPathPackageName: String,
  fhirVersion: String,
  enumConstantName: (StructureDefinition) -> String,
): PropertySpec {
  val fhirTypeClass = ClassName(fhirPathPackageName, "FhirType")
  val fhirAbstractTypeClass = ClassName(fhirPathPackageName, "FhirAbstractType")
  val fhirVersionClass = ClassName(fhirPathPackageName, "FhirVersion")
  val fhirVersionName = fhirVersion.uppercase()

  val definitionsByUrl = associateBy { it.url }

  fun baseExpr(baseUrl: String): CodeBlock {
    val baseDef = definitionsByUrl[baseUrl]
    return if (baseDef != null) {
      CodeBlock.of("%N", enumConstantName(baseDef))
    } else {
      val baseName = baseUrl.substringAfterLast('/')
      CodeBlock.of(
        "%T(%S, %T.%N)",
        fhirAbstractTypeClass,
        baseName,
        fhirVersionClass,
        fhirVersionName,
      )
    }
  }

  val groupedByBaseUrl = groupBy { def ->
    requireNotNull(def.baseDefinition) { "Missing baseDefinition for ${def.name}" }
  }

  // Use the most common base type as the `else` branch for readability.
  val defaultEntry =
    groupedByBaseUrl.entries.maxWith(
      compareBy<Map.Entry<String, List<StructureDefinition>>> { it.value.size }.thenBy { it.key }
    )
  val otherEntries =
    groupedByBaseUrl.entries
      .filter { it.key != defaultEntry.key }
      .sortedBy { it.key.substringAfterLast('/') }

  val getterBody =
    if (otherEntries.isEmpty()) {
      baseExpr(defaultEntry.key)
    } else {
      CodeBlock.builder()
        .beginControlFlow("when (this)")
        .apply {
          for ((baseUrl, subtypes) in otherEntries) {
            addStatement(
              "%L -> %L",
              subtypes.map { CodeBlock.of("%N", enumConstantName(it)) }.joinToCode(", "),
              baseExpr(baseUrl),
            )
          }
          addStatement("else -> %L", baseExpr(defaultEntry.key))
        }
        .endControlFlow()
        .build()
    }

  return PropertySpec.builder("baseType", fhirTypeClass, KModifier.OVERRIDE)
    .getter(FunSpec.getterBuilder().addStatement("return %L", getterBody).build())
    .build()
}
