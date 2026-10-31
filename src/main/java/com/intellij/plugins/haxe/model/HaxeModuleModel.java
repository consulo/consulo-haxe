package com.intellij.plugins.haxe.model;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;
import com.intellij.plugins.haxe.util.HaxeNamedSubComponentUtil;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.util.collection.ContainerUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class HaxeModuleModel implements HaxeCommonMembersModel {

  public final HaxeModule module;

  private FullyQualifiedInfo myQualifiedInfo;

  public HaxeModuleModel(HaxeModule module) {
    this.module = module;
  }

  @Override
  public List<HaxeModel> getExposedMembers() {
      List<HaxeModel> list = new ArrayList<>();
      for (HaxeNamedComponent component : HaxeNamedSubComponentUtil.getNamedComponentsInModule(module)) {
          if (component instanceof HaxeModelTarget haxeModelTarget) {
              HaxeModel model = haxeModelTarget.getModel();
              list.add(model);
          }
      }
      return list;
  }

  private ArrayList<HaxeModel> findFieldsAndMethods() {
    ArrayList<HaxeModel> members = new ArrayList<>();
    List<? extends HaxeNamedComponent> namedComponents = getChildrenOfAnyType(module, HaxeModuleFieldDeclaration.class, HaxeModuleMethodDeclaration.class);
    for (HaxeNamedComponent declaration : namedComponents) {
      if (declaration instanceof HaxeModuleFieldDeclaration fieldDeclaration) {
          members.add(fieldDeclaration.getModel());
      } else if (declaration instanceof HaxeModuleMethodDeclaration methodDeclaration) {
          members.add(methodDeclaration.getModel());
      }
    }
    return members;
  }

  @Override
  public String getName() {
    return getShortName();
  }

  public String getShortName() {
    PsiFile containingFile = module.getContainingFile();
    String fileName = containingFile.getName();
    if(fileName.endsWith(".hx")) {
      // Note that we trim to the first instance if '.'
      // this is because haxe allow target name as part of
      // file name, ex. "myModule.swf.hx"
      fileName = fileName.substring(0, fileName.indexOf('.'));
    }
    return fileName;
  }

  public String getQName() {
    String packageName = getPackageName();
    if(packageName.isEmpty()) return  getName();
    return packageName + "." + getName();
  }

  public String getPackageName() {
    HaxePackageStatement type = PsiTreeUtil.getStubChildOfType(module.getContainingFile(), HaxePackageStatement.class);
    if (type == null) return ""; // no package statement is either an error or just root/default
    return type.getPackageName();
  }

  @Override
  public PsiElement getBasePsi() {
    return module;
  }

  @Override
  public HaxeExposableModel getExhibitor() {
    return HaxeFileModel.fromElement(module.getContainingFile());
  }

  @Override
  public @Nullable FullyQualifiedInfo getQualifiedInfo() {
    if (myQualifiedInfo == null) {
      HaxeExposableModel exhibitor = getExhibitor();
      if (exhibitor != null) {
        FullyQualifiedInfo containerInfo = exhibitor.getQualifiedInfo();
        if (containerInfo != null) {
          myQualifiedInfo = new FullyQualifiedInfo(containerInfo.packageName, containerInfo.moduleName, null, null);
        }
      }
    }
    return myQualifiedInfo;
  }

  @Override
  public boolean isValid() {
    return module.isValid();
  }

  public HaxeMethodModel getMethod(String name, @Nullable HaxeGenericResolver resolver) {
    if(name == null) return null;
    List<HaxeNamedComponent> components = getAllHaxeNamedComponents(HaxeComponentType.METHOD);
    HaxeNamedComponent match = ContainerUtil.find(components, component -> name.equals(component.getName()));
    if (match == null) return null;
    return (HaxeMethodModel)HaxeBaseMemberModel.fromPsi(match);

  }
  @Override
  public HaxeFieldModel getField(String name, @Nullable HaxeGenericResolver resolver) {
    if(name == null) return null;
    List<HaxeNamedComponent> components = getAllHaxeNamedComponents(HaxeComponentType.FIELD );
    HaxeNamedComponent match = ContainerUtil.find(components, component -> name.equals(component.getName()));
    if (match == null) return null;
    return (HaxeFieldModel)HaxeBaseMemberModel.fromPsi(match);
  }

  public HaxeBaseMemberModel getMember(String name, @Nullable HaxeGenericResolver resolver) {
    if(name == null) return null;
    final List<HaxeNamedComponent> allNamedComponents = HaxeNamedSubComponentUtil.getNamedComponentsInModule(module);
    HaxeNamedComponent match = ContainerUtil.find(allNamedComponents, component -> Objects.equals(name, component.getName()));
    if (match == null) return null;
    return HaxeBaseMemberModel.fromPsi(match);
  }

  @Nullable
  public HaxeClassModel getClass(String name) {
    if(name == null) return null;
    List<HaxeNamedComponent> allNamedComponents = HaxeNamedSubComponentUtil.getNamedComponentsInModule(module);
    HaxeNamedComponent match = ContainerUtil.find(allNamedComponents, component -> Objects.equals(name, component.getName()));
    if (match  instanceof HaxeClass haxeClass) return haxeClass.getModel();
    return null;
  }
  public List<HaxeClassModel> getClasses() {
      List<HaxeClassModel> list = new ArrayList<>();
    List<HaxeNamedComponent> namedComponentsInModule = HaxeNamedSubComponentUtil.getNamedComponentsInModule(module);
    for (HaxeNamedComponent namedComponent : namedComponentsInModule) {
          if (namedComponent instanceof HaxeClass haxeClass) {
            list.add(haxeClass.getModel());
          }
      }
      return list;
  }


  public List<HaxeNamedComponent>getAllHaxeNamedComponents(HaxeComponentType componentType) {
    final List<HaxeNamedComponent> allNamedComponents = HaxeNamedSubComponentUtil.getNamedComponentsInModule(module);
    return HaxeNamedSubComponentUtil.filterNamedComponentsByType(allNamedComponents, componentType);
  }

  @Nullable
    public HaxeClassModel getMainClass() {
        return getClass(getName());
    }

  // Consulo: PsiTreeUtil#getChildrenOfAnyType is not available
  @SafeVarargs
  private static <T extends PsiElement> List<T> getChildrenOfAnyType(@Nullable PsiElement element, Class<? extends T>... classes) {
    List<T> result = new ArrayList<>();
    if (element == null) return result;
    for (PsiElement child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
      if (PsiTreeUtil.instanceOf(child, classes)) {
        @SuppressWarnings("unchecked") T t = (T)child;
        result.add(t);
      }
    }
    return result;
  }
}
