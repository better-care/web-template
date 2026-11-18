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

package care.better.platform.web.template.converter.structured

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class StructuredSchemaTest {
    @Test
    fun mergeLeavesMergedPropertiesAsTheyAre() {
        val merged = StructuredSchema.obj().property("x", StructuredSchema.obj().property("|a"))
        val other = StructuredSchema.obj().property("y", StructuredSchema.obj().property("|b"))

        merged.merge(other).merge(StructuredSchema.obj().property("y", StructuredSchema.obj().property("|c")))

        assertThat(merged.properties.getValue("y").properties.keys).containsExactly("|b", "|c")
        assertThat(other.properties.getValue("y").properties.keys).containsExactly("|b")
    }

    @Test
    fun mergeLeavesMergedItemsAsTheyAre() {
        val merged = StructuredSchema.value()
        val other = StructuredSchema.array(StructuredSchema.obj().property("|b"))

        merged.merge(other).merge(StructuredSchema.array(StructuredSchema.obj().property("|c")))

        assertThat(merged.items!!.properties.keys).containsExactly("|b", "|c")
        assertThat(other.items!!.properties.keys).containsExactly("|b")
    }
}
