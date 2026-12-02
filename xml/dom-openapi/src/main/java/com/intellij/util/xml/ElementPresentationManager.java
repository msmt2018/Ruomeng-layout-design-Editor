// Copyright 2000-2024 JetBrains s.r.o. and contributors. Use of this source code is governed by the Apache 2.0 license.
package com.intellij.util.xml;

import android.graphics.drawable.Drawable;
import com.intellij.ide.TypePresentationService;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.util.Comparing;
import com.intellij.openapi.util.NlsSafe;
import com.intellij.openapi.util.text.StringUtil;
import com.intellij.psi.PsiElement;
import com.intellij.util.Function;
import com.intellij.util.NullableFunction;
import com.intellij.util.ReflectionUtil;
import com.intellij.util.containers.CollectionFactory;
import com.intellij.util.containers.ConcurrentFactoryMap;
import com.intellij.util.containers.ContainerUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentMap;

public abstract class ElementPresentationManager {
  private static final ConcurrentMap<Class<?>, Optional<Method>> ourNameValueMethods = ConcurrentFactoryMap.create(key -> ReflectionUtil
      .getClassPublicMethods(key)
      .stream()
      .filter(method -> JavaMethod.getMethod(key, method).getAnnotation(NameValue.class) != null)
      .findFirst(), CollectionFactory::createConcurrentWeakKeySoftValueMap);

  private static final Function<Object, String> DEFAULT_NAMER = element -> getElementName(element);

  public static ElementPresentationManager getInstance() {
    return ApplicationManager.getApplication().getService(ElementPresentationManager.class);
  }

  public <T> Object @NotNull [] createVariants(Collection<T> elements) {
    return createVariants(elements, DEFAULT_NAMER);
  }

  public <T> Object @NotNull [] createVariants(Collection<T> elements, int iconFlags) {
    return createVariants(elements, DEFAULT_NAMER, iconFlags);
  }

  public <T> Object @NotNull [] createVariants(Collection<? extends T> elements, Function<? super T, String> namer) {
    return createVariants(elements, namer, 0);
  }

  /**
   * @deprecated use {@link com.intellij.codeInsight.lookup.LookupElementBuilder}
   */
  @Deprecated
  public abstract Object createVariant(final Object variant, final String name, final PsiElement psiElement);

  public abstract <T> Object @NotNull [] createVariants(Collection<? extends T> elements, Function<? super T, String> namer, int iconFlags);


  public static <T>NullableFunction<T, String> NAMER() {
    return o -> getElementName(o);
  }

  public static final NullableFunction<Object, String> NAMER = o -> getElementName(o);
  public static <T> NullableFunction<T, String> namer() {
    //noinspection unchecked
    return (NullableFunction<T, String>)NAMER;
  }

  public static @Nullable String getElementName(@NotNull Object element) {
    Object o = invokeNameValueMethod(element);
    if (o == null || o instanceof String) return (String)o;
    if (o instanceof GenericValue gv) {
      final String s = gv.getStringValue();
      if (s == null) {
        final Object value = gv.getValue();
        if (value != null) {
          return String.valueOf(value);
        }
      }
      return s;
    }
    return null;
  }


  public static @Nullable Object invokeNameValueMethod(final @NotNull Object element) {
    return ourNameValueMethods.get(element.getClass()).map(method -> DomReflectionUtil.invokeMethod(method, element)).orElse(null);
  }

  public static @NlsSafe String getTypeNameForObject(Object o) {
    final Object firstImpl = ModelMergerUtil.getFirstImplementation(o);
    o = firstImpl != null ? firstImpl : o;
    String typeName = TypePresentationService.getService().getTypeName(o);
    if (typeName != null) return typeName;
    if (o instanceof DomElement element) {
      return StringUtil.capitalizeWords(element.getNameStrategy().splitIntoWords(element.getXmlElementName()), true);
    }
    return TypePresentationService.getDefaultTypeName(o.getClass());
  }

  /**
   * Returns the Android-native drawable for a DOM element, or {@code null}
   * when the object has no DOM presentation.
   */
  public static @Nullable Drawable getIcon(@NotNull Object o) {
    return o instanceof DomElement element ? element.getPresentation().getIcon() : null;
  }

  /**
   * Retained as an Android-safe compatibility helper.
   */
  public static @Nullable Drawable getIconOld(Object o) {
    return getIcon(o);
  }

  /**
   * Class-level IntelliJ type icons are desktop UI resources and are not
   * available in the Android runtime.
   */
  public static @Nullable Drawable getIconForClass(Class<?> clazz) {
    return null;
  }

  public static @Nullable <T> T findByName(Collection<T> collection, final String name) {
    return ContainerUtil.find(collection, object -> Comparing.equal(name, getElementName(object), true));
  }

}
