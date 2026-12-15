package com.intellij.plugins.haxe.v2.wizard;

import com.intellij.plugins.haxe.HaxeWizardBundle;
import com.intellij.plugins.haxe.v2.buildsystem.HxmlFileParser;
import consulo.fileTemplate.FileTemplateManager;
import consulo.localize.LocalizeValue;
import consulo.project.Project;
import org.jspecify.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Renders the project-generator files from the file templates in
 * {@code fileTemplates/j2ee/Haxe Project *.ft} (user-customizable under
 * Settings | File and Code Templates). Code owns the CONDITIONAL assembly
 * (which lines a target needs, escaping); the templates own the file shapes.
 */
public final class HaxeTemplateFiles {

  public static final String SOURCE_DIR = "src";

  private HaxeTemplateFiles() {
  }

  /**
   * The hxml targets the plain-project template offers, with the output flag
   * and default output each target's manual page prescribes. HashLink is TWO
   * entries because the output EXTENSION selects the compilation mode: a
   * {@code .hl} file is VM bytecode, a {@code .c} file switches the
   * generator to HL/C sources. The legacy source-generating targets carry
   * the support library the compiler requires for them.
   */
  public enum HxmlTargetOption {
    HASHLINK_VM("haxe.wizard.hxml.target.hashlink.vm", "--hl", "out/app.hl", null),
    HASHLINK_C("haxe.wizard.hxml.target.hashlink.c", "--hl", "out/c/main.c", null),
    JAVASCRIPT("haxe.wizard.hxml.target.javascript", "--js", "out/app.js", null),
    NEKO("haxe.wizard.hxml.target.neko", "--neko", "out/app.n", null),
    CPP("haxe.wizard.hxml.target.cpp", "--cpp", "out/cpp", null),
    JVM("haxe.wizard.hxml.target.jvm", "--jvm", "out/app.jar", null),
    JAVA_LEGACY("haxe.wizard.hxml.target.java", "--java", "out/java", "hxjava"),
    CSHARP("haxe.wizard.hxml.target.csharp", "--cs", "out/cs", "hxcs"),
    PHP("haxe.wizard.hxml.target.php", "--php", "out/php", null),
    PYTHON("haxe.wizard.hxml.target.python", "--python", "out/app.py", null),
    LUA("haxe.wizard.hxml.target.lua", "--lua", "out/app.lua", null),
    FLASH("haxe.wizard.hxml.target.flash", "--swf", "out/app.swf", null),
    INTERP("haxe.wizard.hxml.target.interp", HxmlFileParser.INTERP_FLAG, "", null);

    private final String myLabelKey;
    private final String myOutputFlag;
    private final String myDefaultOutput;
    private final @Nullable String myLib;

    HxmlTargetOption(String labelKey, String outputFlag, String defaultOutput, @Nullable String lib) {
      myLabelKey = labelKey;
      myOutputFlag = outputFlag;
      myDefaultOutput = defaultOutput;
      myLib = lib;
    }

    public String getDefaultOutput() {
      return myDefaultOutput;
    }

    public @Nullable String getLib() {
      return myLib;
    }

    /** Whether the target writes anything - the interpreter runs the program instead. */
    public boolean hasOutput() {
      return !myDefaultOutput.isEmpty();
    }

    public String outputLine(String output) {
      return hasOutput() ? myOutputFlag + " " + output : myOutputFlag;
    }

    public LocalizeValue getDisplayName() {
      return HaxeWizardBundle.messageValue(myLabelKey);
    }
  }

  /**
   * Everything the HXML template form collects. {@code swfHeader} arrives
   * preassembled ({@code width:height:fps:color}) - the form owns the four
   * fields, the assembly here only places the line.
   */
  public record HxmlSpec(HxmlTargetOption target,
                         String mainClass,
                         String output,
                         String dce,
                         boolean jsSourceMap,
                         String swfVersion,
                         String swfHeader) {
  }

  public static String starterMainHx(Project project, String className) {
    return render(project, "Haxe Project Main", Map.of("MAIN_CLASS", className));
  }

  public static String hxml(Project project, HxmlSpec spec) {
    String lib = spec.target().getLib();
    String libLine = lib != null ? "-lib " + lib + "\n" : "";
    StringBuilder extras = new StringBuilder();
    if (spec.target() == HxmlTargetOption.JAVASCRIPT && spec.jsSourceMap()) {
      extras.append("\n-D source-map");
    }
    if (spec.target() == HxmlTargetOption.FLASH) {
      if (!spec.swfVersion().isBlank()) {
        extras.append("\n--swf-version ").append(spec.swfVersion());
      }
      if (!spec.swfHeader().isBlank()) {
        extras.append("\n--swf-header ").append(spec.swfHeader());
      }
    }
    return render(project, "Haxe Project Build", Map.of(
      "MAIN_CLASS", spec.mainClass(),
      "LIB_LINE", libLine,
      "DCE", spec.dce(),
      "OUTPUT_LINE", spec.target().outputLine(spec.output()),
      "EXTRA_LINES", extras.toString()));
  }

  /** project.xml for lime or openfl ("haxelib" decides which framework the file pulls in). */
  public static String limeProjectXml(Project project, String haxelib, String title, String pkg, int width, int height, int fps) {
    Map<String, String> variables = appVariables(title, pkg, width, height, fps);
    variables.put("HAXELIB", haxelib);
    return render(project, "Haxe Project Lime", variables);
  }

  /** project.nmml for NME. */
  public static String nmmlProjectXml(Project project, String title, String pkg, int width, int height, int fps) {
    return render(project, "Haxe Project NME", appVariables(title, pkg, width, height, fps));
  }

  /** The application variables the lime-family project templates share. */
  private static Map<String, String> appVariables(String title, String pkg, int width, int height, int fps) {
    Map<String, String> variables = new LinkedHashMap<>();
    variables.put("TITLE", xml(title));
    variables.put("PACKAGE", xml(pkg));
    variables.put("FILE", xml(fileNameOf(title)));
    variables.put("WIDTH", Integer.toString(width));
    variables.put("HEIGHT", Integer.toString(height));
    variables.put("FPS", Integer.toString(fps));
    return variables;
  }

  public static String limeMainHx(Project project) {
    return render(project, "Haxe Project Lime Main", Map.of());
  }

  public static String openflMainHx(Project project) {
    return render(project, "Haxe Project OpenFL Main", Map.of());
  }

  public static String nmeMainHx(Project project) {
    return render(project, "Haxe Project NME Main", Map.of());
  }

  /**
   * haxelib.json carrying every field the bundled schema REQUIRES (name,
   * license, releasenote, contributors, version) plus the useful optionals;
   * classPath is fixed to the template's source folder.
   */
  public static String haxelibJson(Project project,
                                   String name,
                                   String license,
                                   String version,
                                   String description,
                                   String url,
                                   List<String> tags,
                                   List<String> contributors,
                                   String releasenote) {
    Map<String, String> variables = new LinkedHashMap<>();
    variables.put("NAME", json(name));
    variables.put("URL", json(url));
    variables.put("LICENSE", json(license));
    variables.put("TAGS", jsonList(tags));
    variables.put("DESCRIPTION", json(description));
    variables.put("VERSION", json(version));
    variables.put("RELEASENOTE", json(releasenote));
    variables.put("CONTRIBUTORS", jsonList(contributors));
    return render(project, "Haxe Project Haxelib", variables);
  }

  /**
   * The library's development hxml: gives the IDE a build context (compiler
   * completion, diagnostics, the compilation server) without producing any
   * artifact. Libraries have no -main, so the starter class is listed as an
   * explicit compile root - a bare module name in hxml - which is what makes
   * the compiler actually type the library.
   */
  public static String haxelibDevHxml(Project project, String rootClassName) {
    return render(project, "Haxe Project Dev", Map.of("ROOT_CLASS", rootClassName));
  }

  /** A starter class named after the library. */
  public static String haxelibStarterClass(Project project, String className) {
    return render(project, "Haxe Project Haxelib Class", Map.of("CLASS_NAME", className));
  }

  /** The library's class name: capitalized, non-identifier chars stripped. */
  public static String haxelibClassNameOf(String libName) {
    String filtered = filter(libName, false);
    if (filtered.isEmpty()) {
      return "Lib";
    }
    return Character.toUpperCase(filtered.charAt(0)) + filtered.substring(1);
  }

  /**
   * Plain {@code ${VAR}} substitution over the template's raw text - the
   * project templates use no Velocity features, and skipping the engine
   * keeps hxml {@code #} comment lines literal (Velocity would parse them).
   */
  private static String render(Project project, String templateName, Map<String, String> variables) {
    String text = FileTemplateManager.getInstance(project).getJ2eeTemplate(templateName).getText();
    text = text.replace("${SOURCE_DIR}", SOURCE_DIR);
    for (Map.Entry<String, String> variable : variables.entrySet()) {
      text = text.replace("${" + variable.getKey() + "}", variable.getValue());
    }
    return text;
  }

  private static String fileNameOf(String title) {
    String filtered = filter(title, true);
    return filtered.isEmpty() ? "App" : filtered;
  }

  /** Letters, digits and '_' (and '-' when {@code allowDash}). */
  private static String filter(String text, boolean allowDash) {
    StringBuilder builder = new StringBuilder();
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      if (Character.isLetterOrDigit(c) || c == '_' || allowDash && c == '-') {
        builder.append(c);
      }
    }
    return builder.toString();
  }

  private static String xml(String value) {
    return value
      .replace("&", "&amp;")
      .replace("<", "&lt;")
      .replace(">", "&gt;")
      .replace("\"", "&quot;");
  }

  private static String json(String value) {
    return value
      .replace("\\", "\\\\")
      .replace("\"", "\\\"");
  }

  private static String jsonList(List<String> values) {
    return values.stream().map(value -> "\"" + json(value) + "\"").collect(Collectors.joining(", "));
  }
}
