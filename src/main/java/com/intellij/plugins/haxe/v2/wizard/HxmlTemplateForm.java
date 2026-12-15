package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import com.intellij.plugins.haxe.v2.wizard.HaxeTemplateFiles.HxmlTargetOption;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.CheckBox;
import consulo.ui.ComboBox;
import consulo.ui.IntBox;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.HorizontalLayout;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Plain haxe project: target choice with the fields each target's manual
 * page prescribes - main class and output for all (the output default
 * follows the target until edited; the interpreter target has none), dead
 * code elimination for all, a source-map toggle for JavaScript, version and
 * stage header for Flash. Generates the starter class (named after the main
 * class) and a build.hxml registered as active.
 */
public final class HxmlTemplateForm extends HaxeTemplateForm {
  private static final String BUILD_FILE_NAME = "build.hxml";

  private static final int DEFAULT_SWF_WIDTH = 960;
  private static final int DEFAULT_SWF_HEIGHT = 640;
  private static final int DEFAULT_SWF_FPS = 60;
  private static final String DEFAULT_SWF_COLOR = "ffffff";

  // the stage color is an RGB hex sextet (ffffff)
  private static final Pattern SWF_COLOR = Pattern.compile("[0-9a-fA-F]{6}");
  // --swf-version takes one or two dot-separated numbers (14 or 11.2)
  private static final Pattern SWF_VERSION = Pattern.compile("\\d+(\\.\\d+)?");

  private @Nullable ComboBox<HxmlTargetOption> myTargetBox;
  private @Nullable TextBox myMainClassBox;
  private @Nullable ComboBox<String> myDceBox;
  private @Nullable TextBox myOutputBox;
  private @Nullable CheckBox myJsSourceMapBox;
  private @Nullable IntBox mySwfWidthBox;
  private @Nullable IntBox mySwfHeightBox;
  private @Nullable IntBox mySwfFpsBox;
  private @Nullable TextBox mySwfColorBox;
  private @Nullable TextBox mySwfVersionBox;
  private boolean myOutputEdited;

  // snapshot taken when the step is left
  private HxmlTargetOption myTarget = HxmlTargetOption.HASHLINK_VM;
  private String myMainClass = "Main";
  private String myDce = "std";
  private String myOutput = "";
  private boolean myJsSourceMap;
  private String mySwfHeader = "";
  private String mySwfVersion = "";

  @RequiredUIAccess
  @Override
  public void extend(FormBuilder builder) {
    ComboBox<HxmlTargetOption> targetBox = ComboBox.create(HxmlTargetOption.values());
    targetBox.setTextRenderer(option -> option == null ? LocalizeValue.empty() : option.getDisplayName());
    targetBox.setValue(HxmlTargetOption.HASHLINK_VM);
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.target.label"), targetBox);
    myTargetBox = targetBox;

    TextBox mainClassBox = TextBox.create("Main");
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.main.class.label"), mainClassBox);
    myMainClassBox = mainClassBox;

    ComboBox<String> dceBox = ComboBox.create("std", "full", "no");
    dceBox.setValue("std");
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.dce.label"), dceBox);
    myDceBox = dceBox;

    TextBox outputBox = TextBox.create(HxmlTargetOption.HASHLINK_VM.getDefaultOutput());
    // the output default follows the selected target until edited manually
    outputBox.addValueListener(event -> myOutputEdited = true);
    Label outputLabel = Label.create(HaxeWizardBundle.messageValue("haxe.wizard.output.label"));
    builder.addLabeled(outputLabel, outputBox);
    myOutputBox = outputBox;

    CheckBox jsSourceMapBox = CheckBox.create(HaxeWizardBundle.messageValue("haxe.wizard.js.sourcemap.label"));
    Label jsSourceMapLabel = Label.create();
    builder.addLabeled(jsSourceMapLabel, jsSourceMapBox);
    myJsSourceMapBox = jsSourceMapBox;

    IntBox swfWidthBox = IntBox.create(DEFAULT_SWF_WIDTH);
    IntBox swfHeightBox = IntBox.create(DEFAULT_SWF_HEIGHT);
    IntBox swfFpsBox = IntBox.create(DEFAULT_SWF_FPS);
    TextBox swfColorBox = TextBox.create(DEFAULT_SWF_COLOR);
    swfColorBox.setVisibleLength(7);
    TextBox swfVersionBox = TextBox.create();
    swfVersionBox.setVisibleLength(4);
    HorizontalLayout swfRow = HorizontalLayout.create();
    swfRow.add(swfWidthBox);
    swfRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.size.separator")));
    swfRow.add(swfHeightBox);
    swfRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.fps.label")));
    swfRow.add(swfFpsBox);
    swfRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.swf.color.label")));
    swfRow.add(swfColorBox);
    swfRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.swf.version.label")));
    swfRow.add(swfVersionBox);
    Label swfLabel = Label.create(HaxeWizardBundle.messageValue("haxe.wizard.swf.header.label"));
    builder.addLabeled(swfLabel, swfRow);
    mySwfWidthBox = swfWidthBox;
    mySwfHeightBox = swfHeightBox;
    mySwfFpsBox = swfFpsBox;
    mySwfColorBox = swfColorBox;
    mySwfVersionBox = swfVersionBox;

    Runnable updateVisibility = () -> {
      HxmlTargetOption target = targetBox.getValueOrError();
      outputLabel.setVisible(target.hasOutput());
      outputBox.setVisible(target.hasOutput());
      boolean javaScript = target == HxmlTargetOption.JAVASCRIPT;
      jsSourceMapLabel.setVisible(javaScript);
      jsSourceMapBox.setVisible(javaScript);
      boolean flash = target == HxmlTargetOption.FLASH;
      swfLabel.setVisible(flash);
      swfRow.setVisible(flash);
    };
    updateVisibility.run();
    targetBox.addValueListener(event -> {
      HxmlTargetOption target = event.getValue();
      if (target != null && !myOutputEdited) {
        outputBox.setValue(target.getDefaultOutput(), false);
      }
      updateVisibility.run();
    });
  }

  @RequiredUIAccess
  @Override
  public void onStepLeave() {
    if (myTargetBox == null || myMainClassBox == null || myDceBox == null || myOutputBox == null || myJsSourceMapBox == null
      || mySwfWidthBox == null || mySwfHeightBox == null || mySwfFpsBox == null || mySwfColorBox == null || mySwfVersionBox == null) {
      return;
    }
    HxmlTargetOption target = myTargetBox.getValue();
    myTarget = target != null ? target : HxmlTargetOption.HASHLINK_VM;
    myMainClass = orDefault(myMainClassBox.getValue(), "Main");
    myDce = orDefault(myDceBox.getValue(), "std");
    myOutput = orDefault(myOutputBox.getValue(), myTarget.getDefaultOutput());
    myJsSourceMap = Boolean.TRUE.equals(myJsSourceMapBox.getValue());
    mySwfHeader = swfHeader(mySwfWidthBox.getValue(), mySwfHeightBox.getValue(), mySwfFpsBox.getValue(), mySwfColorBox.getValue());
    String version = orDefault(mySwfVersionBox.getValue(), "");
    mySwfVersion = SWF_VERSION.matcher(version).matches() ? version : "";
  }

  /**
   * The {@code width:height:fps:color} stage header; input the compiler would
   * reject falls back to each field's default.
   */
  private static String swfHeader(@Nullable Integer width, @Nullable Integer height, @Nullable Integer fps, @Nullable String colorText) {
    String color = orDefault(colorText, DEFAULT_SWF_COLOR);
    if (!SWF_COLOR.matcher(color).matches()) {
      color = DEFAULT_SWF_COLOR;
    }
    return orDefault(width, DEFAULT_SWF_WIDTH) + ":" + orDefault(height, DEFAULT_SWF_HEIGHT) + ":" + orDefault(fps, DEFAULT_SWF_FPS) + ":" + color;
  }

  @Override
  public Output generate(Project project, String projectName) {
    boolean flash = myTarget == HxmlTargetOption.FLASH;
    HaxeTemplateFiles.HxmlSpec spec = new HaxeTemplateFiles.HxmlSpec(myTarget,
                                                                     myMainClass,
                                                                     myOutput,
                                                                     myDce,
                                                                     myJsSourceMap,
                                                                     mySwfVersion,
                                                                     flash ? mySwfHeader : "");
    Map<String, String> files = new LinkedHashMap<>();
    files.put(HaxeTemplateFiles.SOURCE_DIR + "/" + myMainClass + ".hx", HaxeTemplateFiles.starterMainHx(project, myMainClass));
    files.put(BUILD_FILE_NAME, HaxeTemplateFiles.hxml(project, spec));
    return new Output(files, BUILD_FILE_NAME, null);
  }
}
