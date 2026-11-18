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
import com.fasterxml.jackson.databind.JsonNode
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StructuredJsonSchemaTest : AbstractWebTemplateTest() {
    private val temperature = "/properties/vitals/properties/vitals/items/properties/body_temperature/items/properties/any_event/items/properties/temperature"
    private val symptoms = "/properties/vitals/properties/vitals/items/properties/body_temperature/items/properties/any_event/items/properties/symptoms"

    @Test
    fun compositionIsDescribedUnderTheTemplateRoot() {
        val schema = vitals().getStructuredJsonSchema()

        assertThat(schema.path("properties").fieldNames().asSequence().toList()).containsExactly("vitals", "ctx")
        assertThat(schema.at("$temperature/type").asText()).isEqualTo("array")
        assertThat(schema.at("$temperature/description").asText()).isEqualTo("Temperature (DV_QUANTITY)")
        assertThat(schema.at("$temperature/items/properties").fieldNames().asSequence().toList())
            .contains("|magnitude", "|unit", "|normal_status", "_normal_range", "_uid", "_null_flavour")
    }

    @Test
    fun objectsListEveryKey() {
        val schema = vitals().getStructuredJsonSchema()

        assertThat(closed(schema)).isTrue
        assertThat(closed(schema.at("/properties/vitals"))).isTrue
        assertThat(closed(schema.at("$temperature/items"))).isTrue
        assertThat(closed(schema.at("$temperature/items/properties/|magnitude"))).isTrue
        assertThat(closed(schema.at("/properties/ctx/properties/generic_fields"))).isFalse
    }

    @Test
    fun rmAttributeValuesAreDescribedByDefinitions() {
        val schema = vitals().getStructuredJsonSchema()
        val feederAudit = schema.at("/properties/vitals/properties/_feeder_audit/items")

        assertThat(feederAudit.path("\$ref").asText()).isEqualTo("#/\$defs/feeder_audit")
        val definition = resolve(schema, feederAudit)
        assertThat(closed(definition)).isTrue
        assertThat(definition.path("properties").fieldNames().asSequence().toList()).contains("feeder_system_audit", "originating_system_item_id")
        assertThat(closed(definition.at("/properties/feeder_system_audit/items"))).isTrue
    }

    @Test
    fun sameRmAttributeValuesShareTheirDefinition() {
        val schema = vitals().getStructuredJsonSchema()

        assertThat(schema.at("$symptoms/items/properties/_uid/items/\$ref").asText())
            .isEqualTo(schema.at("$temperature/items/properties/_uid/items/\$ref").asText())
    }

    @Test
    fun rmAttributeValuesDoNotDependOnTheirNode() {
        val schema = vitals().getStructuredJsonSchema()
        val definitions = schema.path("\$defs").fieldNames().asSequence().toList()

        assertThat(definitions.filter { it.startsWith("feeder_audit") }).containsExactly("feeder_audit")
        assertThat(definitions.filter { it.startsWith("null_flavour") }).containsExactly("null_flavour")
        val time = schema.at("/\$defs/feeder_audit/properties/feeder_system_audit/items/properties/|time")
        val limit = resolve(schema, time.at("/properties/_normal_range/items")).at("/properties/lower/items/properties")
        assertThat(limit.fieldNames().asSequence().toList()).doesNotContain("|magnitude").contains("")
    }

    @Test
    fun rangeLimitsAreOfTheirValueType() {
        val schema = vitals().getStructuredJsonSchema()
        val normalRange = resolve(schema, schema.at("$temperature/items/properties/_normal_range/items"))

        assertThat(normalRange.at("/properties/lower/items/properties").fieldNames().asSequence().toList()).contains("|magnitude", "|unit")
        assertThat(normalRange.at("/properties/lower/items/properties/_normal_range/items/\$ref").asText())
            .isEqualTo(schema.at("$temperature/items/properties/_normal_range/items/\$ref").asText())
    }

    @Test
    fun valueContainingItselfRefersToItsDefinition() {
        val schema = vitals().getStructuredJsonSchema()
        val mapping = schema.at("$symptoms/items/properties/_mapping/items")

        assertThat(mapping.path("\$ref").asText()).isEqualTo("#/\$defs/mapping")
        assertThat(resolve(schema, mapping).at("/properties/purpose/items/properties/_mapping/items/\$ref").asText()).isEqualTo("#/\$defs/mapping")
    }

    @Test
    fun codedValuesListTheirCodes() {
        val code = vitals().getStructuredJsonSchema().at("$symptoms/items/properties/|code")

        assertThat(code.path("enum").map { it.asText() }).contains("at0.64")
        assertThat(code.path("description").asText()).contains("at0.64 = Chills / rigor / shivering")
    }

    @Test
    fun subTreeIsDescribedUnderItsNode() {
        val webTemplate = WebTemplateBuilder.buildNonNull(
            getTemplate("/compatibility/templates/OPENeP - Medication Administration.xml"),
            WebTemplateBuilderContext("en"))

        val schema = webTemplate.getStructuredJsonSchema(FromRawConversion.createForAqlPath("/content[openEHR-EHR-ACTION.medication.v1]"))

        assertThat(schema.path("properties").fieldNames().asSequence().toList()).containsExactly("medication_management")
        assertThat(schema.at("/properties/medication_management/properties").fieldNames().asSequence().toList())
            .contains("ism_transition", "time", "_instruction_details", "_work_flow_id", "subject")
        assertThat(resolve(schema, schema.at("/properties/medication_management/properties/_instruction_details/items")).path("properties").fieldNames().asSequence().toList())
            .containsExactly("|composition_uid", "|path", "|activity_id")
    }

    @Test
    fun subTreeByWebTemplatePathIsTheSameAsByAqlPath() {
        val webTemplate = vitals()
        val node = webTemplate.findWebTemplateNode("vitals/vitals/body_temperature")

        assertThat(webTemplate.getStructuredJsonSchema(FromRawConversion.createForWebTemplatePath("vitals/vitals/body_temperature")))
            .isEqualTo(webTemplate.getStructuredJsonSchema(FromRawConversion.createForAqlPath(node.path)))
    }

    private fun vitals(): WebTemplate = WebTemplateBuilder.buildNonNull(getTemplate("/convert/templates/Demo Vitals.opt"), WebTemplateBuilderContext("en"))

    private fun resolve(root: JsonNode, schema: JsonNode): JsonNode = root.at(schema.path("\$ref").asText().removePrefix("#"))

    private fun closed(schema: JsonNode): Boolean = schema.path("additionalProperties").let { it.isBoolean && !it.booleanValue() }
}
