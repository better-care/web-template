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

package care.better.platform.web.template.converter.flat

import care.better.platform.web.template.WebTemplate
import care.better.platform.web.template.converter.FromRawConversion
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.structured.StructuredSchemaBuilder
import com.fasterxml.jackson.databind.node.ObjectNode

/**
 * @author Matija Polajnar
 * @since 4.3.8
 *
 * Builds the JSON Schema of an RM object in FLAT format from its description in STRUCTURED format, which FLAT spells as paths: a key
 * of an array becomes a path segment with an optional index (`/key:0`), an attribute is appended to its value's path (`|magnitude`)
 * and a plain value is the value of its path. Where FLAT spells a property differently, the mapper that describes it says how
 * ([StructuredSchema.flatNames]).
 */
internal object FlatSchemaBuilder {
    private const val INDEX = "(?::\\d+)?"

    // A value whose content is not known: any path under it. Nothing is under an attribute, which is a plain value.
    private const val ANY_UNDER = "(?:[/|:].*)?"

    private val metaCharacters = Regex("""[\\^$.|?*+()\[\]{}]""")

    /**
     * Builds the JSON Schema of the RM object in FLAT format: the composition, or the RM object at the AQL or web template path of
     * [fromRawConversion].
     *
     * @param webTemplate [WebTemplate]
     * @param fromRawConversion [FromRawConversion]
     * @return JSON Schema
     */
    fun build(webTemplate: WebTemplate, fromRawConversion: FromRawConversion): ObjectNode {
        val structured = StructuredSchemaBuilder.describe(webTemplate, fromRawConversion).also { limitRmAttributes(it) }
        val paths = linkedMapOf<String, ObjectNode>()
        // The root is a single object under its key, so its path has no index.
        structured.properties.forEach { (name, schema) -> collect(escape(name), schema, null, paths) }
        return with(ConversionObjectMapper.createObjectNode()) {
            this.put("type", "object")
            structured.description?.also { this.put("description", it) }
            with(this.putObject("patternProperties")) {
                paths.forEach { (path, value) -> this.set<ObjectNode>("^$path$", value) }
            }
            this.put("additionalProperties", false)
            this
        }
    }

    /**
     * Describes the values of RM attributes (`_` keys) one level deep. FLAT format has no references, so in full (feeder audits,
     * reference ranges, term mappings and their own attributes) they would be repeated under every node that has them and make the
     * schema of even a small template megabytes long.
     */
    private fun limitRmAttributes(schema: StructuredSchema) {
        schema.properties.entries.forEach { property ->
            if (property.key.startsWith("_")) {
                property.setValue(property.value.shallow())
            } else {
                limitRmAttributes(property.value)
            }
        }
        schema.items?.also { limitRmAttributes(it) }
    }

    /**
     * Collects the paths of [schema] under [path]; a value without a description of its own (an attribute) is described as its node
     * is, by [description].
     */
    private fun collect(path: String, schema: StructuredSchema, description: String?, paths: MutableMap<String, ObjectNode>) {
        val own = schema.description ?: description
        if (schema.allowsArbitraryAttributes) {
            paths[if (isAttribute(path)) "$path$INDEX" else "$path$ANY_UNDER"] = value(own, null)
            return
        }
        val items = schema.items
        if (schema.type == "array" && items != null) {
            collect("$path$INDEX", items, own, paths)
            return
        }
        if (schema.type != "object") {
            paths[path] = value(own, schema.values)
        }
        schema.properties.forEach { (name, property) ->
            val flatName = schema.flatNames[name] ?: name
            val propertyPath = when {
                flatName.isEmpty() -> path
                flatName.startsWith("|") -> "$path${escape(flatName)}"
                else -> "$path/${escape(flatName)}"
            }
            collect(propertyPath, property, own, paths)
        }
    }

    private fun value(description: String?, enum: Set<String>?): ObjectNode =
        with(ConversionObjectMapper.createObjectNode()) {
            description?.also { this.put("description", it) }
            enum?.also { values -> this.putArray("enum").also { array -> values.forEach { array.add(it) } } }
            this
        }

    private fun isAttribute(path: String): Boolean = path.substringAfterLast('/').contains("\\|")

    private fun escape(name: String): String = name.replace(metaCharacters) { "\\${it.value}" }
}
