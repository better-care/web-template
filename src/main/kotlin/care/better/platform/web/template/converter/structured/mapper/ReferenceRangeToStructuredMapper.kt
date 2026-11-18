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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.MEANING
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putSingletonAsArray
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import org.openehr.rm.datatypes.DvOrdered
import org.openehr.rm.datatypes.DvText
import org.openehr.rm.datatypes.ReferenceRange

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [RmObjectToStructuredMapper] that maps [ReferenceRange] to STRUCTURED format.
 */
internal object ReferenceRangeToStructuredMapper : RmObjectToStructuredMapper<ReferenceRange> {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: ReferenceRange): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            rmObject.meaning?.also {
                this.putSingletonAsArray(MEANING) { RmObjectToStructuredMapperDelegator.delegate(webTemplateNode, valueConverter, it) }
            }
            rmObject.range?.also { NormalRangeToStructuredMapper.map(webTemplateNode, valueConverter, it, this) }
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: ReferenceRange): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            rmObject.meaning?.also {
                this.putSingletonAsArray(MEANING) { RmObjectToStructuredMapperDelegator.delegateFormatted(webTemplateNode, valueConverter, it) }
            }
            rmObject.range?.also { NormalRangeToStructuredMapper.mapFormatted(webTemplateNode, valueConverter, it, this) }
            this
        }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        describe(webTemplateNode, state, DvOrdered::class.java)

    /**
     * Describes what [map] and [mapFormatted] write for a reference range of a value of [rmClass].
     *
     * @param webTemplateNode [WebTemplateNode]
     * @param state [SchemaBuildingState]
     * @param rmClass RM class of the value the range is of
     * @return [StructuredSchema]
     */
    fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState, rmClass: Class<out DvOrdered>): StructuredSchema =
        StructuredSchema.obj()
            .arrayProperty(MEANING, RmObjectToStructuredMapperDelegator.describe(webTemplateNode, state, DvText::class.java))
            .also { NormalRangeToStructuredMapper.describe(webTemplateNode, state, rmClass, it) }
}
