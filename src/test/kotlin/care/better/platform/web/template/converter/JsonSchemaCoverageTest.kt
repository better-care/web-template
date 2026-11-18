/* Copyright 2026 Better Ltd (www.better.care)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package care.better.platform.web.template.converter

import care.better.platform.web.template.WebTemplate
import care.better.platform.web.template.abstraction.AbstractWebTemplateTest
import care.better.platform.web.template.builder.WebTemplateBuilder
import care.better.platform.web.template.builder.context.WebTemplateBuilderContext
import care.better.platform.web.template.builder.model.WebTemplateNode
import care.better.platform.web.template.converter.raw.context.ConversionContext
import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.openehr.rm.composition.Action
import org.openehr.rm.composition.Composition
import org.openehr.rm.composition.ContentItem
import org.openehr.rm.composition.Section
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

/**
 * Converts every composition of the test resources that can be paired with its template to STRUCTURED and FLAT format, plain and
 * formatted, whole and by the AQL path of each of its actions, and checks every key written is described by
 * [WebTemplate.getStructuredJsonSchema] and [WebTemplate.getFlatJsonSchema].
 */
class JsonSchemaCoverageTest : AbstractWebTemplateTest() {
    private val root: Path = Paths.get(JsonSchemaCoverageTest::class.java.getResource("/")!!.toURI())

    @Test
    fun everyWrittenStructuredKeyIsDescribed() {
        val samples = samples()
        val problems = sortedSetOf<String>()
        var conversions = 0
        samples.forEach { sample ->
            val schema = sample.webTemplate.getStructuredJsonSchema()
            listOf(
                sample.webTemplate.convertFromRawToStructured(sample.composition),
                sample.webTemplate.convertFormattedFromRawToStructured(sample.composition)).forEach { json ->
                conversions++
                undescribed(json!!, schema, schema, "", "${sample.name} ", problems)
            }
            actions(sample.composition.content).forEach { action ->
                actionNodes(sample.webTemplate.tree, action).forEach { node ->
                    val fromRawConversion = FromRawConversion.createForAqlPath(node.path)
                    val actionSchema = sample.webTemplate.getStructuredJsonSchema(fromRawConversion)
                    listOf(
                        sample.webTemplate.convertFromRawToStructured(action, fromRawConversion),
                        sample.webTemplate.convertFormattedFromRawToStructured(action, fromRawConversion)).forEach { json ->
                        conversions++
                        undescribed(json!!, actionSchema, actionSchema, "", "${sample.name} ${node.path} ", problems)
                    }
                }
            }
        }

        assertThat(samples.size).isGreaterThan(200)
        assertThat(conversions).isGreaterThan(900)
        assertThat(problems).isEmpty()
    }

    @Test
    fun everyWrittenFlatPathIsDescribed() {
        val samples = samples()
        val problems = sortedSetOf<String>()
        var conversions = 0
        samples.forEach { sample ->
            val schema = sample.webTemplate.getFlatJsonSchema()
            listOf(
                sample.webTemplate.convertFromRawToFlat(sample.composition),
                sample.webTemplate.convertFormattedFromRawToFlat(sample.composition)).forEach { flat ->
                conversions++
                undescribed(flat, schema, "${sample.name} ", problems)
            }
            actions(sample.composition.content).forEach { action ->
                actionNodes(sample.webTemplate.tree, action).forEach { node ->
                    val fromRawConversion = FromRawConversion.createForAqlPath(node.path)
                    val actionSchema = sample.webTemplate.getFlatJsonSchema(fromRawConversion)
                    listOf(
                        sample.webTemplate.convertFromRawToFlat(action, fromRawConversion),
                        sample.webTemplate.convertFormattedFromRawToFlat(action, fromRawConversion)).forEach { flat ->
                        conversions++
                        undescribed(flat, actionSchema, "${sample.name} ${node.path} ", problems)
                    }
                }
            }
        }

        assertThat(samples.size).isGreaterThan(200)
        assertThat(conversions).isGreaterThan(900)
        assertThat(problems).isEmpty()
    }

    private fun undescribed(flat: Map<String, *>, schema: JsonNode, sample: String, problems: MutableSet<String>) {
        val patterns = schema.path("patternProperties").fieldNames().asSequence().map { Regex(it) }.toList()
        flat.keys.filter { path -> patterns.none { it.containsMatchIn(path) } }.forEach { problems.add("$sample$it: not described") }
    }

    /**
     * Checks [json] against [referring], which may refer to a definition of [root].
     */
    private fun undescribed(json: JsonNode, root: JsonNode, referring: JsonNode, path: String, sample: String, problems: MutableSet<String>) {
        val schema = referring.get("\$ref")?.let { root.at(it.asText().removePrefix("#")) } ?: referring
        val open = !schema.path("additionalProperties").isBoolean || schema.path("additionalProperties").booleanValue()
        val type = schema.path("type").asText(null)
        when {
            json.isArray -> {
                val items = schema.get("items")
                when {
                    items != null -> json.forEach { undescribed(it, root, items, "$path[]", sample, problems) }
                    !open -> problems.add("$sample$path: array, described as ${type ?: "a value"}")
                }
            }
            json.isObject -> {
                if (type == "array") {
                    problems.add("$sample$path: object, described as an array")
                }
                json.fields().forEach { (name, value) ->
                    val property = schema.path("properties").get(name)
                    when {
                        property != null -> undescribed(value, root, property, "$path/$name", sample, problems)
                        !open -> problems.add("$sample$path/$name: not described")
                    }
                }
            }
            else -> {
                // Codes are not checked against `enum`: some of these compositions hold codes their templates do not allow.
                if (type == "object" || type == "array") {
                    problems.add("$sample$path: plain value, described as $type")
                }
            }
        }
    }

    private fun actions(content: List<ContentItem>): List<Action> =
        content.flatMap {
            when (it) {
                is Action -> listOf(it)
                is Section -> actions(it.items)
                else -> emptyList()
            }
        }

    private fun actionNodes(webTemplateNode: WebTemplateNode, action: Action): List<WebTemplateNode> =
        getWebTemplateNodes(webTemplateNode) { it.rmType == "ACTION" && it.amNode.archetypeNodeId == action.archetypeNodeId }

    /**
     * Pairs the RAW compositions with templates by template ID, and the FLAT and STRUCTURED ones by the ID of the root node of the web
     * template, in the template's language and in English. Whatever cannot be paired or converted is left out.
     */
    private fun samples(): List<Sample> {
        val files = Files.walk(root).use { stream -> stream.filter { Files.isRegularFile(it) }.toList() }
        val templates = files.filter { it.toString().endsWith(".opt") || it.toString().endsWith(".xml") }
            .mapNotNull { file -> attempt { getTemplate(resource(file)).takeIf { it.templateId?.value != null && it.definition != null } } }
        val webTemplates = templates.flatMap { template ->
            listOfNotNull(template.language?.codeString, "en").distinct().mapNotNull { language ->
                attempt { WebTemplateBuilder.buildNonNull(template, WebTemplateBuilderContext(language)) }
            }
        }
        val byTemplateId = webTemplates.groupBy { it.templateId }
        val byRootId = webTemplates.groupBy { it.tree.jsonId }

        val raw = files.filter { it.toString().endsWith(".xml") }.flatMap { file ->
            val composition = attempt { getComposition(resource(file)) } ?: return@flatMap emptyList()
            val templateId = composition.archetypeDetails?.templateId?.value ?: return@flatMap emptyList()
            byTemplateId[templateId].orEmpty().take(1).map { Sample(resource(file), it, composition) }
        }
        val json = files.filter { it.toString().endsWith(".json") }.flatMap { file ->
            val node = attempt { getObjectMapper().readTree(getJson(resource(file))) } as? ObjectNode ?: return@flatMap emptyList()
            val names = node.fieldNames().asSequence().toList()
            val flat = names.any { it.contains('/') }
            val rootIds = names.map { it.substringBefore('/') }.filter { it != "ctx" }.distinct()
            rootIds.flatMap { byRootId[it].orEmpty() }.firstNotNullOfOrNull { webTemplate ->
                attempt {
                    val context = ConversionContext.create().withLanguage("en").withTerritory("SI").withComposerName("composer").build()
                    val composition: Composition? =
                        if (flat)
                            webTemplate.convertFromFlatToRaw(getObjectMapper().convertValue(node, object : TypeReference<Map<String, Any?>>() {}), context)
                        else
                            webTemplate.convertFromStructuredToRaw(node, context)
                    composition?.let { Sample(resource(file), webTemplate, it) }
                }
            }.let { listOfNotNull(it) }
        }
        return raw + json
    }

    private fun resource(file: Path): String = "/" + root.relativize(file).toString().replace('\\', '/')

    private fun <T> attempt(supplier: () -> T?): T? =
        try {
            supplier()
        } catch (ignored: Exception) {
            null
        }

    private class Sample(val name: String, val webTemplate: WebTemplate, val composition: Composition)
}
