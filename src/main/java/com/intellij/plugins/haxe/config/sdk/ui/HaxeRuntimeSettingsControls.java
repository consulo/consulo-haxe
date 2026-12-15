package com.intellij.plugins.haxe.config.sdk.ui;

import com.intellij.plugins.haxe.HaxeBundle;
import com.intellij.plugins.haxe.util.HaxeSdkUtilBase;
import consulo.disposer.Disposable;
import consulo.disposer.Disposer;
import consulo.fileChooser.FileChooserDescriptorFactory;
import consulo.fileChooser.FileChooserTextBoxBuilder;
import consulo.localize.LocalizeValue;
import consulo.ui.HasValidator;
import consulo.ui.NotificationType;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.util.io.FileUtil;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.function.Function;

/**
 * Controls shared by the runtime-configuring settings panels (the Haxe SDK's
 * additional data page and Build Tools | Haxe).
 * <p>
 * Consulo: Java + Consulo UI port of upstream's Kotlin helpers; {@link FlexSdkSelector} is a separate class.
 */
public final class HaxeRuntimeSettingsControls {
  private HaxeRuntimeSettingsControls() {
  }

  /** A path field with a single-file browse button; its placeholder can show the inherited value. */
  @RequiredUIAccess
  public static FileChooserTextBoxBuilder.Controller executableField(Disposable uiDisposable, LocalizeValue chooserTitle) {
    return FileChooserTextBoxBuilder.create(null)
      .dialogTitle(chooserTitle)
      .fileChooserDescriptor(FileChooserDescriptorFactory.createSingleFileNoJarsDescriptor())
      .uiDisposable(uiDisposable)
      .build();
  }

  /** Shows what an empty field inherits as grayed placeholder text; null clears it. */
  @RequiredUIAccess
  public static void setInheritedDefault(FileChooserTextBoxBuilder.Controller field, @Nullable String inherited) {
    field.getComponent().setPlaceholder(inherited == null
                                        ? LocalizeValue.empty()
                                        : LocalizeValue.of(FileUtil.toSystemDependentName(inherited)));
  }

  /**
   * Warns while the field names nothing runnable: a regular file, or a
   * folder holding {@code executableName} (the lookup's own rule); with a null
   * {@code executableName} any existing folder passes (a macOS .app bundle). A
   * warning, not an error: Apply stays enabled. Active until {@code parentDisposable} is disposed.
   */
  @RequiredUIAccess
  public static void warnUnlessRunnable(TextBox field, @Nullable String executableName, Disposable parentDisposable) {
    installWarning(field, text -> runnablePathProblem(text, executableName), parentDisposable);
  }

  /**
   * Warns while the field names no existing regular file (the haxelib path is
   * run verbatim, a folder fails). A warning, not an error: Apply stays
   * enabled. Active until {@code parentDisposable} is disposed.
   */
  @RequiredUIAccess
  public static void warnUnlessFile(TextBox field, Disposable parentDisposable) {
    installWarning(field, HaxeRuntimeSettingsControls::filePathProblem, parentDisposable);
  }

  @RequiredUIAccess
  private static void installWarning(TextBox field, Function<String, @Nullable LocalizeValue> problem, Disposable parentDisposable) {
    Disposable validator = field.addValidator(value -> {
      LocalizeValue message = problem.apply(value == null ? "" : value);
      return message == null ? null : new HasValidator.ValidationInfo(message.get(), null, NotificationType.WARNING);
    });
    Disposer.register(parentDisposable, validator);
    // validate on input, like upstream's validationOnInput
    Disposable listener = field.addValueListener(event -> field.validate());
    Disposer.register(parentDisposable, listener);
  }

  /** Why {@code text} names nothing runnable (see {@link #warnUnlessRunnable}); null when it resolves or is empty. */
  public static @Nullable LocalizeValue runnablePathProblem(String text, @Nullable String executableName) {
    Path path = pathOf(text);
    if (path == null) return null;
    if (Files.isRegularFile(path)) return null;
    if (!Files.isDirectory(path)) return HaxeBundle.messageValue("haxe.runtime.path.not.found", text.trim());
    if (executableName == null) return null;

    String executable = HaxeSdkUtilBase.getExecutableName(executableName);
    if (Files.isRegularFile(path.resolve(executable))) return null;
    return HaxeBundle.messageValue("haxe.runtime.path.no.executable", text.trim(), executable);
  }

  /** Why {@code text} names no existing regular file; null when it does or is empty. */
  public static @Nullable LocalizeValue filePathProblem(String text) {
    Path path = pathOf(text);
    if (path == null) return null;
    if (Files.isRegularFile(path)) return null;
    if (Files.isDirectory(path)) return HaxeBundle.messageValue("haxe.runtime.path.not.file", text.trim());
    return HaxeBundle.messageValue("haxe.runtime.path.not.found", text.trim());
  }

  /** Null for empty text and for text that cannot form a path - the lookup reports that one itself. */
  private static @Nullable Path pathOf(String text) {
    String trimmed = text.trim();
    if (trimmed.isEmpty()) return null;
    try {
      return Path.of(trimmed);
    }
    catch (InvalidPathException e) {
      return null;
    }
  }
}
