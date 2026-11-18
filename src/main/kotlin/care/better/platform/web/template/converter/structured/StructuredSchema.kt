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

import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import com.fasterxml.jackson.databind.node.ObjectNode

/**
 * @author Matija Polajnar
 * @since 4.3.8
 *
 * Mutable JSON Schema of a value in STRUCTURED format, limited to `type`, `description`, `enum`, `properties`, `items`,
 * `additionalProperties` and `$ref`. An object is closed (lists every key it may have) unless [allowsArbitraryAttributes] is set; a value without a type
 * may be either a plain value or an object of the listed properties. A property spelled differently in FLAT format has its FLAT name
 * in [flatNames]. A [definition] is a reference to a schema written once under `$defs`, which lets a value contain itself.
 */
internal class StructuredSchema private constructor(var type: String?, var description: String? = null) {
    companion object {
        /**
         * Creates the schema of an object.
         *
         * @param description Description
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun obj(description: String? = null): StructuredSchema = StructuredSchema("object", description)

        /**
         * Creates the schema of a value that is either plain or an object of the properties added to it.
         *
         * @param description Description
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun value(description: String? = null): StructuredSchema = StructuredSchema(null, description)

        /**
         * Creates the schema of an array.
         *
         * @param items [StructuredSchema] of the array items
         * @param description Description
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun array(items: StructuredSchema, description: String? = null): StructuredSchema =
            StructuredSchema("array", description).also { it.items = items }

        /**
         * Creates the schema of a value whose shape is not known, so any key under it is accepted.
         *
         * @param description Description
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun any(description: String? = null): StructuredSchema = StructuredSchema(null, description).also { it.allowsArbitraryAttributes = true }

        /**
         * Creates a reference to the definition [name] of [schema].
         *
         * @param name Name of the definition
         * @param schema [StructuredSchema] of the definition
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun definition(name: String, schema: StructuredSchema): StructuredSchema = reference(Definition(name).also { it.schema = schema })

        /**
         * Creates a reference to [definition], whose schema may still be being described.
         *
         * @param definition [Definition]
         * @return [StructuredSchema]
         */
        @JvmStatic
        fun reference(definition: Definition): StructuredSchema = StructuredSchema(null).also { it.definition = definition }
    }

    /**
     * A schema referred to by name; the schemas of definitions that describe the same values are written once. Its schema is not
     * changed once described, as references to it may be anywhere: merging a reference merges into a new definition.
     */
    internal class Definition(val name: String) {
        lateinit var schema: StructuredSchema
    }

    val properties: MutableMap<String, StructuredSchema> = linkedMapOf()
    var items: StructuredSchema? = null
    var values: Set<String>? = null
    var allowsArbitraryAttributes: Boolean = false
    val flatNames: MutableMap<String, String> = linkedMapOf()
    var definition: Definition? = null
        private set

    /**
     * Adds property [name], merged with the one already there.
     *
     * @param name Property name
     * @param schema [StructuredSchema] of the property
     * @param flatName Name of the property in FLAT format, where it differs: `|`-prefixed for an attribute, empty for the value of
     * the path itself
     * @return This [StructuredSchema]
     */
    fun property(name: String, schema: StructuredSchema = value(), flatName: String? = null): StructuredSchema {
        properties[name] = properties[name]?.merge(schema) ?: schema
        flatName?.also { flatNames[name] = it }
        return this
    }

    /**
     * Adds property [name] holding an array of [items], as written by `putSingletonAsArray` and `putCollectionAsArray`; nothing when
     * [items] is `null` (no mapper writes the value).
     *
     * @param name Property name
     * @param items [StructuredSchema] of the array items
     * @return This [StructuredSchema]
     */
    fun arrayProperty(name: String, items: StructuredSchema?): StructuredSchema = if (items == null) this else property(name, array(items))

    /**
     * Merges [other] into this schema, so that it describes the values of both. [other] is left as it is: what this schema takes from
     * it is copied.
     *
     * @param other [StructuredSchema]
     * @return This [StructuredSchema]
     */
    fun merge(other: StructuredSchema): StructuredSchema = merge(other, mutableMapOf())

    /**
     * Merges [other] into this schema; definitions being merged are in [merging], by the definitions (or schemas) merged.
     */
    private fun merge(other: StructuredSchema, merging: MutableMap<Pair<Any, Any>, Definition>): StructuredSchema {
        if (this === other || definition != null && definition === other.definition) {
            return this
        }
        if (definition != null || other.definition != null) {
            return mergeDefinitions(other, merging)
        }
        if (type != other.type) {
            type = null
        }
        description = description ?: other.description
        other.properties.forEach { (name, schema) ->
            properties[name] = properties[name]?.merge(schema, merging) ?: schema.copy()
            other.flatNames[name]?.also { flatNames[name] = it }
        }
        val otherItems = other.items
        if (otherItems != null) {
            items = items?.merge(otherItems, merging) ?: otherItems.copy()
        }
        // A value without an enum may be anything, so only two enums are united.
        values = values?.let { values -> other.values?.let { values + it } }
        allowsArbitraryAttributes = allowsArbitraryAttributes || other.allowsArbitraryAttributes
        return this
    }

    /**
     * Merges [other] into a new definition, leaving the schemas of both definitions as they are. Definitions merged while their
     * merge is in progress are referred to by the definition being merged into.
     */
    private fun mergeDefinitions(other: StructuredSchema, merging: MutableMap<Pair<Any, Any>, Definition>): StructuredSchema {
        val key = Pair(definition ?: this, other.definition ?: other)
        merging[key]?.also { return reference(it) }
        val merged = Definition((definition ?: other.definition)!!.name)
        merging[key] = merged
        try {
            merged.schema = resolved().copy().merge(other.resolved(), merging)
        } finally {
            merging.remove(key)
        }
        return reference(merged)
    }

    private fun resolved(): StructuredSchema = definition?.schema ?: this

    private fun copy(): StructuredSchema =
        StructuredSchema(type, description).also { copy ->
            copy.definition = definition
            copy.values = values
            copy.allowsArbitraryAttributes = allowsArbitraryAttributes
            copy.items = items?.copy()
            copy.flatNames.putAll(flatNames)
            properties.forEach { (name, schema) -> copy.properties[name] = schema.copy() }
        }

    /**
     * Returns a copy of this schema that lists its keys but describes nothing under them, except through arrays.
     *
     * @return [StructuredSchema]
     */
    fun shallow(): StructuredSchema =
        definition?.schema?.shallow() ?: StructuredSchema(type, description).also { copy ->
            copy.values = values
            copy.allowsArbitraryAttributes = allowsArbitraryAttributes
            copy.items = items?.shallow()
            copy.flatNames.putAll(flatNames)
            properties.forEach { (name, schema) -> copy.properties[name] = any(schema.description) }
        }

    /**
     * Returns this schema as JSON Schema, with the definitions it refers to under `$defs`. Definitions that describe the same values
     * are written once, under their name or, if another definition of that name describes other values, under their name and number.
     *
     * @return [ObjectNode]
     */
    fun toJson(): ObjectNode {
        val names = nameDefinitions()
        val json = toJson { names.getValue(it) }
        if (names.isNotEmpty()) {
            with(json.putObject("\$defs")) {
                names.entries.distinctBy { it.value }.forEach { (definition, name) -> this.set<ObjectNode>(name, definition.schema.toJson { names.getValue(it) }) }
            }
        }
        return json
    }

    /**
     * Names the definitions this schema refers to, one name for the definitions that describe the same values: starting from those of
     * the same name and shape (schema written without what its references refer to), it splits the definitions whose references refer
     * to different groups, until no group splits.
     */
    private fun nameDefinitions(): Map<Definition, String> {
        val definitions = linkedSetOf<Definition>()
        collectDefinitions(definitions)
        val shapes = mutableMapOf<Pair<String, String>, Int>()
        val referred = definitions.associateWith { mutableListOf<Definition>() }
        var groups = definitions.associateWith { definition ->
            val shape = StringBuilder().also { definition.schema.shape(it, referred.getValue(definition)) }.toString()
            shapes.getOrPut(Pair(definition.name, shape)) { shapes.size }
        }
        while (true) {
            val signatures = definitions.associateWith { definition ->
                listOf(groups.getValue(definition)) + referred.getValue(definition).map { groups.getValue(it) }
            }
            val split = mutableMapOf<List<Int>, Int>()
            val refined = definitions.associateWith { split.getOrPut(signatures.getValue(it)) { split.size } }
            if (split.size == groups.values.distinct().size) {
                break
            }
            groups = refined
        }
        val names = mutableMapOf<Int, String>()
        val counts = mutableMapOf<String, Int>()
        return definitions.associateWith { definition ->
            names.getOrPut(groups.getValue(definition)) {
                val count = counts.merge(definition.name, 1, Int::plus)!!
                if (count == 1) definition.name else "${definition.name}_$count"
            }
        }
    }

    /**
     * Appends to [builder] what [toJson] writes of this schema, except what its references refer to, which it adds to [referred].
     */
    private fun shape(builder: StringBuilder, referred: MutableList<Definition>) {
        val definition = definition
        if (definition != null) {
            referred.add(definition)
            builder.append('$')
            return
        }
        // Strings are written with their length, so that no string can end early.
        fun string(value: String?) {
            if (value == null) builder.append('-') else builder.append(value.length).append(':').append(value)
        }
        builder.append('{')
        string(type)
        string(description)
        values?.also { values -> builder.append('[').append(values.size); values.forEach { string(it) } } ?: builder.append('-')
        builder.append(properties.size)
        properties.forEach { (name, schema) ->
            string(name)
            schema.shape(builder, referred)
        }
        items?.also { it.shape(builder, referred) } ?: builder.append('-')
        builder.append(if (allowsArbitraryAttributes) '+' else '}')
    }

    private fun collectDefinitions(definitions: MutableSet<Definition>) {
        val definition = definition
        if (definition != null) {
            if (definitions.add(definition)) {
                definition.schema.collectDefinitions(definitions)
            }
            return
        }
        properties.values.forEach { it.collectDefinitions(definitions) }
        items?.collectDefinitions(definitions)
    }

    private fun toJson(name: (Definition) -> String): ObjectNode =
        with(ConversionObjectMapper.createObjectNode()) {
            definition?.also { return this.put("\$ref", "#/\$defs/${name(it)}") }
            type?.also { this.put("type", it) }
            description?.also { this.put("description", it) }
            values?.also { values -> this.putArray("enum").also { array -> values.forEach { array.add(it) } } }
            if (properties.isNotEmpty()) {
                with(this.putObject("properties")) {
                    properties.forEach { (property, schema) -> this.set<ObjectNode>(property, schema.toJson(name)) }
                }
            }
            items?.also { this.set<ObjectNode>("items", it.toJson(name)) }
            if (!allowsArbitraryAttributes) {
                this.put("additionalProperties", false)
            }
            this
        }
}
