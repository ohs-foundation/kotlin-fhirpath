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
import com.squareup.kotlinpoet.LIST
import com.squareup.kotlinpoet.ParameterizedTypeName.Companion.parameterizedBy
import com.squareup.kotlinpoet.STAR
import com.squareup.kotlinpoet.asTypeName
import dev.ohs.fhir.fhirpath.codegen.model.schema.StructureDefinition
import dev.ohs.fhir.fhirpath.codegen.model.schema.backboneElements
import dev.ohs.fhir.fhirpath.codegen.model.schema.capitalized
import dev.ohs.fhir.fhirpath.codegen.model.schema.getNestedClassName

object ComplexTypeExtensionFileSpecGenerator {
  fun generate(
    modelPackageName: String,
    modelExtensionPackageName: String,
    complexTypeStructureDefinitions: List<StructureDefinition>,
    primitiveTypeStructureDefinitions: List<StructureDefinition>,
  ): FileSpec {
    val backboneElementClass = ClassName(modelPackageName, "BackboneElement")
    val enumerationClass = ClassName(modelPackageName, "Enumeration").parameterizedBy(STAR)
    val complexTypeClassNames = buildList {
      for (structureDefinition in complexTypeStructureDefinitions) {
        val modelClassName = ClassName(modelPackageName, structureDefinition.name.capitalized())
        add(modelClassName)
        // Nested classes of complex types (e.g. `Dosage.DoseAndRate`) extend `Element` directly.
        for (backboneElement in structureDefinition.backboneElements) {
          add(backboneElement.key.getNestedClassName(modelClassName))
        }
      }
    }
    val primitiveTypeClassNames =
      primitiveTypeStructureDefinitions.map { ClassName(modelPackageName, it.name.capitalized()) }

    return FileSpec.builder(modelExtensionPackageName, "MoreComplexTypes")
      .addFunction(
        FunSpec.builder("getProperty")
          .addModifiers(KModifier.INTERNAL)
          .receiver(enumerationClass)
          .returns(Any::class.asTypeName().copy(nullable = true))
          .addParameter(name = "name", type = String::class)
          .beginControlFlow("return when(name)")
          .addStatement("%S -> this.id", "id")
          .addStatement("%S -> this.extension", "extension")
          .addStatement("%S -> this.value", "value")
          .addStatement("else -> error(\"\$name is not a valid property name\")")
          .endControlFlow()
          .build()
      )
      .addFunction(
        FunSpec.builder("hasProperty")
          .addModifiers(KModifier.INTERNAL)
          .receiver(enumerationClass)
          .returns(Boolean::class)
          .addParameter(name = "name", type = String::class)
          .beginControlFlow("return when(name)")
          .addStatement("%S -> true", "id")
          .addStatement("%S -> true", "extension")
          .addStatement("%S -> true", "value")
          .addStatement("else -> false")
          .endControlFlow()
          .build()
      )
      .addFunction(
        FunSpec.builder("getAllChildren")
          .addModifiers(KModifier.INTERNAL)
          .receiver(enumerationClass)
          .returns(LIST.parameterizedBy(Any::class.asTypeName()))
          .addCode(
            CodeBlock.builder()
              .add("return buildList {\n")
              .indent()
              .add("this@getAllChildren.id?.let { add(it) }\n")
              .add("addAll(this@getAllChildren.extension)\n")
              .add("this@getAllChildren.value?.let { add(it) }\n")
              .unindent()
              .add("}\n")
              .build()
          )
          .build()
      )
      .addFunction(
        FunSpec.builder("getProperty")
          .addModifiers(KModifier.INTERNAL)
          .receiver(ClassName(modelPackageName, "Element"))
          .returns(Any::class.asTypeName().copy(nullable = true))
          .addParameter(name = "name", type = String::class)
          .beginControlFlow("return when(this)")
          .apply {
            for (typeClassName in complexTypeClassNames) {
              addStatement("is %T -> getProperty(name)", typeClassName)
            }
            // Resource backbone elements (e.g. `Patient.Contact`) delegate to
            // `MoreBackboneElements.kt`.
            addStatement("is %T -> getProperty(name)", backboneElementClass)
            for (typeClassName in primitiveTypeClassNames) {
              addStatement("is %T -> getProperty(name)", typeClassName)
            }
            addStatement("is %T -> getProperty(name)", enumerationClass)
            addStatement("else -> null")
          }
          .endControlFlow()
          .build()
      )
      .addFunction(
        FunSpec.builder("hasProperty")
          .addModifiers(KModifier.INTERNAL)
          .receiver(ClassName(modelPackageName, "Element"))
          .returns(Boolean::class)
          .addParameter(name = "name", type = String::class)
          .beginControlFlow("return when(this)")
          .apply {
            for (typeClassName in complexTypeClassNames) {
              addStatement("is %T -> hasProperty(name)", typeClassName)
            }
            addStatement("is %T -> hasProperty(name)", backboneElementClass)
            for (typeClassName in primitiveTypeClassNames) {
              addStatement("is %T -> hasProperty(name)", typeClassName)
            }
            addStatement("is %T -> hasProperty(name)", enumerationClass)
            addStatement("else -> false")
          }
          .endControlFlow()
          .build()
      )
      .addFunction(
        FunSpec.builder("getAllChildren")
          .addModifiers(KModifier.INTERNAL)
          .receiver(ClassName(modelPackageName, "Element"))
          .returns(LIST.parameterizedBy(Any::class.asTypeName()))
          .beginControlFlow("return when(this)")
          .apply {
            for (typeClassName in complexTypeClassNames) {
              addStatement("is %T -> getAllChildren()", typeClassName)
            }
            addStatement("is %T -> getAllChildren()", backboneElementClass)
            for (typeClassName in primitiveTypeClassNames) {
              addStatement("is %T -> getAllChildren()", typeClassName)
            }
            addStatement("is %T -> getAllChildren()", enumerationClass)
            addStatement("else -> emptyList()")
          }
          .endControlFlow()
          .build()
      )
      .build()
  }
}
