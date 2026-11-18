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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ASSIGNER
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ID
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ISSUER
import care.better.platform.web.template.converter.constant.WebTemplateConstants.TYPE
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.rm.datatypes.DvIdentifier

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [RmObjectToStructuredMapper] that maps [DvIdentifier] to STRUCTURED format.
 */
internal object DvIdentifierToStructuredMapper : RmObjectToStructuredMapper<DvIdentifier> {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvIdentifier): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapDvIdentifier(rmObject, this)
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvIdentifier): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapDvIdentifier(rmObject, this)
            this
        }

    private fun mapDvIdentifier(dvIdentifier: DvIdentifier, objectNode: ObjectNode) {
        objectNode.putIfNotNull("|$ID", dvIdentifier.id)
        objectNode.putIfNotNull("|$ISSUER", dvIdentifier.issuer)
        objectNode.putIfNotNull("|$ASSIGNER", dvIdentifier.assigner)
        objectNode.putIfNotNull("|$TYPE", dvIdentifier.type)
    }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        StructuredSchema.obj().property("|$ID").property("|$ISSUER").property("|$ASSIGNER").property("|$TYPE")
}
