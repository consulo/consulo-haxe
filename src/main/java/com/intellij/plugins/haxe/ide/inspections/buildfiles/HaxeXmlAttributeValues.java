package com.intellij.plugins.haxe.ide.inspections.buildfiles;

import consulo.document.util.TextRange;
import consulo.xml.language.psi.XmlAttribute;
import consulo.xml.language.psi.XmlAttributeValue;
import consulo.xml.language.psi.XmlTag;
import org.jspecify.annotations.Nullable;

/** How the build-file inspections address XML attribute values: the {@code name} attribute's value, and the text inside the quotes. */
final class HaxeXmlAttributeValues {

  private HaxeXmlAttributeValues() {
  }

  @Nullable
  static XmlAttributeValue nameAttributeValue(XmlTag tag) {
    XmlAttribute attribute = tag.getAttribute("name");
    return attribute == null ? null : attribute.getValueElement();
  }

  /** The value's text without its quotes, as a range inside the value element. */
  static TextRange valueRange(XmlAttributeValue value) {
    return value.getValueTextRange().shiftLeft(value.getTextRange().getStartOffset());
  }
}
