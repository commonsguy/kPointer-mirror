/*
 Copyright 2026 Mark L. Murphy

 Licensed under the Apache License, Version 2.0 (the "License");
 you may not use this file except in compliance with the License.
 You may obtain a copy of the License at

     http://www.apache.org/licenses/LICENSE-2.0

 Unless required by applicable law or agreed to in writing, software
 distributed under the License is distributed on an "AS IS" BASIS,
 WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 See the License for the specific language governing permissions and
 limitations under the License.
*/

@file:Suppress("LibraryEntitiesShouldNotBePublic")

package com.commonsware.kpointer.yamlkt

import com.commonsware.kpointer.adapter.KpaListMutationScope
import com.commonsware.kpointer.adapter.KpaStructMutationScope
import com.commonsware.kpointer.adapter.mutate
import net.mamoe.yamlkt.YamlList
import net.mamoe.yamlkt.YamlMap

/**
 * Applies pointer-based mutations to this [YamlMap] within [block], returning a new [YamlMap].
 *
 * The original is unchanged; the result is a freshly constructed [YamlMap] that reflects every assignment and removal
 * performed inside the DSL block. Entries of the original whose keys are not [net.mamoe.yamlkt.YamlLiteral] are not
 * visible through the mutation scope and **are not present in the result**. See [KpaStructMutationScope] for the
 * available `to` and `remove` operations.
 *
 * @param block A lambda with [KpaStructMutationScope] as receiver.
 * @return A new [YamlMap] with the mutations applied.
 */
public fun YamlMap.mutate(block: KpaStructMutationScope.() -> Unit): YamlMap =
  (asKpaStruct().mutate(block).toYamlElement()) as YamlMap

/**
 * Applies pointer-based mutations to this [YamlList] within [block], returning a new [YamlList].
 *
 * The original is unchanged; the result is a freshly constructed [YamlList] that reflects every assignment and removal
 * performed inside the DSL block. See [KpaListMutationScope] for the available `to` and `remove` operations.
 *
 * @param block A lambda with [KpaListMutationScope] as receiver.
 * @return A new [YamlList] with the mutations applied.
 */
public fun YamlList.mutate(block: KpaListMutationScope.() -> Unit): YamlList =
  (asKpaList().mutate(block).toYamlElement()) as YamlList
