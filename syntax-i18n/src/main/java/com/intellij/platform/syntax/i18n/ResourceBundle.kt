// Copyright 2000-2026 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.platform.syntax.i18n

import org.jetbrains.annotations.Nls

interface ResourceBundle {
    fun message(key: String, vararg params: Any): @Nls String

    fun messagePointer(key: String, vararg params: Any): () -> @Nls String
}

/**
 * Android implementation of the syntax ResourceBundle factory.
 *
 * The IntelliJ desktop DynamicBundle service is not available in an Android process.
 * XML syntax bundles already provide generated default mappings, so resolve messages
 * from that complete mapping instead of reflecting into desktop IDE services.
 */
@Suppress("unused")
fun ResourceBundle(
    bundleClass: String,
    pathToBundle: String,
    self: Any,
    defaultMapping: Map<String, String>,
): ResourceBundle = BaseResourceBundle(defaultMapping)
