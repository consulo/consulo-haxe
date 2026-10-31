/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 TiVo Inc.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2020 Eric Bishton
 * Copyright 2017-2018 Ilya Malanin
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.plugins.haxe.lang.psi.impl;

import consulo.language.ast.ASTNode;
import consulo.project.Project;
import consulo.util.lang.function.Condition;
import consulo.util.lang.Pair;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.stubs.stub.HaxeClassStub;
import com.intellij.plugins.haxe.metadata.psi.HaxeMeta;
import com.intellij.plugins.haxe.metadata.psi.impl.HaxeMetadataTypeName;
import com.intellij.plugins.haxe.model.*;
import com.intellij.plugins.haxe.model.type.HaxeGenericResolver;

import com.intellij.plugins.haxe.util.HaxeModuleVariants;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import com.intellij.plugins.haxe.util.HaxeNamedSubComponentUtil;
import consulo.language.psi.PsiComment;
import consulo.language.psi.PsiElement;
import consulo.language.psi.PsiFile;
import consulo.haxe.java.psi.InheritanceImplUtil;
import consulo.haxe.java.psi.PsiClassImplUtil;
import consulo.haxe.java.psi.PsiImplUtil;
import consulo.haxe.java.psi.PsiSuperMethodImplUtil;
import consulo.haxe.java.psi.PsiImmediateClassType;
import consulo.haxe.java.psi.ChildRole;
import consulo.haxe.java.psi.PsiTypeParameterListImpl;
import consulo.haxe.java.psi.PsiDocComment;
import com.intellij.psi.stubs.StubBuildCachedValuesManager;
import consulo.language.ast.IElementType;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.language.util.IncorrectOperationException;
import consulo.util.collection.ContainerUtil;
import lombok.CustomLog;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import consulo.haxe.java.psi.EmptySubstitutor;
import consulo.haxe.java.psi.HierarchicalMethodSignature;
import consulo.haxe.java.psi.PsiClass;
import consulo.haxe.java.psi.PsiClassInitializer;
import consulo.haxe.java.psi.PsiClassType;
import consulo.haxe.java.psi.PsiField;
import consulo.haxe.java.psi.PsiIdentifier;
import consulo.haxe.java.psi.PsiMethod;
import consulo.haxe.java.psi.PsiSubstitutor;
import consulo.haxe.java.psi.PsiTypeParameter;
import consulo.haxe.java.psi.PsiTypeParameterList;
import consulo.haxe.java.psi.JavaPsiFacade;
import consulo.haxe.java.psi.PsiElementFactory;
import consulo.language.psi.util.LanguageCachedValueUtil;
import consulo.language.psi.PsiPackage;

/**
 * @author: Fedor.Korotkov
 */
@CustomLog
public abstract class AbstractHaxePsiClass extends HaxeStubBasedNamedComponent<HaxeClassStub> implements HaxeClass {

  static {
    log.info("Loaded AbstractHaxePsiClass");
  }

  public AbstractHaxePsiClass(ASTNode node) {
    super(node);
  }

  public AbstractHaxePsiClass(HaxeClassStub stub, IElementType nodeType) {
    super(stub, nodeType);
  }

  @Override
  public HaxeNamedComponent getTypeComponent() {
    return this;
  }

  @Override
  public String getQualifiedName() {
    return LanguageCachedValueUtil.getCachedValue(this, () -> {
      return new CachedValueProvider.Result<>(getQualifiedName(false), this);
    });
  }

  // includes both module name and class name even if they are the same
  @Override
  public String getFullyQualifiedName() {
    if(StubBuildCachedValuesManager.isBuildingStubs()) {
      return  getQualifiedName(true);
    }
    return LanguageCachedValueUtil.getCachedValue(this, () -> {
      return new CachedValueProvider.Result<>(getQualifiedName(true), this);
    });
  }

  public String getQualifiedName(boolean alwaysIncludeModuleName) {

    HaxeClassStub stub = getGreenStub();
    if (stub != null) {
      return stub.getQualifiedName(alwaysIncludeModuleName);
    }
    return getQualifiedNameFallback(alwaysIncludeModuleName);
  }
  public String getQualifiedNameFallback(boolean alwaysIncludeModuleName) {

    String name = getName();
    if (getParent() == null) {
      return name == null ? "" : name;
    }

    if (name == null && this instanceof HaxeAnonymousType) {
      // restore name from parent
      final HaxeTypedefDeclaration typedefDecl = PsiTreeUtil.getStubOrPsiParentOfType(this, HaxeTypedefDeclaration.class);
      if (null != typedefDecl) {
        name = typedefDecl.getName();
      }
    }

    if(name == null) return "";

    PsiFile file = getContainingFile();

    String moduleName = HaxeModuleVariants.moduleNameOf(file);
    String packageName = HaxeResolveUtil.getPackageName(file);

    if (alwaysIncludeModuleName || isAncillaryClass(packageName, name, moduleName)) {
      packageName = HaxeResolveUtil.joinQName(packageName, moduleName);
    }

    return HaxeResolveUtil.joinQName(packageName, name);
  }

  private final AtomicReference<HaxeClassModel> _model = new AtomicReference<>();


  public HaxeClassModel getModel() {
    HaxeClassModel model = _model.get();
    if (model != null && model.isValid()) {
      return model;
    }
    HaxeClassModel newValue = createModel();
    if (_model.compareAndSet(null, newValue)) {
      return newValue;
    } else {
      return _model.get();
    }

  }
  private HaxeClassModel createModel() {
        // note HaxeGenericConstraintPartImpl implements anonymous interface so it must be first
        // this is a temp workaround until the class hierarchy and abstractClass can be replaced with more flexible interfaces
      switch (this) {
          case HaxeConstraintTypeListImpl constraintTypeList:
              return new HaxeConstraintTypeListModel(constraintTypeList);
          case HaxeAnonymousType anonymousType:
              return new HaxeAnonymousTypeModel(anonymousType);
          case HaxeEnumDeclaration enumDeclaration:
              return new HaxeEnumModelImpl(enumDeclaration);
          case HaxeExternClassDeclaration externClassDeclaration:
              return new HaxeExternClassModel(externClassDeclaration);
          case HaxeObjectLiteralImpl objectLiteral:
              return new HaxeObjectLiteralClassModel(objectLiteral);
          case HaxeGenericListPart genericListPart:
              return new HaxeGenericParamModel(genericListPart);
          case HaxeInterfaceDeclaration interfaceDeclaration:
              return new HaxeInterfaceModel(interfaceDeclaration);
          case HaxeAbstractTypeDeclaration abstractDeclaration:
              if (abstractDeclaration.isEnum()) {
                  return new HaxeAbstractEnumModel(abstractDeclaration);
              } else {
                  return new HaxeAbstractClassModel(abstractDeclaration);
              }
          default:
              return new HaxeClassModel(this);
      }
  }

  // check if class is declared inside haxe module `MyClass.MySupportType`
  private boolean isAncillaryClass(String packageName, String name, String fileName) {
    // if file name matches type name
    if (fileName.equals(name)) {
      return false;
    }
    // if StdTypes
    if (packageName.isEmpty() && fileName.equals("StdTypes")) {
      return false;
    }
    // ignore if starts with lowercase (should also cover "unknown")
    if(name.isEmpty() || Character.isLowerCase(name.charAt(0))) {
      return false;
    }
    // file contains valid type declaration
    return HaxeResolveUtil.findComponentDeclaration(getContainingFile(), name) != null;
  }


  @Override
  public boolean isAbstractType() {
    return (this instanceof HaxeAbstractTypeDeclaration);
  }
  public boolean isObjectLiteralType() {
    return (this instanceof HaxeObjectLiteral);
  }


  @Override
  public boolean isInterface() {
    return getComponentType() == HaxeComponentType.INTERFACE;
  }
  @Override
  public boolean isTypeDef() {
    return  getComponentType()  == HaxeComponentType.TYPEDEF;
  }
  @Override
  public boolean isAnonymousType() {
    return  false;
  }

  public boolean isTypeParameter() {
    return  false;
  }

  @Override
  public boolean isDynamic() {
    return false;
  }


  @Override
  public List<HaxeType> getHaxeExtendsList() {
    return HaxeResolveUtil.findExtendsList(PsiTreeUtil.getStubChildOfType(this, HaxeInheritList.class));
  }

  @Override
  public List<HaxeType> getHaxeImplementsList() {
    return HaxeResolveUtil.getImplementsList(PsiTreeUtil.getStubChildOfType(this, HaxeInheritList.class));
  }

  public @Nullable HaxeInheritList getHaxeImplementsListPsi() {
    return PsiTreeUtil.getStubChildOfType(this, HaxeInheritList.class);
  }

  @Override
  public PsiElement add(PsiElement element) throws IncorrectOperationException {
    return super.add(element);
  }

  private static List<HaxeMethod> getHaxeMethodsSelfCached(HaxeClass haxeClass) {
    return LanguageCachedValueUtil.getCachedValue(haxeClass, () -> {
      final List<HaxeNamedComponent> classMembers = HaxeNamedSubComponentUtil.getNamedSubComponentsFromClassType(haxeClass);
      final List<HaxeNamedComponent> methods = HaxeNamedSubComponentUtil.filterNamedComponentsByType(classMembers, HaxeComponentType.METHOD);
      final List<HaxeMethod> result = new ArrayList<>();
      for (HaxeNamedComponent method : methods) {
        result.add((HaxeMethod) method);
      }
      return new CachedValueProvider.Result<>(result, haxeClass);
    });
  }

  @Override
  public List<HaxeMethod> getHaxeMethodsSelf(@Nullable HaxeGenericResolver resolver) {
    return getHaxeMethodsSelfCached(this);
  }

  private static List<HaxeNamedComponent> getHaxeFieldsSelfCached(HaxeClass haxeClass) {
    return LanguageCachedValueUtil.getCachedValue(haxeClass, () -> {
      final List<HaxeNamedComponent> result = HaxeNamedSubComponentUtil.getNamedSubComponents(haxeClass, false);
      List<HaxeNamedComponent> components = HaxeNamedSubComponentUtil.filterNamedComponentsByType(result, HaxeComponentType.FIELD);
      return new CachedValueProvider.Result<>(components, haxeClass);
    });
  }

  @Override
  public List<HaxeNamedComponent> getHaxeFieldsSelf(@Nullable HaxeGenericResolver resolver) {
    return getHaxeFieldsSelfCached(this);
  }

  @Override
  public List<HaxeFieldDeclaration> getFieldSelf(@Nullable HaxeGenericResolver resolver) {
    return HaxeResolveUtil.getClassVarDeclarations(this);
  }

  @Nullable
  @Override
  public HaxeNamedComponent findHaxeFieldByName(final String name, @Nullable HaxeGenericResolver resolver) {
    List<HaxeNamedComponent> all = getHaxeFieldAll(HaxeComponentType.INTERFACE);
    return ContainerUtil.find(all, component -> name.equals(component.getName()));
  }



  @Override
  public List<HaxeNamedComponent> findHaxeMethodByName(final String name, @Nullable HaxeGenericResolver resolver) {
    List<HaxeMethod> all = getHaxeMethodsAll(HaxeComponentType.INTERFACE);
    return ContainerUtil.findAll(all, component -> name.equals(component.getName()));
  }


  /** Optimized path to replace findHaxeMethod and findHaxeField when used together. */
  @Override
  public List<HaxeNamedComponent> findHaxeMemberByName(final String name, @Nullable HaxeGenericResolver resolver) {
    List<HaxeNamedComponent> namedSubComponents = HaxeNamedSubComponentUtil.getAllNamedSubComponentsInType(this, resolver);
    return ContainerUtil.findAll(namedSubComponents, component -> {
      HaxeComponentType type = component.getComponentType();
      return ((type == HaxeComponentType.FIELD || type == HaxeComponentType.METHOD) && name.equals(component.getName()));
    });
  }

  @Nullable
  @Override
  public HaxeNamedComponent findArrayAccessGetter(@Nullable HaxeGenericResolver resolver) {
    HaxeNamedComponent accessor = ContainerUtil.find(getHaxeMethodsSelf(resolver), new Condition<HaxeNamedComponent>() {
      @Override
      public boolean value(HaxeNamedComponent component) {
        if (component instanceof HaxeMethod method) {
          HaxeMethodModel model = method.getModel();
          return model != null && model.isArrayAccessor() && model.getParameterCount() == 1;
        }
        return false;
      }
    });
    // Maybe old style getter?
    if (null == accessor) {
      List<HaxeNamedComponent> methods = findHaxeMethodByName("__get", resolver);
      accessor = methods.isEmpty() ? null : methods.getFirst();
    }
    // maybe ArrayAccess interface for externs (see hackish workaround where findArrayAccessGetter is used)
    if (null == accessor) {
      if (this.isExtern()){
        Optional<HaxeType> arrayAccess = this.getHaxeImplementsList().stream()
          .filter(haxeType -> haxeType.getReferenceExpression().getQualifiedName().equals("ArrayAccess")).findFirst();
        if(arrayAccess.isPresent()) {
          return arrayAccess.get().getReferenceExpression().resolveHaxeClass().getHaxeClass();
        }
      }
    }
    return accessor;
  }
  @Nullable
  @Override
  public HaxeNamedComponent findArrayAccessSetter(@Nullable HaxeGenericResolver resolver) {
    HaxeNamedComponent accessor = ContainerUtil.find(getHaxeMethodsSelf(resolver), new Condition<HaxeNamedComponent>() {
      @Override
      public boolean value(HaxeNamedComponent component) {
        if (component instanceof HaxeMethod) {
          HaxeMethodModel model = ((HaxeMethod)component).getModel();
          return model != null && model.isArrayAccessor() && model.getParameterCount() == 2;
        }
        return false;
      }
    });
    // Maybe old style getter?
    if (null == accessor) {
      List<HaxeNamedComponent> methods = findHaxeMethodByName("__set", resolver);
      accessor = methods.isEmpty() ? null : methods.getFirst();
    }
    // maybe ArrayAccess interface for externs (see hackish workaround where findArrayAccessGetter is used)
    if (null == accessor) {
      if (this.isExtern()){
        Optional<HaxeType> arrayAccess = this.getHaxeImplementsList().stream()
          .filter(haxeType -> haxeType.getReferenceExpression().getQualifiedName().equals("ArrayAccess")).findFirst();
        if(arrayAccess.isPresent()) {
          return arrayAccess.get().getReferenceExpression().resolveHaxeClass().getHaxeClass();
        }
      }
    }
    return accessor;
  }

  @Override
  public HaxeGenericResolver getMemberResolver(HaxeGenericResolver resolver) {
    return resolver;
  }

  @Override
  public boolean isGeneric() {
    return getGenericParam() != null;
  }

  @Override
  public boolean isEnum() {
    if (getComponentType() == HaxeComponentType.ENUM) return true;
    if (isAbstractType()) {
      HaxeClassStub greenStub = getGreenStub();
      if(greenStub != null){
        return greenStub.isEnum() || greenStub.hasMetadata(HaxeClassStub.ENUM_META) == Boolean.TRUE;
      }else {
        return hasCompileTimeMeta(HaxeMeta.ENUM) ||
               ((HaxeAbstractTypeDeclaration)this).getAbstractClassType().getFirstChild().textMatches("enum");
      }
    }
    return false;
  }

  @Override
  public boolean hasMetadata(HaxeMetadataTypeName name, @Nullable Class<? extends HaxeMeta> metadataType) {
    HaxeClassStub stub = getStub();
    Boolean stubValue = stub == null ? null : stub.compileTimeMetadata(name, metadataType);
    return stubValue != null ? stubValue : super.hasMetadata(name, metadataType);
  }

  @Override
  public boolean isAnnotationType() {
    /* both: annotation & typedef in haxe are treated as typedef! */
    return (getComponentType() == HaxeComponentType.TYPEDEF);
  }

  @Override
  public boolean isDeprecated() {
    return hasCompileTimeMetadata(HaxeMeta.DEPRECATED);
  }

  @Override
  public PsiClass[] getSupers() {
    // Extends and Implements in one list
    return PsiClassImplUtil.getSupers(this);
  }

  @Override
  public PsiClass getSuperClass() {
    return PsiClassImplUtil.getSuperClass(this);
  }

  @Override
  public PsiClassType[] getSuperTypes() {
    return PsiClassImplUtil.getSuperTypes(this);
  }

  @Override
  public PsiElement getScope() {
    String name = this.getName();
    if (null == name || "".equals(name)) {
      // anonymous class inherits containing class' search scope
      return this.getContainingClass();
    }
    return this.getContainingFile();
  }

  @Override
  public PsiClass getContainingClass() {
    PsiElement parent = getParent();
    return (parent instanceof PsiClass ? (PsiClass)parent : null);
  }

  @Override
  public PsiClass[] getInterfaces() {  // Extends and Implements in one list
    return PsiClassImplUtil.getInterfaces(this);
  }

  @Override
  @Nullable
  public HaxeInheritList getExtendsList() {
    return PsiTreeUtil.getStubChildOfType(this, HaxeInheritList.class);
  }

  @Override
  @Nullable
  public HaxeInheritList getImplementsList() {
    return PsiTreeUtil.getStubChildOfType(this, HaxeInheritList.class);
  }

  @Override
  public PsiClassType[] getExtendsListTypes() {
    final HaxeInheritList extendsList = this.getExtendsList();
    if (extendsList != null) {
      return extendsList.getReferencedExtends();
    }else if (this instanceof  HaxeTypedefDeclaration typeDeclaration) {
      HaxeTypeOrAnonymous typeOrAnonymous = typeDeclaration.getTypeOrAnonymous();
      if (typeOrAnonymous != null) {
        HaxeType type = typeOrAnonymous.getType();
        if(type != null) {
          HaxeReferenceExpression referenceExpression = type.getReferenceExpression();
          return new PsiClassType[]{getReferencedClassType(referenceExpression)};
        }else {
          HaxeAnonymousType anonymousType = typeOrAnonymous.getAnonymousType();
          if(anonymousType != null) {
            return Arrays.stream(anonymousType.getSupers())
                    .map(this::getPsiImmediateClassType)
                    .toArray(PsiClassType[]::new);
          }
        }
      }
    }
    return PsiClassType.EMPTY_ARRAY;
  }

  @Override
  public PsiClassType[] getImplementsListTypes() {
    final HaxeInheritList implementsList = this.getImplementsList();
    if (implementsList != null) {
      return implementsList.getReferencedImplements();
    }
    return PsiClassType.EMPTY_ARRAY;
  }



  private PsiClassType getReferencedClassType(HaxeReferenceExpression referenceExpression) {
    PsiElementFactory factory = JavaPsiFacade.getInstance(getProject()).getElementFactory();
    return factory.createType(referenceExpression);
  }
  @NonNull
  private PsiClassType getPsiImmediateClassType(PsiClass psiClass) {
    return new PsiImmediateClassType(psiClass, new EmptySubstitutor());
  }

  @Override
  public boolean isInheritor(PsiClass baseClass, boolean checkDeep) {
    return InheritanceImplUtil.isInheritor(this, baseClass, checkDeep);
  }

  @Override
  public boolean isInheritorDeep(PsiClass baseClass, @Nullable PsiClass classToByPass) {
    return InheritanceImplUtil.isInheritorDeep(this, baseClass, classToByPass);
  }

  @Override
  public PsiClassInitializer[] getInitializers() {
    // XXX: This may be needed during implementation of refactoring feature
    // Needs change in BNF to detect initializer patterns, load them as accessible constructs in a class object
    // For now, this will be empty
    return PsiClassInitializer.EMPTY_ARRAY;
  }

  @Override
  public HaxePsiField[] getFields() {
    List<HaxeNamedComponent> haxeFields = getHaxeFieldsSelf(null);
    HaxePsiField[] psiFields = new HaxePsiField[haxeFields.size()];
    return haxeFields.toArray(psiFields);
  }


  @Override
  public PsiField[] getAllFields() {
      return PsiClassImplUtil.getAllFields(this);
  }

  @Override
  @Nullable
  public PsiField findFieldByName(String name, boolean checkBases) {
    return PsiClassImplUtil.findFieldByName(this, name, checkBases);
  }

  private static PsiMethod[] getMethodsCached(HaxeClass haxeClass) {
    return LanguageCachedValueUtil.getCachedValue(haxeClass, () -> {
      final List<HaxeNamedComponent> allTypes = HaxeNamedSubComponentUtil.getNamedSubComponentsFromClassType(haxeClass);
      final List<HaxeNamedComponent> methods = HaxeNamedSubComponentUtil.filterNamedComponentsByType(allTypes, HaxeComponentType.METHOD);
      PsiMethod[] array = methods.toArray(PsiMethod.EMPTY_ARRAY);
      return new CachedValueProvider.Result<>(array, haxeClass);
    });
  }
  @Override
  public PsiMethod[] getMethods() {
    return getMethodsCached(this);
  }

  @Override
  public PsiMethod[] getAllMethods() {
    return PsiClassImplUtil.getAllMethods(this);
  }

  public List<HaxeMethod> getHaxeMethodsAll(HaxeComponentType... excludeTypesFilter) {
    List<HaxeNamedComponent> methods = getAllHaxeNamedComponents(HaxeComponentType.METHOD, excludeTypesFilter);
    final List<HaxeMethod> result = new ArrayList<>();
    for (HaxeNamedComponent method : methods) {
      result.add((HaxeMethod)method);
    }

    return result;
  }
  public List<HaxeMethod> getHaxeMethodsAncestor(boolean unique) {
    List<HaxeNamedComponent> methods = getAncestorHaxeNamedComponents(HaxeComponentType.METHOD, unique);
    final List<HaxeMethod> result = new ArrayList<>();
    for (HaxeNamedComponent method : methods) {
      result.add((HaxeMethod)method);
    }
    return result;
  }
  public List<HaxePsiField> getHaxeFieldsAncestor(boolean unique) {
    List<HaxeNamedComponent> fields = getAncestorHaxeNamedComponents(HaxeComponentType.FIELD, unique);
    final List<HaxePsiField> result = new ArrayList<>();
    for (HaxeNamedComponent field : fields) {
      result.add((HaxePsiField)field);
    }
    return result;
  }

  public List<HaxeNamedComponent> getHaxeFieldAll(HaxeComponentType... excludeTypesFilter) {
    List<HaxeNamedComponent> fields = getAllHaxeNamedComponents(HaxeComponentType.FIELD, excludeTypesFilter);
      return new ArrayList<>(fields);
  }

  public List<HaxeNamedComponent>getAllHaxeNamedComponents(HaxeComponentType componentType, HaxeComponentType... excludeTypesFilter) {
    final List<HaxeNamedComponent> allNamedComponents = HaxeNamedSubComponentUtil.getAllNamedSubComponentsFromClassType(this, excludeTypesFilter);
    return HaxeNamedSubComponentUtil.filterNamedComponentsByType(allNamedComponents, componentType);
  }

  public List<HaxeNamedComponent>getAncestorHaxeNamedComponents(HaxeComponentType componentType, boolean unique) {
    List<HaxeClass> supers = new ArrayList<>();
    for (PsiClass superType : this.getSupers()) {
      if (superType instanceof HaxeClass superClass) {
        supers.add(superClass);
      }
    }

    HaxeClass[] supersArray = supers.toArray(HaxeClass.EMPTY_ARRAY);
    List<HaxeNamedComponent> allNamedComponents = HaxeNamedSubComponentUtil.getAllNamedSubComponentsFromClassTypes(supers);
    if(unique) allNamedComponents = HaxeNamedSubComponentUtil.uniqueNamedSubComponents(allNamedComponents);
    return HaxeNamedSubComponentUtil.filterNamedComponentsByType(allNamedComponents, componentType);
  }


  @Override
  public PsiMethod[] getConstructors() {
    return PsiClassImplUtil.findMethodsByName(this, HaxeTokenTypes.ONEW.toString(), false);
  }

  @Override
  @Nullable
  public PsiMethod findMethodBySignature(final PsiMethod psiMethod, final boolean checkBases) {
    return PsiClassImplUtil.findMethodBySignature(this, psiMethod, checkBases);
  }

  @Override
  public PsiMethod[] findMethodsByName(String name, boolean checkBases) {
    if ("main".equals(name)) { checkBases = false; }
    return PsiClassImplUtil.findMethodsByName(this, name, checkBases);
  }

  @Override
  public PsiMethod[] findMethodsBySignature(PsiMethod patternMethod, boolean checkBases) {
    return PsiClassImplUtil.findMethodsBySignature(this, patternMethod, checkBases);
  }

  @Override
  public List<Pair<PsiMethod, PsiSubstitutor>> getAllMethodsAndTheirSubstitutors() {
    return PsiClassImplUtil.getAllWithSubstitutorsByMap(this, PsiClassImplUtil.MemberType.METHOD);
  }

  @Override
  public List<Pair<PsiMethod, PsiSubstitutor>> findMethodsAndTheirSubstitutorsByName(String name, boolean checkBases) {
    return PsiClassImplUtil.findMethodsAndTheirSubstitutorsByName(this, name, checkBases);
  }

  @Override
  public boolean hasTypeParameters() {
    return PsiImplUtil.hasTypeParameters(this);
  }

  @Override
  @Nullable
  public PsiTypeParameterList getTypeParameterList() {
    return new PsiTypeParameterListImpl(this.getNode());
  }

  @Override
  public PsiTypeParameter[] getTypeParameters() {
    return PsiImplUtil.getTypeParameters(this);
  }

  @Override
  public PsiElement getLBrace() {
    PsiElement body = getBody();
    return findChildByRoleAsPsiElementIn(body, ChildRole.LBRACE);
  }

  @Override
  public PsiElement getRBrace() {
    PsiElement body = getBody();
    return findChildByRoleAsPsiElementIn(body, ChildRole.RBRACE);
  }

  public PsiElement getBody() {
    return switch (this) {
      case HaxeClassDeclaration classDeclaration -> classDeclaration.getClassBody();
      case HaxeAbstractTypeDeclaration typeDeclaration -> typeDeclaration.getAbstractBody();
      case HaxeExternClassDeclaration externClassDeclaration -> externClassDeclaration.getExternClassDeclarationBody();
      case HaxeTypedefDeclaration typedefDeclaration -> typedefDeclaration.getTypeOrAnonymous();
      case HaxeInterfaceDeclaration interfaceDeclaration -> interfaceDeclaration.getInterfaceBody();
      case HaxeEnumDeclaration enumDeclaration -> enumDeclaration.getEnumBody();
      default -> this;
    };
  }
  private boolean isPrivate() {
    HaxeClassStub stub = getGreenStub();
    return stub != null ? stub.isPrivate() : isPrivatePsi();
  }
  @Override
  public boolean isExtern() {
    HaxeClassStub stub = getGreenStub();
    return stub != null ? stub.isExtern() : isExternPsi();
  }

  private boolean isPrivatePsi() {
    return switch (this) {
      case HaxeClassDeclaration declaration ->  getPrivateKeyWord(declaration.getClassModifierList()) != null;
      case HaxeAbstractTypeDeclaration declaration ->  declaration.getPrivateKeyWord() != null;
      case HaxeExternClassDeclaration declaration ->  getPrivateKeyWord((declaration).getExternClassModifierList()) != null;
      case HaxeTypedefDeclaration declaration ->  declaration.getPrivateKeyWord() != null;
      case HaxeInterfaceDeclaration declaration ->  declaration.getPrivateKeyWord() != null;
      case HaxeEnumDeclaration declaration ->  declaration.getPrivateKeyWord() != null;
      default -> false;
    };
  }

  private boolean isExternPsi() {
    return switch (this) {
      case HaxeExternClassDeclaration declaration ->  true;
      case HaxeExternInterfaceDeclaration declaration ->  declaration.getExternKeyWord() != null;
      case HaxeAbstractTypeDeclaration declaration ->  declaration.getExternKeyWord() != null;
      case HaxeTypedefDeclaration declaration ->  declaration.getExternKeyWord() != null;
      case HaxeEnumDeclaration declaration ->  declaration.getExternKeyWord() != null;
      default -> false;
    };
  }


  private HaxePrivateKeyWord getPrivateKeyWord(HaxeClassModifierList list) {
    if (null != list) {
      for (HaxeClassModifier cm: list.getClassModifierList()) {
        HaxePrivateKeyWord pvtKeyword = cm.getPrivateKeyWord();
        if (null != pvtKeyword) {
          return pvtKeyword;
        }
      }
    }
    return null;
  }

  @Override
  public boolean isPublic() {
    return !isPrivate();
  }

  @Override
  public HaxeModifierList getModifierList() {
    // try with stubs first
    HaxeClassStub stub = getGreenStub();
    if (stub != null) {
      HaxeModifierListFromStub list = new HaxeModifierListFromStub(this);
      if (stub.isPrivate()) {
        list.addModifier(HaxePsiModifier.PRIVATE);
      }
      if (this instanceof HaxeAbstractTypeDeclaration) {
        list.addModifier(HaxePsiModifier.ABSTRACT);
      }
      log.assertTrue(!list.hasModifierProperty(HaxePsiModifier.STATIC), "Haxe classes cannot be static.");
      return list;
    }

    // fallback if stub fails
    HaxeModifierList list = super.getModifierList();

    if (null == list) {
      list = new HaxeModifierListImpl(this.getNode());
    }

    // -- below modifiers need to be set individually
    //    because, they cannot be enforced through macro-list

    if (isPrivate()) {
      list.setModifierProperty(HaxePsiModifier.PRIVATE, true);
    }

    if (this instanceof HaxeAbstractTypeDeclaration) { // is abstract class
      list.setModifierProperty(HaxePsiModifier.ABSTRACT, true);
    }

    // XXX: Users of HaxeModifierList generally check for the existence of the property, not it's value.
    //      So, don't set it.
    //list.setModifierProperty(HaxePsiModifier.STATIC, false); // Haxe does not have static classes, yet!
    log.assertTrue(!list.hasModifierProperty(HaxePsiModifier.STATIC), "Haxe classes cannot be static.");

    return list;
  }

  @Override
  public boolean hasModifierProperty(@HaxePsiModifier.ModifierConstant String name) {
    return this.getModifierList().hasModifierProperty(name);
  }

  @Override
  @Nullable
  public PsiDocComment getDocComment() {
    PsiComment psiComment = HaxeResolveUtil.findDocumentation(this);
    return (psiComment != null) ? new HaxePsiDocComment(this, psiComment) : null;
  }

  @Override
  public PsiElement getNavigationElement() {
    return this;
  }

  @Override
  @Nullable
  public PsiIdentifier getNameIdentifier() {
    // For a HaxeClass, the identifier is three children below.  The first is
    // the component name, then a reference, and finally the identifier.
    HaxeComponentName name = PsiTreeUtil.getChildOfType(this, HaxeComponentName.class);
    return null == name ? null : name.getIdentifier();
  }

  @Override
  public Collection<HierarchicalMethodSignature> getVisibleSignatures() {
    return PsiSuperMethodImplUtil.getVisibleSignatures(this);
  }

  @Override
  public HaxeModule getHaxeModule() {
    return PsiTreeUtil.getStubOrPsiParentOfType(this,HaxeModule.class);
  }

  @Override
  public PsiPackage getPackage() {
    HaxePackageStatement childOfType = PsiTreeUtil.getStubChildOfType(getContainingFile(), HaxePackageStatement.class);
    if(childOfType!= null) {
      HaxeReferenceExpression reference = childOfType.getReferenceExpression();
      if(reference!= null && reference.resolve() instanceof PsiPackage aPackage) return aPackage;
    }
    return null;
  }

  @Override
  public PsiClass[] getInnerClasses() {
    return PsiClass.EMPTY_ARRAY;
  }

  @Override
  public PsiClass[] getAllInnerClasses() {
    return PsiClass.EMPTY_ARRAY;
  }

  @Override
  @Nullable
  public PsiClass findInnerClassByName(String name, boolean checkBases) {
    return null;
  }


  public static AbstractHaxePsiClass createEmptyFacade(Project project) {
    return new AbstractHaxePsiClass(new HaxeDummyASTNode("EMPTY_FACADE", project)) {
      @Nullable
      @Override
      public HaxeGenericParam getGenericParam() {
        return null;
      }

      @Nullable
      @Override
      public HaxeComponentName getComponentName() {
        return null;
      }

      @Override
      public Project getProject() {
        return ((HaxeDummyASTNode)getNode()).getProject();
      }
    };
  }

  @Override
  public void delete() {
    // FIX: for twice deletion of file in project view (issue #424)
    final HaxeFile file = (HaxeFile)getContainingFile();
    super.delete();
    if (file != null && file.getClasses().length == 0) {
      file.delete();
    }
  }

  @Override
  public HaxeClassStub getHaxeStub() {
    return getGreenStub();
  }
}
