package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HaxeBuildFileType;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeTargetOptions;
import com.intellij.plugins.haxe.v2.buildtools.settings.HaxeTargetOptions.TargetChoice;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import consulo.ui.ComboBox;
import consulo.ui.IntBox;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.HorizontalLayout;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Lime / OpenFL / NME application project: target plus the common
 * project-file properties, defaults matching the frameworks' own templates.
 * The application name and package follow the project name unless entered.
 */
public final class LimeFamilyTemplateForm extends HaxeTemplateForm {

  public enum Flavor {
    LIME("lime", "project.xml", HaxeBuildFileType.LIME),
    OPENFL("openfl", "project.xml", HaxeBuildFileType.OPENFL),
    NME("nme", "project.nmml", HaxeBuildFileType.NMML);

    private final String myHaxelib;
    private final String myBuildFileName;
    private final HaxeBuildFileType myBuildFileType;

    Flavor(String haxelib, String buildFileName, HaxeBuildFileType buildFileType) {
      myHaxelib = haxelib;
      myBuildFileName = buildFileName;
      myBuildFileType = buildFileType;
    }
  }

  private static final int DEFAULT_WIDTH = 1280;
  private static final int DEFAULT_HEIGHT = 720;
  private static final int DEFAULT_FPS = 60;

  private final Flavor myFlavor;

  private @Nullable ComboBox<TargetChoice> myTargetBox;
  private @Nullable TextBox myTitleBox;
  private @Nullable TextBox myPackageBox;
  private @Nullable IntBox myWidthBox;
  private @Nullable IntBox myHeightBox;
  private @Nullable IntBox myFpsBox;

  // snapshot taken when the step is left
  private @Nullable String myTargetId;
  private @Nullable String myTitle;
  private @Nullable String myPackage;
  private int myWidth = DEFAULT_WIDTH;
  private int myHeight = DEFAULT_HEIGHT;
  private int myFps = DEFAULT_FPS;

  public LimeFamilyTemplateForm(Flavor flavor) {
    myFlavor = flavor;
  }

  @RequiredUIAccess
  @Override
  public void extend(FormBuilder builder) {
    // each build system's CONFIGURED target list (Settings | Haxe | Frameworks)
    // is the single source - the tool window's target selector offers the same
    List<TargetChoice> targets = HaxeTargetOptions.choicesFor(myFlavor.myBuildFileType);
    ComboBox<TargetChoice> targetBox = ComboBox.create(targets);
    targetBox.setTextRenderer(choice -> choice == null ? LocalizeValue.empty() : LocalizeValue.of(choice.displayName()));
    // the framework's declared default target - reordering the configured list must not change it
    String defaultId = HaxeTargetOptions.defaultChoice(myFlavor.myBuildFileType).id();
    targetBox.selectFirst();
    targetBox.setValueByCondition(choice -> choice.id().equals(defaultId));
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.target.label"), targetBox);
    myTargetBox = targetBox;

    // Consulo: no shared wizard property graph - an empty field follows the project name
    TextBox titleBox = TextBox.create();
    titleBox.setPlaceholder(HaxeWizardBundle.messageValue("haxe.wizard.follows.project.name"));
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.app.title.label"), titleBox);
    myTitleBox = titleBox;

    TextBox packageBox = TextBox.create();
    packageBox.setPlaceholder(HaxeWizardBundle.messageValue("haxe.wizard.app.package.placeholder"));
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.app.package.label"), packageBox);
    myPackageBox = packageBox;

    IntBox widthBox = IntBox.create(DEFAULT_WIDTH);
    IntBox heightBox = IntBox.create(DEFAULT_HEIGHT);
    IntBox fpsBox = IntBox.create(DEFAULT_FPS);
    HorizontalLayout windowRow = HorizontalLayout.create();
    windowRow.add(widthBox);
    windowRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.size.separator")));
    windowRow.add(heightBox);
    windowRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.fps.label")));
    windowRow.add(fpsBox);
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.window.label"), windowRow);
    myWidthBox = widthBox;
    myHeightBox = heightBox;
    myFpsBox = fpsBox;
  }

  @RequiredUIAccess
  @Override
  public void onStepLeave() {
    if (myTargetBox == null || myTitleBox == null || myPackageBox == null || myWidthBox == null || myHeightBox == null || myFpsBox == null) {
      return;
    }
    TargetChoice target = myTargetBox.getValue();
    myTargetId = target != null ? target.id() : null;
    myTitle = myTitleBox.getValue();
    myPackage = myPackageBox.getValue();
    myWidth = orDefault(myWidthBox.getValue(), DEFAULT_WIDTH);
    myHeight = orDefault(myHeightBox.getValue(), DEFAULT_HEIGHT);
    myFps = orDefault(myFpsBox.getValue(), DEFAULT_FPS);
  }

  @Override
  public Output generate(Project project, String projectName) {
    String title = orDefault(myTitle, orDefault(projectName, "App"));
    String pkg = orDefault(myPackage, defaultPackage(projectName));

    String projectFile = myFlavor == Flavor.NME
      ? HaxeTemplateFiles.nmmlProjectXml(project, title, pkg, myWidth, myHeight, myFps)
      : HaxeTemplateFiles.limeProjectXml(project, myFlavor.myHaxelib, title, pkg, myWidth, myHeight, myFps);
    String mainHx = switch (myFlavor) {
      case LIME -> HaxeTemplateFiles.limeMainHx(project);
      case OPENFL -> HaxeTemplateFiles.openflMainHx(project);
      case NME -> HaxeTemplateFiles.nmeMainHx(project);
    };
    Map<String, String> files = new LinkedHashMap<>();
    files.put(myFlavor.myBuildFileName, projectFile);
    files.put(HaxeTemplateFiles.SOURCE_DIR + "/Main.hx", mainHx);
    return new Output(files, myFlavor.myBuildFileName, myTargetId);
  }

  private static String defaultPackage(String projectName) {
    StringBuilder name = new StringBuilder();
    for (char c : projectName.toLowerCase(Locale.ROOT).toCharArray()) {
      if (Character.isLetterOrDigit(c)) {
        name.append(c);
      }
    }
    return "com.example." + (name.isEmpty() ? "app" : name);
  }
}
