package com.intellij.plugins.haxe.ide;

import consulo.language.Commenter;
import com.intellij.plugins.haxe.buildsystem.hxml.HXMLLanguage;
import consulo.language.Language;
import consulo.annotation.component.ExtensionImpl;
/**
 * @author: Fedor.Korotkov
 */
@ExtensionImpl
public class HxmlCommenter implements Commenter {
  // Consulo: language from upstream plugin.xml registration
  @Override
  public Language getLanguage() {
    return HXMLLanguage.INSTANCE;
  }


  public static final String SINGLE_LINE_PREFIX = "#";

  @Override
  public String getLineCommentPrefix() {
    return SINGLE_LINE_PREFIX;
  }

  @Override
  public String getBlockCommentPrefix() {
    return null;
  }

  @Override
  public String getBlockCommentSuffix() {
    return null;
  }

  @Override
  public String getCommentedBlockCommentPrefix() {
    return null;
  }

  @Override
  public String getCommentedBlockCommentSuffix() {
    return null;
  }

}
