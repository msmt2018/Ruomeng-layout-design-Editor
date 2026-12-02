// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.util.xml;

import android.graphics.drawable.Drawable;
import com.intellij.openapi.util.NlsSafe;
import org.jetbrains.annotations.Nls;
import org.jetbrains.annotations.Nullable;

/**
 * Android presentation contract for a DOM element.
 *
 * @see DomElement#getPresentation()
 * @see ElementPresentationTemplate
 */
public abstract class ElementPresentation {
  public abstract @Nullable @NlsSafe String getElementName();

  public abstract @NlsSafe String getTypeName();

  /**
   * Returns an Android drawable. The upstream IntelliJ implementation uses
   * {@code javax.swing.Icon}, which is not available on Android.
   */
  public abstract @Nullable Drawable getIcon();

  public @Nls @Nullable String getDocumentation() { return null;}
}
