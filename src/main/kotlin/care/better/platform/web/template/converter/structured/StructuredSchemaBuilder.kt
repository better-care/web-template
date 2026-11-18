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

package care.better.platform.web.template.converter.structured

import care.better.platform.utils.RmUtils
import care.better.platform.utils.exception.RmClassCastException
import care.better.platform.web.template.WebTemplate
import care.better.platform.web.template.builder.model.WebTemplateInputType
import care.better.platform.web.template.builder.model.WebTemplateNode
import care.better.platform.web.template.converter.constant.WebTemplateConstants.CODE
import care.better.platform.web.template.converter.constant.WebTemplateConstants.CONTEXT
import care.better.platform.web.template.converter.constant.WebTemplateConstants.GENERIC_FIELDS
import care.better.platform.web.template.converter.FromRawConversion
import care.better.platform.web.template.converter.structured.mapper.RmObjectToStructuredMapperDelegator
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.rm.datatypes.DvInterval

/**
 * @author Matija Polajnar
 * @since 4.3.8
 *
 * Builds the JSON Schema of an RM object in STRUCTURED format, following the web template the way [AbstractRawToStructuredConverter]
 * does and letting each mapper describe what it writes.
 */
internal object StructuredSchemaBuilder {
    private const val MAX_DESCRIBED_CODES = 30

    /**
     * Builds the JSON Schema of the RM object in STRUCTURED format: the composition, or the RM object at the AQL or web template path of
     * [fromRawConversion].
     *
     * @param webTemplate [WebTemplate]
     * @param fromRawConversion [FromRawConversion]
     * @return JSON Schema
     */
    fun build(webTemplate: WebTemplate, fromRawConversion: FromRawConversion): ObjectNode = describe(webTemplate, fromRawConversion).toJson()

    /**
     * Describes the RM object in STRUCTURED format, as [build] does.
     *
     * @param webTemplate [WebTemplate]
     * @param fromRawConversion [FromRawConversion]
     * @return [StructuredSchema]
     */
    fun describe(webTemplate: WebTemplate, fromRawConversion: FromRawConversion): StructuredSchema {
        val state = SchemaBuildingState()
        return if (fromRawConversion.aqlPath.isNullOrBlank() && fromRawConversion.webTemplatePath.isNullOrBlank()) {
            StructuredSchema.obj("Composition of template ${webTemplate.templateId}")
                .property(webTemplate.tree.jsonId, root(webTemplate.tree, state))
                // Written only for compositions saved by the form renderer; the fields are the form's own.
                .property(CONTEXT, StructuredSchema.obj().property(GENERIC_FIELDS, StructuredSchema.any("Generic fields of the form")))
        } else {
            val webTemplateNode =
                if (fromRawConversion.webTemplatePath.isNullOrBlank())
                    webTemplate.findWebTemplateNodeByAqlPath(fromRawConversion.aqlPath!!)
                else
                    webTemplate.findWebTemplateNode(fromRawConversion.webTemplatePath)
            StructuredSchema.obj().property(webTemplateNode.jsonId, root(webTemplateNode, state))
        }
    }

    private fun root(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        node(webTemplateNode, listOf(webTemplateNode.rmType), state)

    /**
     * Describes [webTemplateNode] reached through RM objects of [rmTypes]: like the converter, it merges what is written for each of
     * them into one value, and a value written plainly is then moved under its default attribute.
     */
    private fun node(webTemplateNode: WebTemplateNode, rmTypes: List<String>, state: SchemaBuildingState): StructuredSchema {
        val schema = writtenRmTypes(webTemplateNode, rmTypes).mapNotNull { RmObjectToStructuredMapperDelegator.describe(webTemplateNode, state, it) }
            .reduceOrNull { schema, other -> schema.merge(other) } ?: StructuredSchema.obj()
        schema.description = "${label(webTemplateNode)} (${webTemplateNode.rmType})"
        if (rmTypes.size > 1) {
            defaultValueNodeAttribute(rmTypes.last())?.also { schema.property(it) }
        }
        defineRmAttributes(schema)
        if (!isInterval(webTemplateNode)) {
            webTemplateNode.children.forEach { child ->
                val childSchema = node(child, child.chain.map { it.rmType }, state)
                schema.property(child.jsonId, StructuredSchema.array(childSchema, "${label(child)} (${child.rmType})"))
            }
        }
        describeCodes(webTemplateNode, schema)
        return schema
    }

    /**
     * Returns the types of the RM objects written for [webTemplateNode] reached through RM objects of [rmTypes]: a coded text node with
     * an open list may also hold plain text (see the converter's isCodedTextForOtherAttribute).
     */
    private fun writtenRmTypes(webTemplateNode: WebTemplateNode, rmTypes: List<String>): List<String> =
        if (webTemplateNode.hasInput() && webTemplateNode.getInput()?.listOpen == true)
            rmTypes.flatMap { if (it == "DV_CODED_TEXT") listOf(it, "DV_TEXT") else listOf(it) }
        else
            rmTypes

    /**
     * Describes the values of RM attributes (`_` keys) by definitions: written in place, they would be repeated under every node that
     * has them, and in full (feeder audits, reference ranges, term mappings and their own attributes) they would make the schema of
     * even a small template megabytes long.
     */
    private fun defineRmAttributes(schema: StructuredSchema) {
        schema.properties.entries.forEach { property ->
            if (property.key.startsWith("_")) {
                property.setValue(define(property.key.removePrefix("_"), property.value))
            } else {
                defineRmAttributes(property.value)
            }
        }
        schema.items?.also { defineRmAttributes(it) }
    }

    private fun define(name: String, schema: StructuredSchema): StructuredSchema {
        val items = schema.items
        return when {
            schema.type == "array" && items != null -> schema.also { it.items = define(name, items) }
            schema.definition != null -> schema
            else -> StructuredSchema.definition(name, schema)
        }
    }

    private fun describeCodes(webTemplateNode: WebTemplateNode, schema: StructuredSchema) {
        val code = schema.properties["|$CODE"] ?: return
        val inputs = webTemplateNode.inputs.filter { it.type == WebTemplateInputType.CODED_TEXT && (it.suffix == null || it.suffix == CODE) }
        val codes = inputs.flatMap { it.list }.distinctBy { it.value }
        if (codes.isEmpty() || inputs.any { it.listOpen == true }) {
            return
        }
        code.values = codes.map { it.value }.toSet()
        val listed = codes.take(MAX_DESCRIBED_CODES).joinToString { if (it.label.isNullOrBlank()) it.value else "${it.value} = ${it.label}" }
        code.description = "Codes: $listed${if (codes.size > MAX_DESCRIBED_CODES) ", …" else ""}"
    }

    private fun defaultValueNodeAttribute(rmType: String): String? =
        try {
            RmObjectToStructuredMapperDelegator.delegateResolveDefaultValueNodeAttribute(RmUtils.getRmClass(rmType), "").takeIf { it.isNotEmpty() }
        } catch (ignored: RmClassCastException) {
            null
        }

    private fun isInterval(webTemplateNode: WebTemplateNode): Boolean =
        try {
            DvInterval::class.java.isAssignableFrom(RmUtils.getRmClass(webTemplateNode.rmType))
        } catch (ignored: RmClassCastException) {
            false
        }

    private fun label(webTemplateNode: WebTemplateNode): String = webTemplateNode.localizedName ?: webTemplateNode.name ?: webTemplateNode.jsonId
}
