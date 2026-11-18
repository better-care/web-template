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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ACTIVITY_ID
import care.better.platform.web.template.converter.constant.WebTemplateConstants.COMPOSITION_UID
import care.better.platform.web.template.converter.constant.WebTemplateConstants.INSTRUCTION_DETAILS
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ISM_TRANSITION
import care.better.platform.web.template.converter.constant.WebTemplateConstants.PATH
import care.better.platform.web.template.converter.constant.WebTemplateConstants.TIME
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.mapper.putSingletonAsArray
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.rm.composition.Action

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [EntryToStructuredMapper] that maps [Action] to STRUCTURED format.
 */
internal object ActionToStructuredMapper : CareEntryToStructuredMapper<Action>() {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: Action): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            map(webTemplateNode, valueConverter, rmObject, this)
            rmObject.time?.also {
                this.putSingletonAsArray(TIME) { DvDateTimeToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            }
            rmObject.ismTransition?.also {
                this.putSingletonAsArray(ISM_TRANSITION) { IsmTransitionToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            }
            mapAction(rmObject, this)
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: Action): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapFormatted(webTemplateNode, valueConverter, rmObject, this)
            rmObject.time?.also {
                this.putSingletonAsArray(TIME) { DvDateTimeToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it) }
            }
            rmObject.ismTransition?.also {
                this.putSingletonAsArray(ISM_TRANSITION) { IsmTransitionToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it) }
            }
            mapAction(rmObject, this)
            this
        }

    private fun mapAction(action: Action, objectNode: ObjectNode) {
        objectNode.putSingletonAsArray("_$INSTRUCTION_DETAILS") {
            action.instructionDetails?.also { details ->
                val actionObjectNode = ConversionObjectMapper.createObjectNode()

                details.instructionId?.also {
                    actionObjectNode.putIfNotNull("|$COMPOSITION_UID", it.id?.value)
                    actionObjectNode.putIfNotNull("|$PATH", it.path)
                }
                actionObjectNode.putIfNotNull("|$ACTIVITY_ID", details.activityId)
                return@putSingletonAsArray actionObjectNode
            }
            return@putSingletonAsArray null
        }
    }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState, schema: StructuredSchema): StructuredSchema =
        super.describe(webTemplateNode, state, schema)
            .arrayProperty(TIME, DvDateTimeToStructuredMapper.describe(webTemplateNode, state))
            .arrayProperty(ISM_TRANSITION, IsmTransitionToStructuredMapper.describe(webTemplateNode, state))
            .arrayProperty(
                "_$INSTRUCTION_DETAILS",
                StructuredSchema.obj("Instruction details").property("|$COMPOSITION_UID").property("|$PATH").property("|$ACTIVITY_ID"))
}
