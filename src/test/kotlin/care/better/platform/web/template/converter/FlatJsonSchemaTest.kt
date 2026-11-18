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

class FlatJsonSchemaTest : AbstractWebTemplateTest() {

    @Test
    fun compositionIsDescribedByPathPatterns() {
        val schema = vitals().getFlatJsonSchema()

        assertThat(schema.path("additionalProperties").booleanValue()).isFalse
        assertThat(describing(schema, "vitals/vitals:0/body_temperature:0/any_event:0/temperature|magnitude")?.path("description")?.asText())
            .isEqualTo("Temperature (DV_QUANTITY)")
        assertThat(describing(schema, "vitals/vitals/body_temperature/any_event/temperature|unit")).isNotNull
        assertThat(describing(schema, "vitals/vitals:0/body_temperature:0/any_event:0/temperature|magnitud")).isNull()
        assertThat(describing(schema, "vitals:0/vitals:0/body_temperature:0/any_event:0/temperature|magnitude")).isNull()
    }

    @Test
    fun rmAttributesAreDescribed() {
        val schema = vitals().getFlatJsonSchema()

        assertThat(describing(schema, "vitals/vitals:0/body_temperature:0/any_event:0/temperature/_normal_range/lower|magnitude")).isNotNull
        assertThat(describing(schema, "vitals/_feeder_audit/originating_system_item_id:0|id")).isNotNull
        assertThat(describing(schema, "vitals/vitals:0/body_temperature:0/_uid")).isNotNull
        assertThat(describing(schema, "vitals/_link:0|meaning")).isNotNull
        assertThat(describing(schema, "vitals/_link:0|meaning/anything")).isNull()
    }

    @Test
    fun codedValuesListTheirCodes() {
        val code = describing(vitals().getFlatJsonSchema(), "vitals/vitals:0/body_temperature:0/any_event:0/symptoms:0|code")

        assertThat(code?.path("enum")?.map { it.asText() }).contains("at0.64")
        assertThat(code?.path("description")?.asText()).contains("at0.64 = Chills / rigor / shivering")
    }

    @Test
    fun genericFieldsAreOpen() {
        val schema = vitals().getFlatJsonSchema()

        assertThat(describing(schema, "ctx/generic_fields/anything:0|at_all")).isNotNull
        assertThat(describing(schema, "ctx/language")).isNull()
    }

    @Test
    fun subTreeIsDescribedUnderItsNode() {
        val webTemplate = WebTemplateBuilder.buildNonNull(
            getTemplate("/compatibility/templates/OPENeP - Medication Administration.xml"),
            WebTemplateBuilderContext("en"))

        val schema = webTemplate.getFlatJsonSchema(FromRawConversion.createForAqlPath("/content[openEHR-EHR-ACTION.medication.v1]"))

        assertThat(describing(schema, "medication_management/ism_transition/current_state|code")).isNotNull
        assertThat(describing(schema, "medication_management/_instruction_details|path")).isNotNull
        assertThat(describing(schema, "medication_management/time")).isNotNull
        assertThat(schema.path("patternProperties").fieldNames().asSequence().all { it.startsWith("^medication_management") }).isTrue
    }

    private fun vitals(): WebTemplate = WebTemplateBuilder.buildNonNull(getTemplate("/convert/templates/Demo Vitals.opt"), WebTemplateBuilderContext("en"))

    private fun describing(schema: JsonNode, path: String): JsonNode? =
        schema.path("patternProperties").fields().asSequence().firstOrNull { Regex(it.key).containsMatchIn(path) }?.value
}
