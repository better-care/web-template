/* Copyright 2021 Better Ltd (www.better.care)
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

package care.better.platform.web.template.converter.structured.mapper

import care.better.platform.web.template.builder.model.WebTemplateNode
import care.better.platform.web.template.converter.constant.WebTemplateConstants.EXPIRY_TIME
import care.better.platform.web.template.converter.constant.WebTemplateConstants.NARRATIVE
import care.better.platform.web.template.converter.constant.WebTemplateConstants.WF_DEFINITION
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putSingletonAsArray
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import org.openehr.rm.composition.Instruction

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [EntryToStructuredMapper] that maps [Instruction] to STRUCTURED format.
 */
internal object InstructionToStructuredMapper : CareEntryToStructuredMapper<Instruction>() {

    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: Instruction): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            map(webTemplateNode, valueConverter, rmObject, this)
            rmObject.narrative?.also {
                this.putSingletonAsArray(NARRATIVE) { DvTextToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            }
            rmObject.expiryTime?.also {
                this.putSingletonAsArray(EXPIRY_TIME) { DvDateTimeToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            }
            rmObject.wfDefinition?.also {
                this.putSingletonAsArray("_$WF_DEFINITION") { DvParsableToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            }
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: Instruction): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapFormatted(webTemplateNode, valueConverter, rmObject, this)
            rmObject.narrative?.also {
                this.putSingletonAsArray(NARRATIVE) { DvTextToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it) }
            }
            rmObject.expiryTime?.also {
                this.putSingletonAsArray(EXPIRY_TIME) { DvDateTimeToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it) }
            }
            rmObject.wfDefinition?.also {
                this.putSingletonAsArray("_$WF_DEFINITION") { DvParsableToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it) }
            }
            this
        }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState, schema: StructuredSchema): StructuredSchema =
        super.describe(webTemplateNode, state, schema)
            .arrayProperty(NARRATIVE, DvTextToStructuredMapper.describe(webTemplateNode, state))
            .arrayProperty(EXPIRY_TIME, DvDateTimeToStructuredMapper.describe(webTemplateNode, state))
            .arrayProperty("_$WF_DEFINITION", DvParsableToStructuredMapper.describe(webTemplateNode, state))
}
