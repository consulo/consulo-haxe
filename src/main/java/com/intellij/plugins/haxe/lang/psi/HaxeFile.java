/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 TiVo Inc.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2017 Ilya Malanin
 * Copyright 2018 Eric Bishton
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
package com.intellij.plugins.haxe.lang.psi;

import consulo.language.impl.psi.PsiFileBase;
import consulo.language.ast.ASTNode;
import consulo.application.ApplicationManager;
import consulo.virtualFileSystem.fileType.FileType;
import consulo.project.DumbService;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.HaxeFileType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.ide.hierarchy.HaxeHierarchyUtils;
import com.intellij.plugins.haxe.lang.psi.stubs.*;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeModuleStub;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxePackageStub;
import com.intellij.plugins.haxe.model.HaxeFileModel;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import consulo.language.file.FileViewProvider;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.impl.ast.FileElement;
import consulo.language.psi.stub.PsiFileStub;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import org.jspecify.annotations.Nullable;

import java.util.List;

import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.MODULE;
import static com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes.PACKAGE_STATEMENT;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiModifier;
import consulo.haxe.java.psi.PsiClassOwner;
import consulo.haxe.java.psi.PsiPackageStatement;
import consulo.language.psi.stub.IStubElementType;
import consulo.language.psi.stub.StubElement;
import consulo.module.content.ProjectFileIndex;
import java.util.function.Function;

public class HaxeFile extends PsiFileBase
  implements HaxeModifierListOwner, PsiClassOwner {

  /** The file whose imports apply to every module in its folder and below; its package follows its path, so it needs no package statement. */
  public static final String IMPORT_HX_NAME = "import.hx";

  private HaxeFileModel haxeFileModel;

  public HaxeFile(FileViewProvider viewProvider) {
    super(viewProvider, HaxeLanguage.INSTANCE);
  }


  public HaxeModule getHaxeModule() {
    boolean couldBeIndexing = DumbService.isDumb(this.getProject());
    if(!couldBeIndexing && HaxeStubableFileService.isStubable(this)) {
      return withGreenStubOrAst(this::moduleWithStub, this::moduleWithAst);
    }else {
      return moduleWithAst(null);
    }
  }

  // Consulo: PsiFileImpl#withGreenStubOrAst does not exist
  private <T> T withGreenStubOrAst(Function<PsiFileStub<?>, T> stubProcessor, Function<FileElement, T> astProcessor) {
    StubElement<?> stub = getGreenStub();
    if (stub instanceof PsiFileStub<?> fileStub) {
      return stubProcessor.apply(fileStub);
    }
    return astProcessor.apply((FileElement)getNode());
  }

  private HaxeModule moduleWithStub(PsiFileStub<?> stub) {
    HaxeModuleStub moduleStub = (HaxeModuleStub)stub.findChildStubByType((IStubElementType)MODULE);
    return moduleStub == null ? null : moduleStub.getPsi();
  }

  private HaxeModule moduleWithAst(FileElement element) {
   return PsiTreeUtil.getChildOfType(this, HaxeModule.class);
  }


  @Override
  public FileType getFileType() {
    return HaxeFileType.INSTANCE;
  }

  @Override
  public String toString() {
    if (ApplicationManager.getApplication().isUnitTestMode()) {
      // Unit tests expect the fixed string.  Maybe we should fix the test goldens, then?
      return "Haxe File";
    }
    return getName();
  }



  @Override
  public PsiElement setName(String newName) throws IncorrectOperationException {
   return super.setName(newName);
  }

  @Nullable
  @Override
  public HaxeModifierList getModifierList() {
    // usually files don't have annotations or modifiers associated with them
    return null;
  }

  @Override
  public boolean hasModifierProperty(@PsiModifier.ModifierConstant String name) {
    // usually files don't have annotations or modifiers associated with them
    return false;
  }

  @Override
  public PsiClass[] getClasses() {
    return HaxeHierarchyUtils.getClassArray(this);
  }

  public List<HaxeClass> getClassList() {
    return HaxeHierarchyUtils.getClassList(this);
  }

  public PsiPackageStatement getPackageStatement() {

    ASTNode node = calcTreeElement().findChildByType(PACKAGE_STATEMENT);
    return node != null ? (PsiPackageStatement)node.getPsi() : null;
  }

  public static boolean isImportHx(String fileName) {
    return IMPORT_HX_NAME.equals(fileName);
  }

  /** The package an import.hx belongs to: the one its folder maps to; null when the folder is under no source root. */
  @Nullable
  public static String importHxPackage(PsiFile file) {
    VirtualFile virtualFile = file.getVirtualFile();
    return virtualFile == null ? null : ProjectFileIndex.getInstance(file.getProject()).getPackageNameByDirectory(virtualFile.isDirectory() ? virtualFile : virtualFile.getParent());
  }

  @Override
  public String getPackageName() {
    return withGreenStubOrAst(this::PackageNameWithStub, this::PackageNameWithAst);
  }

  private String PackageNameWithStub(PsiFileStub<?> stub) {
    HaxePackageStub packageStatement =
      (HaxePackageStub)stub.findChildStubByType((IStubElementType)PACKAGE_STATEMENT);
    if (packageStatement != null) {
      return packageStatement.getPackageName();
    }
    return "";
  }

  private String PackageNameWithAst(FileElement element) {
    PsiPackageStatement statement = getPackageStatement();
    return statement == null ? "" : statement.getPackageName();
  }

  @Override
  public void setPackageName(String packageName) throws IncorrectOperationException {
    // TODO: verify
    HaxePackageStatement packageStatementFromPath = HaxeElementGenerator.createPackageStatementFromPath(getProject(), packageName);

    HaxePackageStatement packageStatement = PsiTreeUtil.getStubChildOfType(this, HaxePackageStatement.class);
    if (packageStatement != null) {
      packageStatement.replace(packageStatementFromPath);
    }
    else {
      addBefore(packageStatementFromPath, getFirstChild());
    }
  }

  public List<HaxeImportStatement> getImportStatements() {
    return PsiTreeUtil.getStubChildrenOfTypeAsList(this, HaxeImportStatement.class);
  }
  public List<HaxeUsingStatement> getUsingStatements() {
    return PsiTreeUtil.getStubChildrenOfTypeAsList(this, HaxeUsingStatement.class);
  }


  public HaxeFileModel getModel() {
    if(haxeFileModel != null && haxeFileModel.isValid()) return haxeFileModel;
    haxeFileModel =new HaxeFileModel(this);
    return haxeFileModel;
  }
}
