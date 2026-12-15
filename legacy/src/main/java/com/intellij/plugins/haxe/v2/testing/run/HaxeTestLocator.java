package com.intellij.plugins.haxe.v2.testing.run;

import consulo.execution.action.Location;
import consulo.execution.action.PsiLocation;
import consulo.execution.test.sm.runner.SMTestLocator;
import consulo.project.Project;
import com.intellij.plugins.haxe.v2.testing.HaxeTestFramework;
import com.intellij.plugins.haxe.v2.testing.HaxeTestFrameworks;
import consulo.language.psi.PsiElement;
import consulo.language.psi.scope.GlobalSearchScope;

import java.util.List;

/**
 * Routes result-row location URLs to the frameworks: each framework resolves
 * the hints its own reporting emitted (see
 * {@link HaxeTestFramework#resolveTestLocation}) — identifier-shaped
 * {@code haxe:test} names for utest/munit, {@code haxe:tink} hints (file,
 * class and method) for tink, file-plus-description {@code haxe:buddy} hints
 * for buddy's closure specs.
 */
public final class HaxeTestLocator implements SMTestLocator {

  public static final HaxeTestLocator INSTANCE = new HaxeTestLocator();

  private HaxeTestLocator() {
  }

  @Override
  public List<Location> getLocation(String protocol,
                                             String path,
                                             Project project,
                                             GlobalSearchScope scope) {
    for (HaxeTestFramework framework : HaxeTestFrameworks.ALL) {
      PsiElement resolved = framework.resolveTestLocation(project, scope, protocol, path);
      if (resolved != null) {
        return List.of(PsiLocation.fromPsiElement(resolved));
      }
    }
    return List.of();
  }
}
