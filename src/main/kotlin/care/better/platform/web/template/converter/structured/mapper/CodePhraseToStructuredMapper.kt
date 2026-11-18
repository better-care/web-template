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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.CODE
import care.better.platform.web.template.converter.constant.WebTemplateConstants.PREFERRED_TERM
import care.better.platform.web.template.converter.constant.WebTemplateConstants.TERMINOLOGY
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.node.ObjectNode
import org.openehr.rm.datatypes.CodePhrase

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [RmObjectToStructuredMapper] that maps [CodePhrase] to STRUCTURED format.
 */
internal object CodePhraseToStructuredMapper : RmObjectToStructuredMapper<CodePhrase> {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: CodePhrase): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            mapCodePhrase(rmObject, this)
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: CodePhrase): JsonNode =
        map(webTemplateNode, valueConverter, rmObject)

    private fun mapCodePhrase(codePhrase: CodePhrase, objectNode: ObjectNode) {
        objectNode.putIfNotNull("|$CODE", codePhrase.codeString)
        objectNode.putIfNotNull("|$TERMINOLOGY", codePhrase.terminologyId?.value)
        objectNode.putIfNotNull("|$PREFERRED_TERM", codePhrase.preferredTerm)
    }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        StructuredSchema.obj().property("|$CODE").property("|$TERMINOLOGY").property("|$PREFERRED_TERM")
}
