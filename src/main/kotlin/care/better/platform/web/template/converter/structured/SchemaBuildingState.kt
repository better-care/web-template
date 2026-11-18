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

/**
 * @author Matija Polajnar
 * @since 4.3.8
 *
 * State of building the schema of an RM object in STRUCTURED format: the definitions described, so that a value is described once
 * however often it is nested, and a value that contains itself refers to its own definition.
 */
internal class SchemaBuildingState {
    private val definitions: MutableMap<Any, StructuredSchema.Definition> = mutableMapOf()

    /**
     * Creates a reference to the definition [name] described by [describe], which runs once per [key]: the value for the same [key] is
     * described by a reference to that definition, even while [describe] runs (a term mapping's purpose has term mappings, a range's
     * limits have ranges). The value must thus be the same wherever it is nested, whatever node it is described for.
     *
     * @param name Name of the definition
     * @param key Key of the value described, which determines it
     * @param describe Function that describes the value
     * @return [StructuredSchema]
     */
    fun definition(name: String, key: Any = name, describe: () -> StructuredSchema): StructuredSchema {
        definitions[key]?.also { return StructuredSchema.reference(it) }
        val definition = StructuredSchema.Definition(name)
        definitions[key] = definition
        definition.schema = describe()
        return StructuredSchema.reference(definition)
    }
}
