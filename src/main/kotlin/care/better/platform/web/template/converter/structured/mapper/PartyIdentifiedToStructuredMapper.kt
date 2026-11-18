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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ID
import care.better.platform.web.template.converter.constant.WebTemplateConstants.IDENTIFIER
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ID_NAMESPACE
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ID_SCHEME
import care.better.platform.web.template.converter.constant.WebTemplateConstants.NAME
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putCollectionAsArray
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.base.basetypes.GenericId
import org.openehr.base.basetypes.ObjectRef
import org.openehr.rm.common.PartyIdentified

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [RmObjectToStructuredMapper] that maps [PartyIdentified] to STRUCTURED format.
 */
internal object PartyIdentifiedToStructuredMapper : RmObjectToStructuredMapper<PartyIdentified> {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: PartyIdentified): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            rmObject.externalRef?.also { mapPartyRef(it, this) }
            this.putIfNotNull("|$NAME", rmObject.name)

            this.putCollectionAsArray("_$IDENTIFIER", rmObject.identifiers) { DvIdentifierToStructuredMapper.map(webTemplateNode, valueConverter, it) }
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: PartyIdentified): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            rmObject.externalRef?.also { mapPartyRef(it, this) }
            this.putIfNotNull("|$NAME", rmObject.name)

            this.putCollectionAsArray("_$IDENTIFIER", rmObject.identifiers) { DvIdentifierToStructuredMapper.mapFormatted(
                webTemplateNode,
                valueConverter,
                it
            ) }
            this
        }

    private fun mapPartyRef(objectRef: ObjectRef, objectNode: ObjectNode) {
        objectRef.id?.also {
            objectNode.putIfNotNull("|$ID", it.value)
            if (it is GenericId) {
                objectNode.putIfNotNull("|$ID_SCHEME", it.scheme)
            }
        }
        objectNode.putIfNotNull("|$ID_NAMESPACE", objectRef.namespace)
    }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        StructuredSchema.obj()
            .property("|$ID")
            .property("|$ID_SCHEME")
            .property("|$ID_NAMESPACE")
            .property("|$NAME")
            .arrayProperty("_$IDENTIFIER", DvIdentifierToStructuredMapper.describe(webTemplateNode, state))
}
