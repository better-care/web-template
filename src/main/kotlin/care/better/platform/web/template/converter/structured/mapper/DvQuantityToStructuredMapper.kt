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
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ACCURACY
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ACCURACY_IS_PERCENT
import care.better.platform.web.template.converter.constant.WebTemplateConstants.MAGNITUDE
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UNIT
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UNIT_DISPLAY_NAME
import care.better.platform.web.template.converter.constant.WebTemplateConstants.UNIT_SYSTEM
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import org.openehr.rm.datatypes.DvQuantity

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [DvQuantifiedToStructuredMapper] that maps [DvQuantity] to STRUCTURED format.
 */
internal object DvQuantityToStructuredMapper : DvQuantifiedToStructuredMapper<DvQuantity>(DvQuantity::class.java) {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvQuantity): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            this.putIfNotNull("|$MAGNITUDE", rmObject.magnitude)
            this.putIfNotNull("|$UNIT", rmObject.units)
            this.putIfNotNull("|$UNIT_SYSTEM", rmObject.unitsSystem)
            this.putIfNotNull("|$UNIT_DISPLAY_NAME", rmObject.unitsDisplayName)
            this.putIfNotNull("|$ACCURACY", rmObject.accuracy)
            this.putIfNotNull("|$ACCURACY_IS_PERCENT", rmObject.accuracyIsPercent)
            map(webTemplateNode, valueConverter, rmObject, this)
            this
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvQuantity): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            this.putIfNotNull("|$MAGNITUDE", valueConverter.formatDouble(rmObject.magnitude))
            this.putIfNotNull("|$UNIT", rmObject.units)
            this.putIfNotNull("|$UNIT_SYSTEM", rmObject.unitsSystem)
            this.putIfNotNull("|$UNIT_DISPLAY_NAME", rmObject.unitsDisplayName)
            this.putIfNotNull("|$ACCURACY", rmObject.accuracy?.toString())
            this.putIfNotNull("|$ACCURACY_IS_PERCENT", rmObject.accuracyIsPercent?.toString())
            mapFormatted(webTemplateNode, valueConverter, rmObject, this)
            this
        }

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        StructuredSchema.obj()
            .property("|$MAGNITUDE")
            .property("|$UNIT")
            .property("|$UNIT_SYSTEM")
            .property("|$UNIT_DISPLAY_NAME")
            .property("|$ACCURACY")
            .property("|$ACCURACY_IS_PERCENT")
            .also { describe(webTemplateNode, state, it) }
}
