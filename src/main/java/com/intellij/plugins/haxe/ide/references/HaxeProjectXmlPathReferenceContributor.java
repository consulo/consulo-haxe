package com.intellij.plugins.haxe.ide.references;

import consulo.language.pattern.ElementPattern;
import consulo.xml.language.psi.pattern.XmlPatterns;
import com.intellij.plugins.haxe.buildsystem.ProjectXmlVocabulary;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeProjectXmlFiles;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiReference;
import consulo.language.psi.PsiReferenceContributor;
import consulo.language.psi.PsiReferenceProvider;
import consulo.language.psi.PsiReferenceRegistrar;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.xml.language.psi.XmlAttribute;
import consulo.xml.language.psi.XmlAttributeValue;
import consulo.language.util.ProcessingContext;
import consulo.xml.language.XMLLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;


/// Makes the path attributes of a Lime, OpenFL or NME project file, or of a
/// library's include file, navigable:
/// `<include path|name>`, `<source path|name>`, `<classpath path|name>`,
/// `<assets path>`, `<icon path>` and `<template path>` resolve against the
/// project file's folder, and an `<include>` naming a folder opens the
/// include.lime / include.nmml / include.xml Lime picks inside it. The
/// references are soft: a path Lime expands (`${haxelib:x}`, environment
/// variables) gets none, and one naming nothing is never an error.
// TODO: link <haxelib name> to the library's include file; needs the haxelib repository root without running haxelib config
@ExtensionImpl
public class HaxeProjectXmlPathReferenceContributor extends PsiReferenceContributor {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return XMLLanguage.INSTANCE;
  }


  @Override
  public void registerReferenceProviders(PsiReferenceRegistrar registrar) {
    ElementPattern<XmlAttributeValue> pathValues =
      XmlPatterns.xmlAttributeValue(ProjectXmlVocabulary.PATH_ATTRIBUTE, ProjectXmlVocabulary.NAME_ATTRIBUTE);
    registrar.registerReferenceProvider(pathValues, new PathReferenceProvider());
  }

  private static boolean isPathAttribute(XmlAttributeValue value) {
    XmlAttribute attribute = PsiTreeUtil.getParentOfType(value, XmlAttribute.class);
    return attribute != null && ProjectXmlVocabulary.isPathAttribute(attribute);
  }

  private static final class PathReferenceProvider extends PsiReferenceProvider {

    @Override
    public PsiReference [] getReferencesByElement(PsiElement element, ProcessingContext context) {
      XmlAttributeValue value = (XmlAttributeValue)element;
      if (!isPathAttribute(value) || !HaxeProjectXmlFiles.isProjectOrLibraryIncludeXml(value.getContainingFile())) return PsiReference.EMPTY_ARRAY;
      String path = value.getValue().trim();
      if (path.isEmpty() || ProjectXmlVocabulary.isToolExpanded(path)) return PsiReference.EMPTY_ARRAY;
      return new PsiReference[]{new HaxeProjectXmlPathReference(value, path)};
    }
  }
}
