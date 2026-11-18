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

import care.better.platform.utils.JodaConversionUtils
import care.better.platform.web.template.builder.model.WebTemplateNode
import care.better.platform.web.template.builder.model.input.WebTemplateDurationField
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ACCURACY
import care.better.platform.web.template.converter.constant.WebTemplateConstants.ACCURACY_IS_PERCENT
import care.better.platform.web.template.converter.constant.WebTemplateConstants.VALUE
import care.better.platform.web.template.converter.mapper.ConversionObjectMapper
import care.better.platform.web.template.converter.mapper.putIfNotNull
import care.better.platform.web.template.converter.mapper.resolve
import care.better.platform.web.template.converter.structured.SchemaBuildingState
import care.better.platform.web.template.converter.structured.StructuredSchema
import care.better.platform.web.template.converter.value.ValueConverter
import com.fasterxml.jackson.databind.JsonNode
import org.joda.time.Period
import org.openehr.rm.datatypes.DvDuration

/**
 * @author Primoz Delopst
 * @since 3.1.0
 *
 * Singleton instance of [DvQuantifiedToStructuredMapper] that maps [DvDuration] to STRUCTURED format.
 */
internal object DvDurationToStructuredMapper : DvQuantifiedToStructuredMapper<DvDuration>(DvDuration::class.java) {
    override fun map(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvDuration): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            this.putIfNotNull("", JodaConversionUtils.toPeriod(rmObject).toString())
            this.putIfNotNull("|$ACCURACY", rmObject.accuracy)
            this.putIfNotNull("|$ACCURACY_IS_PERCENT", rmObject.accuracyIsPercent)
            map(webTemplateNode, valueConverter, rmObject, this)
            this.resolve()
        }

    override fun mapFormatted(webTemplateNode: WebTemplateNode, valueConverter: ValueConverter, rmObject: DvDuration): JsonNode =
        with(ConversionObjectMapper.createObjectNode()) {
            val period: Period = JodaConversionUtils.toPeriod(rmObject)

            WebTemplateDurationField.values().forEach {
                val key = it.name.lowercase()
                val value = period[it.durationFieldType]
                if (value > 0) {
                    this.putIfNotNull("|$key", value.toString())
                }
            }
            rmObject.accuracy?.also { this.putIfNotNull("|$ACCURACY", it.toString()) }
            rmObject.accuracyIsPercent?.also { this.putIfNotNull("|$ACCURACY_IS_PERCENT", it.toString()) }
            mapFormatted(webTemplateNode, valueConverter, rmObject, this)
            this.resolve()
        }

    override fun supportsValueNode(): Boolean = true

    override fun defaultValueNodeAttribute(): String = "|$VALUE"

    override fun describe(webTemplateNode: WebTemplateNode, state: SchemaBuildingState): StructuredSchema =
        WebTemplateDurationField.values()
            .fold(StructuredSchema.value().property("").property("|$ACCURACY").property("|$ACCURACY_IS_PERCENT")) { schema, field ->
                schema.property("|${field.name.lowercase()}")
            }
            .also { describe(webTemplateNode, state, it) }
}
