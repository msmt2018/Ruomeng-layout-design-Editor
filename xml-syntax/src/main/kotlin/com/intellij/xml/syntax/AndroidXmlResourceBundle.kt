package com.intellij.xml.syntax

import java.text.MessageFormat
import java.util.Locale

/**
 * Android-runtime replacement for the IntelliJ syntax i18n ResourceBundle.
 *
 * The XML syntax parser only needs deterministic message lookup and parameter
 * formatting. Keeping this adapter local avoids pulling the IntelliJ platform
 * localization service into the Android runtime.
 */
internal class AndroidXmlResourceBundle(
  private val defaultMapping: Map<String, String>,
) {
  fun message(key: String, vararg params: Any): String {
    val pattern = defaultMapping[key] ?: key
    if (params.isEmpty()) return pattern
    return MessageFormat(pattern, Locale.getDefault()).format(params)
  }

  fun messagePointer(key: String, vararg params: Any): () -> String = {
    message(key, *params)
  }
}
