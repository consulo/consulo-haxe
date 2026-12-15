package com.intellij.plugins.haxe.v2.display;

import consulo.application.ApplicationManager;
import consulo.project.DumbService;
import consulo.project.Project;
import consulo.util.dataholder.Key;
import consulo.component.util.SimpleModificationTracker;
import consulo.util.lang.StringUtil;
import consulo.virtualFileSystem.VirtualFile;
import com.intellij.plugins.haxe.display.protocol.DisplayMethods;
import com.intellij.plugins.haxe.display.protocol.JsonTypeRef;
import com.intellij.plugins.haxe.display.protocol.server.HaxeServerContext;
import com.intellij.plugins.haxe.display.protocol.server.TypeBlueprint;
import com.intellij.plugins.haxe.display.transport.DisplayRequestException;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.HaxeReference;
import com.intellij.plugins.haxe.lang.psi.HaxeReferenceExpression;
import com.intellij.plugins.haxe.lang.psi.HaxeResolveResult;
import com.intellij.plugins.haxe.model.HaxeBaseMemberModel;
import com.intellij.plugins.haxe.model.HaxeClassModel;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import com.intellij.plugins.haxe.model.evaluator.HaxeEvaluationTaint;
import com.intellij.plugins.haxe.util.HaxeElementGenerator;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeBuildToolSettings;
import com.intellij.plugins.haxe.v2.compiler.settings.HaxeCompilerSettings;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;
import consulo.annotation.component.ComponentScope;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ServiceImpl;
import jakarta.inject.Singleton;
import jakarta.inject.Inject;

/**
 * The compiler-backed last resort of {@code HaxeResolver}. When static
 * resolution fails, the member is looked up in the blueprint of its class.
 * A blueprint is the compiler's description of one type after all macros
 * ran ({@code server/type}): every member with its type, macro-generated
 * members included. The class is the enclosing one for an unqualified
 * reference and the receiver's class for a qualified one.
 *
 * Resolve runs under the read lock, so this path only reads the cache. A
 * miss schedules background hydration and fails this once; the highlighting
 * restart after hydration resolves again from the cache. A resolved member
 * is a declaration in a synthetic extern class rendered from the blueprint.
 * That is real PSI, so type inference, completion and chained member access
 * all work on it: a generated {@code panel:ui.Panel} field makes
 * {@code panel.title} resolve statically against the real {@code Panel}.
 *
 * The resolve fallback is active only while "Use compiler for IDE features"
 * is on and the compilation server is enabled (Settings | Compiler | Haxe
 * Compiler); the blueprint lookups for completion follow the completion
 * feature and mode. A failing reference asks on every resolve, because the resolve cache
 * sits before this fallback, so a CLEAN answer is remembered per reference
 * until the PSI, a display-context input or the blueprints change; an answer
 * computed while a recursion guard tripped is not.
 */
@ServiceAPI(ComponentScope.PROJECT)
@ServiceImpl
@Singleton
@CustomLog
public final class HaxeCompilerResolveService {

  private record BlueprintKey(String contextKey, String dotPath) {
  }

  /**
   * Marks blueprint-rendered files with their type's dot path. The
   * generated-code preview's goto handler recognizes a blueprint-resolved
   * member by this key on the member's containing file.
   */
  public static final Key<String> BLUEPRINT_DOT_PATH = Key.create("haxe.blueprint.dotpath");

  private static final long FAILURE_COOLDOWN_MS = 30_000;
  /**
   * The types declared in StdTypes.hx. They have no module of their own, so
   * {@code server/type} answers "No such module" for them. An unresolved
   * receiver evaluates to Dynamic, so without this list every unresolved
   * member access would request a blueprint of Dynamic.
   */
  private static final Set<String> STD_TYPES_DECLARATIONS = Set.of(
    "Void", "Bool", "Int", "Float", "Single", "Dynamic", "Null",
    "Iterator", "Iterable", "KeyValueIterator", "KeyValueIterable", "ArrayAccess");
  /**
   * Keeps the fallback one level deep. Resolving the RECEIVER inside the
   * fallback runs the resolver again, and its failures would enter this
   * fallback again. The resolver cannot cache failures (a failure cached on
   * one path would mask a success reachable through another), so failed
   * sub-chains are recomputed on every visit, and nested fallbacks multiply
   * that cost without bound. A reference therefore gets the fallback only as
   * the subject of resolution, never inside another reference's fallback.
   */
  private static final ThreadLocal<Boolean> inFallback = ThreadLocal.withInitial(() -> false);

  private final Project project;
  private final Map<BlueprintKey, TypeBlueprint> blueprints = new ConcurrentHashMap<>();
  private final Set<BlueprintKey> hydrating = ConcurrentHashMap.newKeySet();
  private final Map<BlueprintKey, Long> failedAt = new ConcurrentHashMap<>();
  private final Map<BlueprintKey, HaxeFile> blueprintFiles = new ConcurrentHashMap<>();
  /** Bumped when a blueprint lands or the caches are cleared: a remembered answer may change then. */
  private final SimpleModificationTracker blueprintChanges = new SimpleModificationTracker();

  /** A fallback answer (null: none) and the {@link #answerInputsStamp} it was computed under. */
  private record FallbackAnswer(long inputsStamp, @Nullable List<? extends PsiElement> elements) {
  }

  private final Map<HaxeReference, FallbackAnswer> answers = new ConcurrentHashMap<>();
  private volatile long answersStamp;

  @Inject
  public HaxeCompilerResolveService(Project project) {
    this.project = project;
  }

  public static HaxeCompilerResolveService getInstance(Project project) {
    return project.getService(HaxeCompilerResolveService.class);
  }

  /**
   * The cache-only fallback. Null when this reference is out of scope, the
   * blueprint is not hydrated yet, or the compiler does not know the member
   * either. Never touches the network; safe under the read lock.
   *
   * Unqualified identifiers look up the enclosing class; qualified ones look
   * up the RECEIVER's statically resolved class ({@code this.x},
   * {@code ClassName.x}, {@code view.x}). The receiver itself usually
   * resolves statically even when the member is generated.
   */
  @Nullable
  public List<? extends PsiElement> tryResolve(HaxeReference reference) {
    if (!(reference instanceof HaxeReferenceExpression expression)) return null;
    if (!HaxeCompilerSettings.getInstance(project).isCompilerIdeFeaturesEnabled()) return null;
    if (!HaxeBuildToolSettings.getInstance(project).isCompilationServerEnabled()) return null;
    if (DumbService.isDumb(project)) return null;
    if (inFallback.get()) return null;

    long inputsStamp = answerInputsStamp();
    FallbackAnswer known = answers.get(reference);
    if (known != null && known.inputsStamp() == inputsStamp) return known.elements();

    long taintMark = HaxeEvaluationTaint.mark();
    List<? extends PsiElement> elements = lookUpGeneratedMember(expression);
    if (!HaxeEvaluationTaint.taintedSince(taintMark)) {
      remember(reference, new FallbackAnswer(inputsStamp, elements));
    }
    return elements;
  }

  /** Answers of an older stamp are dropped wholesale; a stale reference key would otherwise outlive its PSI. */
  private void remember(HaxeReference reference, FallbackAnswer answer) {
    if (answer.inputsStamp() != answersStamp) {
      answers.clear();
      answersStamp = answer.inputsStamp();
    }
    answers.put(reference, answer);
  }

  /** Moves whenever a fallback answer may change: a display-context input (PSI included) or a landed blueprint. */
  private long answerInputsStamp() {
    return HaxeCompilerDisplayService.getInstance(project).contextInputsStamp() + blueprintChanges.getModificationCount();
  }

  /** The generated member the reference names, from its class's blueprint; null when there is none (yet). */
  @Nullable
  private List<? extends PsiElement> lookUpGeneratedMember(HaxeReferenceExpression expression) {
    String name = expression.getReferenceName();
    if (name == null || name.isEmpty()) return null;

    // check the context BEFORE resolving the receiver: targetClassOf recurses
    // into resolve, which is wasted work when there is no build context
    // (fixture tests, non-v2 projects) and this path cannot answer anyway
    VirtualFile contextFile = HaxeCompilerDisplayService.physicalFileOf(expression);
    if (contextFile == null) return null;
    if (HaxeCompilerDisplayService.getInstance(project).contextFor(contextFile) == null) return null;

    inFallback.set(true);
    try {
      HaxeClass targetClass = targetClassOf(expression);
      if (targetClass == null) return null;

      // a member with a source declaration needs no blueprint
      HaxeClassModel targetModel = targetClass.getModel();
      HaxeBaseMemberModel memberModel = targetModel.getMember(name, null);
      if (memberModel != null) return null;

      BlueprintLookup lookup = blueprintLookup(contextFile, targetClass.getQualifiedName());
      if (lookup == null || lookup.blueprint().findMember(name) == null) return null;
      PsiElement member = blueprintMember(lookup.key(), lookup.blueprint(), name);
      return member != null ? List.of(member) : null;
    } finally {
      inFallback.set(false);
    }
  }

  /** The class whose blueprint can hold the referenced member. */
  @Nullable
  private static HaxeClass targetClassOf(HaxeReferenceExpression expression) {
    if (expression.getFirstChild() instanceof HaxeReference receiver) {
      HaxeResolveResult receiverResult = receiver.resolveHaxeClass();
      return receiverResult != null ? receiverResult.getHaxeClass() : null;
    }
    return PsiTreeUtil.getParentOfType(expression, HaxeClass.class);
  }

  /**
   * The hydrated blueprint of a type, resolved through the EDITED file's
   * build context (so library receivers hydrate too). Cache-only; a miss
   * schedules hydration and returns null. Call in a read action.
   */
  @Nullable
  public TypeBlueprint blueprintForType(VirtualFile contextFile, @Nullable String dotPath) {
    if (!HaxeCompilerSettings.getInstance(project).usesCompilerCompletion()) return null;
    if (DumbService.isDumb(project)) return null;
    BlueprintLookup lookup = blueprintLookup(contextFile, dotPath);
    return lookup != null ? lookup.blueprint() : null;
  }

  /**
   * The blueprint-rendered class of a compiler-known type, addressed through
   * an explicit display context — for the type catalog, whose entries carry
   * no source file. Cache-only; a miss schedules hydration and returns null.
   * Call in a read action.
   */
  @Nullable
  public HaxeClassModel blueprintClass(HaxeCompilerDisplayService.DisplayContext context, String dotPath) {
    if (!HaxeCompilerSettings.getInstance(project).usesCompilerCompletion()) return null;
    BlueprintKey key = new BlueprintKey(HaxeCompilerDisplayService.contextKey(context), dotPath);
    TypeBlueprint blueprint = blueprints.get(key);
    if (blueprint == null) {
      scheduleHydration(key, context);
      return null;
    }
    return renderedClassModel(key, blueprint);
  }

  private record BlueprintLookup(BlueprintKey key, TypeBlueprint blueprint) {
  }

  @Nullable
  private BlueprintLookup blueprintLookup(VirtualFile contextFile, @Nullable String dotPath) {
    if (dotPath == null || dotPath.isEmpty() || STD_TYPES_DECLARATIONS.contains(dotPath)) return null;
    if (namesTypeParameter(dotPath)) return null;
    HaxeCompilerDisplayService.DisplayContext context = HaxeCompilerDisplayService.getInstance(project).contextFor(contextFile);
    if (context == null) return null;

    BlueprintKey key = new BlueprintKey(HaxeCompilerDisplayService.contextKey(context), dotPath);
    TypeBlueprint blueprint = blueprints.get(key);
    if (blueprint == null) {
      // hydration compiles the context, which is pointless while the edited
      // file does not parse; cached blueprints are served regardless
      if (HaxeCompilerDisplayService.isSyntaxClean(project, contextFile)) {
        scheduleHydration(key, context);
      }
      return null;
    }
    return new BlueprintLookup(key, blueprint);
  }

  // TODO: no automatic blueprint invalidation - an edited macro input (a
  //  layout file a macro reads, a lib's include.xml) only takes effect after
  //  Purge Caches or a restart.
  public void clearCaches() {
    blueprints.clear();
    blueprintFiles.clear();
    failedAt.clear();
    answers.clear();
    blueprintChanges.incModificationCount();
  }

  // --- synthetic PSI ---

  /**
   * The member's declaration in the extern class rendered from the
   * blueprint. It is non-physical PSI with real type tags, built the way
   * {@code HaxeSyntheticDeclarations} builds {@code trace}, so navigation
   * lands on a readable declaration.
   */
  @Nullable
  private PsiElement blueprintMember(BlueprintKey key, TypeBlueprint blueprint, String name) {
    HaxeClassModel renderedClass = renderedClassModel(key, blueprint);
    if (renderedClass == null) return null;
    HaxeBaseMemberModel member = renderedClass.getMember(name, null);
    return member != null ? member.getBasePsi() : null;
  }

  @Nullable
  private HaxeClassModel renderedClassModel(BlueprintKey key, TypeBlueprint blueprint) {
    HaxeFile file = blueprintFiles.computeIfAbsent(key, k -> buildBlueprintFile(k, blueprint));
    HaxeModule module = file.getHaxeModule();
    if (module == null) return null;
    HaxeModuleModel model = (HaxeModuleModel)module.getModel();
    return model.getClass(StringUtil.getShortName(key.dotPath()));
  }

  private HaxeFile buildBlueprintFile(BlueprintKey key, TypeBlueprint blueprint) {
    String typeName = StringUtil.getShortName(key.dotPath());
    String header = """
      /**
         This class does not exist as source. It is the compiler's
         post-macro blueprint of `%s` -
         members generated by macros resolve here.
      **/
      extern class %s {
      """.formatted(key.dotPath(), typeName);
    StringBuilder text = new StringBuilder(header);
    for (TypeBlueprint.Member member : blueprint.fields()) {
      appendMember(text, member, false);
    }
    for (TypeBlueprint.Member member : blueprint.statics()) {
      appendMember(text, member, true);
    }
    text.append("}\n");
    HaxeFile file = HaxeElementGenerator.createFile(project, typeName, text.toString());
    file.putUserData(BLUEPRINT_DOT_PATH, key.dotPath());
    return file;
  }

  private static void appendMember(StringBuilder text, TypeBlueprint.Member member, boolean isStatic) {
    text.append("\tpublic ");
    if (isStatic) text.append("static ");
    JsonTypeRef type = member.type();
    if (member.isMethod() && type != null && type.isFunction()) {
      text.append("function ").append(member.name())
        .append('(').append(HaxeTypeSyntax.parameterListText(type)).append("):")
        .append(HaxeTypeSyntax.returnTypeText(type));
    } else {
      text.append("var ").append(member.name()).append(':').append(HaxeTypeSyntax.safeTypeText(type));
    }
    text.append(";\n");
  }

  // --- hydration ---

  /**
   * Synchronous hydration for the gated live-integration tests (production
   * hydration stays background-scheduled and never runs in unit-test mode).
   */
  public void hydrateNowForTests(HaxeCompilerDisplayService.DisplayContext context, String dotPath) {
    BlueprintKey key = new BlueprintKey(HaxeCompilerDisplayService.contextKey(context), dotPath);
    TypeBlueprint blueprint = hydrate(key, context);
    if (blueprint != null) {
      blueprints.put(key, blueprint);
      blueprintChanges.incModificationCount();
    }
  }

  private void scheduleHydration(BlueprintKey key, HaxeCompilerDisplayService.DisplayContext context) {
    // fixture tests have no server to hydrate from; never spawn the attempt
    if (ApplicationManager.getApplication().isUnitTestMode()) return;
    Long failed = failedAt.get(key);
    if (failed != null && System.currentTimeMillis() - failed < FAILURE_COOLDOWN_MS) return;
    if (!hydrating.add(key)) return;

    ApplicationManager.getApplication().executeOnPooledThread(() -> {
      try {
        TypeBlueprint blueprint = hydrate(key, context);
        if (blueprint != null) {
          blueprints.put(key, blueprint);
          blueprintChanges.incModificationCount();
          failedAt.remove(key);
          if (log.isDebugEnabled()) {
            log.debug("blueprint hydrated for " + key.dotPath() + ": " + blueprint.fields().size() + " fields, "
                      + blueprint.statics().size() + " statics");
          }
          restartHighlighting();
        } else {
          if (log.isDebugEnabled()) log.debug("no blueprint for " + key.dotPath() + "; next attempt after " + FAILURE_COOLDOWN_MS + " ms");
          failedAt.put(key, System.currentTimeMillis());
        }
      } catch (Throwable t) {
        log.warn("blueprint hydration failed for " + key.dotPath() + ": " + t.getMessage());
        failedAt.put(key, System.currentTimeMillis());
      } finally {
        hydrating.remove(key);
      }
    });
  }

  @Nullable
  private TypeBlueprint hydrate(BlueprintKey key, HaxeCompilerDisplayService.DisplayContext context) {
    HaxeCompilerDisplayService displayService = HaxeCompilerDisplayService.getInstance(project);
    HaxeCompilerDisplayService.Connected connected = displayService.connectFor(context, DisplayMethods.SERVER_TYPE);
    if (connected == null) return null;

    // a failed warm-up compile does not stop the lookup: the module may
    // already be in the server's cache from an earlier compile
    displayService.ensureContextCompiled(connected, key.contextKey(), context.containerId());

    try {
      String dotPath = key.dotPath();
      return blueprintFromAnyContext(connected, modulePathOf(dotPath), StringUtil.getShortName(dotPath));
    } catch (DisplayRequestException e) {
      log.info("server/type failed for " + key.dotPath() + ": " + e.getMessage());
      return null;
    }
  }

  /**
   * Whether the dot path names a type parameter rather than a type: the PSI
   * qualifies a parameter as {@code Owner:T} or {@code Owner#method:T}, and
   * no module declares it, so the server has no blueprint to answer with.
   */
  static boolean namesTypeParameter(String dotPath) {
    return dotPath.indexOf(':') >= 0 || dotPath.indexOf('#') >= 0;
  }

  /**
   * The module declaring a type. A main type's dot path is its module path;
   * a sub-type's ({@code pack.Module.SubType}) has the module as its prefix.
   * Haxe requires package names to start lowercase and module names
   * uppercase, so an uppercase second-to-last segment names the module.
   */
  static String modulePathOf(String dotPath) {
    String owner = StringUtil.getPackageName(dotPath);
    if (owner.isEmpty()) return dotPath;
    String ownerName = StringUtil.getShortName(owner);
    return Character.isUpperCase(ownerName.charAt(0)) ? owner : dotPath;
  }

  /**
   * The type's blueprint, requested from the server context that holds its
   * module. A source module's context is found through the module listing. A
   * module created by {@code Context.defineType} is listed nowhere (see the
   * display-protocol README), so every typed context is tried in turn, and
   * server/type itself tells whether the type lives there.
   */
  @Nullable
  private TypeBlueprint blueprintFromAnyContext(HaxeCompilerDisplayService.Connected connected,
                                                String modulePath,
                                                String typeName) throws DisplayRequestException {
    List<String> candidates = new ArrayList<>();
    for (HaxeServerContext context : connected.client().contexts(connected.args())) {
      try {
        if (connected.client().modules(connected.args(), context.signature()).contains(modulePath)) {
          // a context that lists the module certainly holds it; try it first
          candidates.add(0, context.signature());
          continue;
        }
      } catch (DisplayRequestException ignored) {
        // some contexts reject module listing - try the next
      }
      if (context.holdsTypedModules()) {
        candidates.add(context.signature());
      }
    }
    for (String signature : candidates) {
      try {
        return connected.client().typeBlueprint(connected.args(), signature, modulePath, typeName);
      } catch (DisplayRequestException ignored) {
        // the type does not live in this context - try the next
      }
    }
    if (log.isDebugEnabled()) {
      log.debug("server/type: no context answered for " + typeName + " in " + modulePath + " (" + candidates.size() + " candidates)");
    }
    return null;
  }

  /**
   * A new blueprint changes what DEPENDENT references resolve to.
   * {@code panel.title} was resolved, and cached as unresolved, while
   * {@code panel} was still unknown. The fallback covers only the root
   * reference, so such stale results must be dropped before highlighting
   * restarts. Dropping the resolve caches is not enough, because
   * type-evaluation CachedValues depend on the PSI modification count and
   * survive it. Hence the full PSI cache drop, which happens about once per
   * hydrated class per session.
   */
  private void restartHighlighting() {
    HaxeCompilerCaches.dropPsiCachesAndRestartLater(project, "haxe: compiler resolve results hydrated");
  }
}
