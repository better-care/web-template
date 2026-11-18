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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.LOWER
import care.better.platform.web.template.converter.constant.WebTemplateConstants.LOWER_INCLUDED
import care.better.platform.web.template.converter.constant.WebTemplateConstants.LOWER_UNBOUNDED
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UPPER
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UPPER_INCLUDED
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UPPER_UNBOUNDED
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putSingletonAsArray
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.rm.datatypes.DvInterval
import org.openehr.rm.datatypes.DvOrdered

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [RmObjectToStructuredMapper] that maps [DvInterval] for a normal range to STRUCTURED format.
 */
internal object NormalRangeToStructuredMapper : RmObjectToStructuredMapper<DvInterval> {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvInterval): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            map(webTemplateNode, valueConverter, rmObject, this)
            this
        }

    fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvInterval, objectNode: ObjectNode) {
        rmObject.lower?.also {
            objectNode.putSingletonAsArray(LOWER) { RmObjectToStructuredMapperDelegator.delegate(webTemplateNode, valueConverter, it) }
        }
        rmObject.upper?.also {
            objectNode.putSingletonAsArray(UPPER) { RmObjectToStructuredMapperDelegator.delegate(webTemplateNode, valueConverter, it) }
        }
        if (rmObject.lowerUnbounded) objectNode.put("|$LOWER_UNBOUNDED", true)
        if (rmObject.upperUnbounded) objectNode.put("|$UPPER_UNBOUNDED", true)
        if (rmObject.lowerIncluded == false) objectNode.put("|$LOWER_INCLUDED", false)
        if (rmObject.upperIncluded == false) objectNode.put("|$UPPER_INCLUDED", false)
    }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvInterval): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapFormatted(webTemplateNode, valueConverter, rmObject, this)
            this
        }

    fun mapFormatted(
        webTemplateNode: WebTemplateNode,
        valueConverter: ValueConverter,
        rmObject: DvInterval,
        objectNode: ObjectNode
    ) {
        rmObject.lower?.also {
            objectNode.putSingletonAsArray(LOWER) { RmObjectToStructuredMapperDelegator.delegateFormatted(webTemplateNode, valueConverter, it) }
        }
        rmObject.upper?.also {
            objectNode.putSingletonAsArray(UPPER) { RmObjectToStructuredMapperDelegator.delegateFormatted(webTemplateNode, valueConverter, it) }
        }
        if (rmObject.lowerUnbounded) objectNode.put("|$LOWER_UNBOUNDED", true.toString())
        if (rmObject.upperUnbounded) objectNode.put("|$UPPER_UNBOUNDED", true.toString())
        if (rmObject.lowerIncluded == false) objectNode.put("|$LOWER_INCLUDED", false.toString())
        if (rmObject.upperIncluded == false) objectNode.put("|$UPPER_INCLUDED", false.toString())
    }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        describe(webTemplateNode, state, DvOrdered::class.java, StructuredSchema.obj())

    /**
     * Adds what [map] and [mapFormatted] write for the limits of a range of a value of [rmClass] to [schema]: values of [rmClass].
     *
     * @param webTemplateNode [WebTemplateNode]
     * @param state [SchemaBuildingState]
     * @param rmClass RM class of the value the range is of
     * @param schema [StructuredSchema]
     * @return [schema]
     */
    fun describe(
        webTemplateNode: WebTemplateNode,
        state: SchemaBuildingState,
        rmClass: Class<out DvOrdered>,
        schema: StructuredSchema
    ): StructuredSchema =
        schema
            .arrayProperty(LOWER, RmObjectToStructuredMapperDelegator.describe(webTemplateNode, state, rmClass))
            .arrayProperty(UPPER, RmObjectToStructuredMapperDelegator.describe(webTemplateNode, state, rmClass))
            .property("|$LOWER_UNBOUNDED")
            .property("|$UPPER_UNBOUNDED")
            .property("|$LOWER_INCLUDED")
            .property("|$UPPER_INCLUDED")
}
