package com.intellij.plugins.haxe.lang.psi.stubs.stub;

import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypeSets;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import consulo.language.psi.stub.PsiFileStubImpl;
import consulo.language.psi.stub.StubElement;
import consulo.language.ast.IElementType;
import lombok.Getter;

public class HaxeFileStub extends PsiFileStubImpl<HaxeFile> {


  @Getter
  private final String fileName; // used to easly find `import.hx` files


  public HaxeFileStub(HaxeFile file, String fileName) {
    super(file);
    this.fileName = fileName;
  }

  @Override
  public IElementType getFileElementType() {
    return HaxeTokenTypeSets.HAXE_FILE;
  }

  /**
   * Returns the package name by finding the child {@link HaxePackageStub}.
   * This avoids storing a redundant copy of the package name on the file stub itself.
   */
  public String getPackageName() {
    for (StubElement<?> child : getChildrenStubs()) {
      if (child instanceof HaxePackageStub packageStub) {
        return packageStub.getPackageName();
      }
    }
    if (HaxeFile.isImportHx(getFileName())) {
      String packageName = HaxeFile.importHxPackage(getPsi());
      if (packageName != null) return packageName;
    }

    return ""; // no package statment defaults to root package
  }
}

