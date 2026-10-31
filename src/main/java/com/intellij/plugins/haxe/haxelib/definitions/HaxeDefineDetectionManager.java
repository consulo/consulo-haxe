package com.intellij.plugins.haxe.haxelib.definitions;

import jakarta.inject.Inject;
import consulo.disposer.Disposable;
import consulo.application.ApplicationManager;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import consulo.project.Project;
import consulo.content.bundle.Sdk;
import consulo.module.content.ModuleRootManager;
import com.intellij.plugins.haxe.buildsystem.hxml.psi.HXMLFile;
import com.intellij.plugins.haxe.config.HaxeProjectSettings;
import com.intellij.plugins.haxe.config.HaxeTarget;
import com.intellij.plugins.haxe.haxelib.*;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlDefineValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlHaxedefValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlHaxelibValue;
import com.intellij.plugins.haxe.haxelib.definitions.tags.ProjectXmlUndefineValue;
import com.intellij.plugins.haxe.ide.module.HaxeModuleSettings;
import com.intellij.plugins.haxe.ide.module.HaxeModuleType;
import com.intellij.plugins.haxe.v2.buildtools.info.HaxeDefineContextService;
import consulo.xml.language.psi.XmlFile;
import lombok.CustomLog;

import java.util.*;

import static com.intellij.plugins.haxe.haxelib.definitions.HxmlDefinitionsUtil.findHxml;
import static com.intellij.plugins.haxe.haxelib.definitions.HxmlDefinitionsUtil.processHxml;
import static com.intellij.plugins.haxe.haxelib.definitions.ProjectXmlDefinitionsUtil.*;
import static com.intellij.plugins.haxe.lang.util.HaxeConditionalExpression.FLAG_DEFINE_VALUE;
import static java.util.function.Predicate.not;
import jakarta.inject.Singleton;
import consulo.annotation.component.ServiceImpl;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ComponentScope;
import consulo.haxe.module.extension.HaxeModuleExtension;


@CustomLog
@Singleton
@ServiceImpl
@ServiceAPI(ComponentScope.PROJECT)
public class HaxeDefineDetectionManager implements Disposable {

  static {
  }


  public static final Map<Module, Map<String, String>> moduleDefinitionsMap = new HashMap<>();

  public static HaxeDefineDetectionManager getInstance(Project project) {
    return project.getService(HaxeDefineDetectionManager.class);
  }

  private  Project myProject;
  @Inject
  public HaxeDefineDetectionManager(Project project) {
    myProject = project;
  }

  private static boolean isUnsetFlag(Map.Entry<String, String> entry) {
    return "*UNSET*".equalsIgnoreCase(entry.getValue());
  }

  public void removeDetectedDefinitions(Module module) {
    moduleDefinitionsMap.remove(module);
  }

  private void setDetectedDefinitions(Module module, Map<String, String> definitions) {
    moduleDefinitionsMap.put(module, definitions);
  }


  public Map<String, String> getAllDefinitions() {
    // v2 projects derive the context from the active build file; the legacy
    // detection below only sees HAXE_MODULE-type modules and returns nothing
    // for plain modules
    Map<String, String> v2Defines = HaxeDefineContextService.getInstance(myProject).getActiveDefines();
    if (v2Defines != null) return v2Defines;

    HashMap<String, String> map = new HashMap<>();
    HaxeProjectSettings instance = HaxeProjectSettings.getInstance(myProject);
    Map<String, String> projectUserDefineMap = instance.getUserCompilerDefinitionMap();

    // add user values
    projectUserDefineMap.entrySet()
      .stream()
      .filter(not(HaxeDefineDetectionManager::isUnsetFlag))
      .forEach( e -> map.put(e.getKey(), e.getValue()));

    if (instance.getAutoDetectDefinitions()) {

        // add  all auto detected values

        moduleDefinitionsMap.entrySet().stream()
          .filter(e -> e.getKey().getProject() == myProject)
          .map(Map.Entry::getValue)
          .flatMap(map1 -> map1.entrySet().stream())
          .filter(not(HaxeDefineDetectionManager::isUnsetFlag))
          .forEach( e -> map.put(e.getKey(), e.getValue()));

        //TODO move project defines to module level settings
        //HaxeModuleSettings moduleSettings = HaxeModuleSettings.getInstance(module);
        //HaxeTarget target = moduleSettings.getHaxeTarget();

      // remove any value marked with unset flag (*UNSET*)
      projectUserDefineMap.entrySet().stream()
        .filter(HaxeDefineDetectionManager::isUnsetFlag)
        .forEach( e -> map.remove(e.getKey()));

    }

    return map;
  }



  public void recalculateDefinitions(Project project) {
    Collection<Module> modules = HaxeModuleType.getHaxeModules(project);

    ApplicationManager.getApplication().runReadAction(() -> {
      for (Module module : modules) {
        Map<String, String> moduleDefines = recalculateDefinitionsForModule(module);
        setDetectedDefinitions(module, moduleDefines);
      }
    });
  }

  private static Map<String, String> recalculateDefinitionsForModule(Module module) {
    // Consulo: the module SDK belongs to the Haxe module extension
      Sdk sdk = ModuleUtilCore.getSdk(module, HaxeModuleExtension.class);

    // if we cant detect the SDK  we wont bother to do the rest as there might be SDK dependencies and dont want to do a bunch of null checks.
    if (sdk == null) return Map.of();

    Map<String, String> detectedDefines = new HashMap<>();
    HaxeModuleSettings settings = HaxeModuleSettings.getInstance(module);

    String versionString = sdk.getVersionString();
    if (versionString != null) detectedDefines.putAll(HaxeDefineContextService.compilerIdentityDefines(versionString));

    //TODO add and detect hashlink ? ("hl_ver") & neko?


    HaxeTarget target = settings.getCompilationTarget();
    // add default definitions for target
    detectedDefines.putAll(target.getDefines());

    // buildsystems
    switch (settings.getBuildConfiguration()) {
      case OPENFL -> {
        processOpenFlModule(module, settings, detectedDefines);
      }
      case NMML -> {
        proccessNmmlModule(module, settings, detectedDefines);
      }
      case HXML -> {
        proccessHxmlModule(module, settings, detectedDefines);
      }
      case CUSTOM -> {
        // TODO  read parameters from argument string

      }
    }

    return detectedDefines;
  }

  private static void proccessHxmlModule(Module module, HaxeModuleSettings settings, Map<String, String> detectedDefines) {
    HXMLFile hxml = findHxml(module, settings.getHxmlPath());
    processHxml(module, detectedDefines, hxml);
  }




  private static void proccessNmmlModule(Module module, HaxeModuleSettings settings, Map<String, String> detectedDefines) {
    String[] flags = settings.getNmeTarget().getFlags();
    Arrays.stream(flags).forEach(def -> detectedDefines.put(def, FLAG_DEFINE_VALUE));
    XmlFile projectXml = findProjectXml(module, settings.getNmmlPath());
    processProjectXml(module, detectedDefines, projectXml);
  }

  private static void processOpenFlModule(Module module, HaxeModuleSettings settings, Map<String, String> detectedDefines) {
    String[] flags = settings.getOpenFLTarget().getFlags();
    Arrays.stream(flags).forEach(def -> detectedDefines.put(def, FLAG_DEFINE_VALUE));
    XmlFile projectXml = findProjectXml(module, settings.getOpenFLPath());
    //todo look for include xml &  include xml in openfl lib
    processProjectXml(module, detectedDefines, projectXml);
  }

  private static void processProjectXml(Module module, Map<String, String> detectedDefines, XmlFile projectXml) {
    if (projectXml == null) return;

    //TODO rewrite to include <sections> and then parse its children (copy if/unless into children)

    List<ProjectXmlDefineValue> defines = getDefinesFromProjectXmlFile(projectXml);
    defines.forEach( value -> {
      if (value.getEnabled(detectedDefines)) {
        detectedDefines.put(value.getName(), FLAG_DEFINE_VALUE);
      }
    });
    List<ProjectXmlHaxedefValue> haxedef = getHaxeDefFromProjectXmlFile(projectXml);
    haxedef.forEach( value -> {
      if (value.getEnabled(detectedDefines)) {
        detectedDefines.put(value.getName(), FLAG_DEFINE_VALUE);
      }
    });

    List<ProjectXmlUndefineValue> undefines = getUndefinesFromProjectXmlFile(projectXml);
    undefines.forEach( value -> {
      if (value.getEnabled(detectedDefines)) {
        detectedDefines.put(value.getName(), "*UNSET*");
      }
    });

    ProjectLibraryCacheManager manager = HaxelibProjectUpdater.INSTANCE.getLibraryCacheManager(module);
    ModuleLibraryCache libraryManager = manager.getLibraryManager(module);

    List<ProjectXmlHaxelibValue> libs = getLibsFromProjectXmlFile(projectXml);
    libs.forEach( lib -> {
      if (lib.getEnabled(detectedDefines)) {
        detectedDefines.put(lib.getName(), Optional.ofNullable(lib.getVersion()).orElse(findVersion(lib.getName(), libraryManager)));
      }
    });
  }

  private static String findVersion(String name, ModuleLibraryCache manager) {
    HaxeLibrary library = manager.getLibrary(name, HaxelibSemVer.ANY_VERSION);
    if (library != null) {
      HaxelibSemVer version = library.getVersion();
      return version.toString();
    }else {
      // unknown version: the bare-flag value keeps the define active AND comparable
      return FLAG_DEFINE_VALUE;
    }
  }


  @Override
  public void dispose() {
    moduleDefinitionsMap.clear();
    myProject = null;
  }
}
