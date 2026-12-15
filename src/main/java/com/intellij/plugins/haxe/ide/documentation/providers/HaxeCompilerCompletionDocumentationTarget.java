package com.intellij.plugins.haxe.ide.documentation.providers;

import com.intellij.plugins.haxe.display.protocol.CompletionItem;
import com.intellij.plugins.haxe.ide.documentation.HaxeDocumentationRenderer;
import com.intellij.plugins.haxe.util.HaxeDocumentationUtil;
import com.intellij.plugins.haxe.v2.display.HaxeCompilerCompletionService;
import consulo.application.ReadAction;
import consulo.application.util.HtmlBuilder;
import consulo.application.util.HtmlChunk;
import consulo.language.impl.psi.FakePsiElement;
import consulo.language.psi.PsiElement;
import consulo.project.Project;
import consulo.virtualFileSystem.VirtualFile;
import org.jspecify.annotations.Nullable;

/**
 * Quick documentation for a completion item from the compilation server. It
 * shows a signature line (the name, a type's qualified path, the type the
 * compiler reports) and the doc comment, rendered like the plugin's own
 * documentation. The doc arrives as the comment's raw body with its source
 * indentation, so it is stripped like a PSI comment before the markdown
 * renderer sees it. For an item that arrived without a doc, the doc is
 * requested ({@code display/completionItem/resolve}) without holding the read
 * lock.
 * <p>
 * Consulo: upstream's DocumentationTarget (IntelliJ's documentation backend) does not exist here; the target is a
 * fake PSI element that {@link HaxeLookupElementDocumentationProvider} hands to the platform and later renders.
 * The platform computes documentation off the UI thread, so the resolve request runs synchronously there instead of
 * through DocumentationResult.asyncDocumentation().
 */
final class HaxeCompilerCompletionDocumentationTarget extends FakePsiElement {

  private final PsiElement context;
  private final Project project;
  private final VirtualFile file;
  private final CompletionItem item;

  HaxeCompilerCompletionDocumentationTarget(PsiElement context, VirtualFile file, CompletionItem item) {
    this.context = context;
    this.project = context.getProject();
    this.file = file;
    this.item = item;
  }

  @Override
  public PsiElement getParent() {
    return context;
  }

  @Override
  public String getName() {
    return item.name();
  }

  @Override
  public boolean isValid() {
    return context.isValid();
  }

  public String computeDocumentation() {
    if (item.doc() != null) return render(item.doc());
    boolean resolvable = item.index() >= 0 && (item.isField() || item.isEnumField() || item.isType());
    if (!resolvable) return render(null);
    return resolveAndRender();
  }

  /**
   * Fetches the doc without the read lock, then renders under a read action,
   * because the renderer highlights code fences through the editor's lexers.
   */
  private String resolveAndRender() {
    String doc = HaxeCompilerCompletionService.getInstance(project).resolveDoc(file, item.index());
    return ReadAction.compute(() -> render(doc));
  }

  private String render(@Nullable String doc) {
    HtmlBuilder html = new HtmlBuilder().append(signature());
    if (doc != null) {
      HaxeDocumentationRenderer renderer = project.getService(HaxeDocumentationRenderer.class);
      String markdown = HaxeDocumentationUtil.stripForRendering(doc);
      html.hr().br().append(HtmlChunk.raw(renderer.parseAndRender(markdown)));
    }
    return html.toString();
  }

  /** {@code name:Type} for a value, the qualified path for a type or package, the bare name otherwise. */
  private HtmlChunk signature() {
    HtmlBuilder line = new HtmlBuilder().append(HtmlChunk.text(item.name()).bold());
    if (item.detail() != null && !item.detail().isEmpty() && !item.detail().equals(item.name())) {
      line.nbsp(1).append(HtmlChunk.text(item.detail()).italic());
    }
    if (item.type() != null) {
      line.append(":").append(HtmlChunk.text(item.type().presentable()));
    }
    return line.toFragment();
  }
}
