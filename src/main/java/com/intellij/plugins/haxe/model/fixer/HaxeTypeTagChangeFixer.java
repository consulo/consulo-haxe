/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2015 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2019 Eric Bishton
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
package com.intellij.plugins.haxe.model.fixer;

import com.intellij.codeInsight.intention.preview.IntentionPreviewInfo;
import consulo.codeEditor.Editor;
import consulo.project.Project;
import consulo.document.util.TextRange;
import com.intellij.plugins.haxe.lang.psi.HaxeTypeTag;
import com.intellij.plugins.haxe.model.HaxeDocumentModel;
import com.intellij.plugins.haxe.model.type.SpecificTypeReference;
import consulo.language.psi.PsiFile;

import java.util.function.Supplier;

/** Replaces a declaration's type tag ({@code :Type}) with another type, given as a resolved type or as text. */
public class HaxeTypeTagChangeFixer extends HaxeFixer {
  private final HaxeTypeTag typeTag;
  private final Supplier<String> typeText;

  /** The type is rendered when the fix runs. */
  public HaxeTypeTagChangeFixer(String text, HaxeTypeTag typeTag, SpecificTypeReference result) {
    this(text, typeTag, result::toStringWithoutConstant);
  }

  public HaxeTypeTagChangeFixer(String text, HaxeTypeTag typeTag, String typeText) {
    this(text, typeTag, () -> typeText);
  }

  private HaxeTypeTagChangeFixer(String text, HaxeTypeTag typeTag, Supplier<String> typeText) {
    super(text);
    this.typeTag = typeTag;
    this.typeText = typeText;
  }

  @Override
  public IntentionPreviewInfo generatePreview(Project project, Editor editor, PsiFile original) {
    TextRange range = typeTag.getTextRange();
    editor.getDocument().replaceString(range.getStartOffset(), range.getEndOffset(), createTypeTagString());
    return IntentionPreviewInfo.DIFF;
  }

  @Override
  public void run() {
    HaxeDocumentModel.fromElement(typeTag).replaceElementText(typeTag, createTypeTagString());
  }

  private String createTypeTagString() {
    return ":" + typeText.get();
  }
}
