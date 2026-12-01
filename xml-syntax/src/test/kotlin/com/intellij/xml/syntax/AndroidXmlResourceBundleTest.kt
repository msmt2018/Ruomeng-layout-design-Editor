package com.intellij.xml.syntax

import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidXmlResourceBundleTest {
  @Test
  fun formatsParserMessages() {
    assertEquals(
      "Element LinearLayout is not closed",
      XmlSyntaxBundle.message("xml.parsing.named.element.is.not.closed", "LinearLayout"),
    )
  }

  @Test
  fun unknownMessageKeyIsPreserved() {
    assertEquals("xml.parsing.unknown.key", XmlSyntaxBundle.message("xml.parsing.unknown.key"))
  }
}
