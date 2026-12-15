package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import consulo.project.Project;
import consulo.ui.ComboBox;
import consulo.ui.Label;
import consulo.ui.TextBox;
import consulo.ui.annotation.RequiredUIAccess;
import consulo.ui.layout.HorizontalLayout;
import consulo.ui.util.FormBuilder;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Haxelib library project: the manifest form covers every field the bundled
 * haxelib.json schema REQUIRES (name, license, version, releasenote,
 * contributors - all defaulted so the generated manifest is always valid)
 * plus the useful optionals; classPath is fixed to the src folder. The
 * library name follows the project name unless entered.
 */
public final class HaxelibTemplateForm extends HaxeTemplateForm {
  private static final String BUILD_FILE_NAME = "dev.hxml";
  private static final String DEFAULT_VERSION = "0.0.1";

  // the license values the haxelib.json schema accepts
  private static final List<String> LICENSES = List.of("MIT", "Apache", "BSD", "GPL", "LGPL", "Public");

  private @Nullable TextBox myNameBox;
  private @Nullable ComboBox<String> myLicenseBox;
  private @Nullable TextBox myVersionBox;
  private @Nullable TextBox myDescriptionBox;
  private @Nullable TextBox myUrlBox;
  private @Nullable TextBox myTagsBox;
  private @Nullable TextBox myContributorsBox;
  private @Nullable TextBox myReleaseNoteBox;

  // snapshot taken when the step is left
  private @Nullable String myName;
  private String myLicense = "MIT";
  private String myVersion = DEFAULT_VERSION;
  private String myDescription = "";
  private String myUrl = "";
  private List<String> myTags = List.of();
  private List<String> myContributors = List.of();
  private String myReleaseNote = "";

  @RequiredUIAccess
  @Override
  public void extend(FormBuilder builder) {
    // Consulo: no shared wizard property graph - an empty name follows the project name
    TextBox nameBox = TextBox.create();
    nameBox.setPlaceholder(HaxeWizardBundle.messageValue("haxe.wizard.follows.project.name"));
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.name.label"), nameBox);
    myNameBox = nameBox;

    ComboBox<String> licenseBox = ComboBox.create(LICENSES);
    licenseBox.setValue("MIT");
    TextBox versionBox = TextBox.create(DEFAULT_VERSION);
    versionBox.setVisibleLength(8);
    HorizontalLayout licenseRow = HorizontalLayout.create();
    licenseRow.add(licenseBox);
    licenseRow.add(Label.create(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.version.label")));
    licenseRow.add(versionBox);
    builder.addLabeled(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.license.label"), licenseRow);
    myLicenseBox = licenseBox;
    myVersionBox = versionBox;

    myDescriptionBox = addText(builder, "haxe.wizard.haxelib.description.label");
    myUrlBox = addText(builder, "haxe.wizard.haxelib.url.label");

    TextBox tagsBox = addText(builder, "haxe.wizard.haxelib.tags.label");
    tagsBox.setPlaceholder(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.list.comment"));
    myTagsBox = tagsBox;

    TextBox contributorsBox = addText(builder, "haxe.wizard.haxelib.contributors.label");
    contributorsBox.setPlaceholder(HaxeWizardBundle.messageValue("haxe.wizard.haxelib.list.comment"));
    myContributorsBox = contributorsBox;

    TextBox releaseNoteBox = addText(builder, "haxe.wizard.haxelib.releasenote.label");
    releaseNoteBox.setValue(HaxeWizardBundle.message("haxe.wizard.haxelib.releasenote.default"));
    myReleaseNoteBox = releaseNoteBox;
  }

  @RequiredUIAccess
  private static TextBox addText(FormBuilder builder, String labelKey) {
    TextBox textBox = TextBox.create();
    builder.addLabeled(HaxeWizardBundle.messageValue(labelKey), textBox);
    return textBox;
  }

  @RequiredUIAccess
  @Override
  public void onStepLeave() {
    if (myNameBox == null || myLicenseBox == null || myVersionBox == null || myDescriptionBox == null || myUrlBox == null
      || myTagsBox == null || myContributorsBox == null || myReleaseNoteBox == null) {
      return;
    }
    myName = myNameBox.getValue();
    myLicense = orDefault(myLicenseBox.getValue(), "MIT");
    myVersion = orDefault(myVersionBox.getValue(), DEFAULT_VERSION);
    myDescription = orDefault(myDescriptionBox.getValue(), "");
    myUrl = orDefault(myUrlBox.getValue(), "");
    myTags = splitList(myTagsBox.getValue());
    myContributors = splitList(myContributorsBox.getValue());
    myReleaseNote = orDefault(myReleaseNoteBox.getValue(), "");
  }

  @Override
  public Output generate(Project project, String projectName) {
    String libName = orDefault(myName, orDefault(projectName, "mylib"));
    String className = HaxeTemplateFiles.haxelibClassNameOf(libName);
    String manifest = HaxeTemplateFiles.haxelibJson(project,
                                                    libName,
                                                    myLicense,
                                                    myVersion,
                                                    myDescription,
                                                    myUrl,
                                                    myTags,
                                                    myContributors,
                                                    myReleaseNote);

    Map<String, String> files = new LinkedHashMap<>();
    files.put("haxelib.json", manifest);
    files.put(HaxeTemplateFiles.SOURCE_DIR + "/" + className + ".hx", HaxeTemplateFiles.haxelibStarterClass(project, className));
    files.put(BUILD_FILE_NAME, HaxeTemplateFiles.haxelibDevHxml(project, className));
    // dev.hxml as the active build file gives the library compiler
    // completion and diagnostics from the start
    return new Output(files, BUILD_FILE_NAME, null);
  }

  private static List<String> splitList(@Nullable String raw) {
    List<String> result = new ArrayList<>();
    if (raw == null) {
      return result;
    }
    for (String item : raw.split(",")) {
      String trimmed = item.trim();
      if (!trimmed.isEmpty()) {
        result.add(trimmed);
      }
    }
    return result;
  }
}
