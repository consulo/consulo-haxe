/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
package com.intellij.plugins.haxe.util;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.ide.index.HaxeComponentFileNameIndex;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.lang.psi.impl.AbstractHaxeTypeDefImpl;
import consulo.annotation.access.RequiredReadAction;
import consulo.application.Application;
import consulo.language.ast.ASTNode;
import consulo.language.ast.IElementType;
import consulo.language.impl.psi.LeafPsiElement;
import consulo.language.psi.*;
import consulo.language.psi.scope.GlobalSearchScope;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.module.Module;
import consulo.project.Project;
import consulo.util.collection.ContainerUtil;
import consulo.util.lang.Couple;
import consulo.virtualFileSystem.VirtualFile;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import java.util.*;

/**
 * @author Fedor.Korotkov
 */
public class HaxeResolveUtil {
    @Nullable
    @RequiredReadAction
    public static HaxeReference getLeftReference(@Nullable PsiElement node) {
        if (node == null) {
            return null;
        }
        for (PsiElement sibling = UsefulPsiTreeUtil.getPrevSiblingSkipWhiteSpaces(node, true);
             sibling != null;
             sibling = UsefulPsiTreeUtil.getPrevSiblingSkipWhiteSpaces(sibling, true)) {
            if (".".equals(sibling.getText())) {
                continue;
            }
            return sibling instanceof HaxeReference && sibling != node ? (HaxeReference) sibling : null;
        }
        return null;
    }

    @Nonnull
    public static Couple<String> splitQName(@Nonnull String qName) {
        int dotIndex = qName.lastIndexOf('.');
        String packageName = dotIndex == -1 ? "" : qName.substring(0, dotIndex);
        String className = dotIndex == -1 ? qName : qName.substring(dotIndex + 1);

        return Couple.of(packageName, className);
    }

    @Nonnull
    public static String joinQName(@Nullable String packageName, @Nullable String className) {
        String result = "";
        if (packageName != null && !packageName.isEmpty()) {
            result = packageName;
            if (className != null) {
                result += ".";
            }
        }
        if (className != null) {
            result += className;
        }
        return result;
    }

    @Nonnull
    @RequiredReadAction
    public static String getPackageName(@Nullable PsiFile file) {
        HaxePackageStatement packageStatement = PsiTreeUtil.getChildOfType(file, HaxePackageStatement.class);
        return getPackageName(packageStatement);
    }

    @Nonnull
    @RequiredReadAction
    public static String getPackageName(@Nullable HaxePackageStatement packageStatement) {
        HaxeReferenceExpression referenceExpression = packageStatement != null ? packageStatement.getReferenceExpression() : null;
        if (referenceExpression != null) {
            return referenceExpression.getText();
        }
        return "";
    }

    @Nullable
    @RequiredReadAction
    public static HaxeClass findClassByQName(@Nullable String qName, @Nullable PsiElement context) {
        if (context == null || qName == null) {
            return null;
        }
        PsiManager psiManager = context.getManager();
        GlobalSearchScope scope = getScopeForElement(context);
        return findClassByQName(qName, psiManager, scope);
    }

    @Nonnull
    @RequiredReadAction
    public static GlobalSearchScope getScopeForElement(@Nonnull PsiElement context) {
        Project project = context.getProject();
        if (Application.get().isUnitTestMode()) {
            return GlobalSearchScope.allScope(project);
        }
        Module module = context.getModule();
        return module != null ? GlobalSearchScope.moduleWithDependenciesAndLibrariesScope(module) : GlobalSearchScope.allScope(project);
    }

    @Nullable
    @RequiredReadAction
    public static HaxeClass findClassByQName(String qName, PsiManager psiManager, GlobalSearchScope scope) {
        List<VirtualFile> classFiles = HaxeComponentFileNameIndex.getFilesNameByQName(qName, scope);
        Couple<String> qNamePair = splitQName(qName);
        for (VirtualFile classFile : classFiles) {
            HaxeClass componentPsiElement = findComponentDeclaration(psiManager.findFile(classFile), qNamePair.getSecond());
            if (componentPsiElement != null) {
                return componentPsiElement;
            }
        }
        return null;
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeClass> findComponentDeclarations(@Nullable PsiFile file) {
        if (file == null) {
            return Collections.emptyList();
        }
        HaxeClass[] components = PsiTreeUtil.getChildrenOfType(file, HaxeClass.class);
        if (components == null) {
            return Collections.emptyList();
        }
        return Arrays.asList(components);
    }

    @Nullable
    @RequiredReadAction
    public static HaxeClass findComponentDeclaration(@Nullable PsiFile file, @Nonnull String componentName) {
        List<HaxeClass> declarations = findComponentDeclarations(file);
        for (HaxeClass haxeClass : declarations) {
            HaxeComponentName identifier = haxeClass.getComponentName();
            if (identifier != null && componentName.equals(identifier.getText())) {
                return haxeClass;
            }
        }
        return null;
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeType> findExtendsList(@Nullable HaxeInheritList extendsList) {
        return findExtendsImplementsListImpl(extendsList, HaxeTokenTypes.KEXTENDS);
    }

    @RequiredReadAction
    public static List<HaxeType> getImplementsList(@Nullable HaxeInheritList extendsList) {
        return findExtendsImplementsListImpl(extendsList, HaxeTokenTypes.KIMPLEMENTS);
    }

    @Nonnull
    @RequiredReadAction
    private static List<HaxeType> findExtendsImplementsListImpl(
        @Nullable HaxeInheritList extendsList,
        @Nonnull IElementType expectedKeyword
    ) {
        if (extendsList == null) {
            return Collections.emptyList();
        }
        List<HaxeType> result = new ArrayList<>();
        for (HaxeInherit inherit : extendsList.getInheritList()) {
            PsiElement firstChild = inherit.getFirstChild();
            IElementType childType = firstChild instanceof ASTNode astNode ? astNode.getElementType() : null;
            HaxeType inheritType = inherit.getType();
            if (childType == expectedKeyword && inheritType != null) {
                result.add(inheritType);
            }
        }
        return result;
    }

    public static List<HaxeNamedComponent> filterNamedComponentsByType(List<HaxeNamedComponent> result, HaxeComponentType type) {
        return ContainerUtil.filter(result, component -> HaxeComponentType.typeOf(component) == type);
    }

    @Nullable
    public static HaxeNamedComponent findNamedSubComponent(@Nullable HaxeClass haxeClass, @Nonnull String name) {
        if (haxeClass == null) {
            return null;
        }
        HaxeNamedComponent result = haxeClass.findMethodByName(name);
        return result != null ? result : haxeClass.findFieldByName(name);
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeNamedComponent> findNamedSubComponents(@Nonnull HaxeClass... rootHaxeClasses) {
        return findNamedSubComponents(true, rootHaxeClasses);
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeNamedComponent> findNamedSubComponents(boolean unique, @Nonnull HaxeClass... rootHaxeClasses) {
        List<HaxeNamedComponent> unfilteredResult = new ArrayList<>();
        LinkedList<HaxeClass> classes = new LinkedList<>();
        classes.addAll(Arrays.asList(rootHaxeClasses));
        while (!classes.isEmpty()) {
            HaxeClass haxeClass = classes.pollFirst();
            String name = haxeClass.getName();
            for (HaxeNamedComponent namedComponent : getNamedSubComponents(haxeClass)) {
                if (namedComponent.getName() != null) {
                    unfilteredResult.add(namedComponent);
                }
            }
            classes.addAll(tyrResolveClassesByQName(haxeClass.getExtendsList()));
            classes.addAll(tyrResolveClassesByQName(haxeClass.getImplementsList()));
        }
        if (!unique) {
            return unfilteredResult;
        }
        return new ArrayList<>(namedComponentToMap(unfilteredResult).values());
    }

    public static Map<String, HaxeNamedComponent> namedComponentToMap(List<HaxeNamedComponent> unfilteredResult) {
        Map<String, HaxeNamedComponent> result = new HashMap<>();
        for (HaxeNamedComponent haxeNamedComponent : unfilteredResult) {
            // need order
            if (result.containsKey(haxeNamedComponent.getName())) {
                continue;
            }
            result.put(haxeNamedComponent.getName(), haxeNamedComponent);
        }
        return result;
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeNamedComponent> getNamedSubComponentsInOrder(HaxeClass haxeClass) {
        List<HaxeNamedComponent> result = getNamedSubComponents(haxeClass);
        Collections.sort(result, (o1, o2) -> o1.getTextOffset() - o2.getTextOffset());
        return result;
    }

    @RequiredReadAction
    public static List<HaxeNamedComponent> getNamedSubComponents(HaxeClass haxeClass) {
        PsiElement body = null;
        HaxeComponentType type = HaxeComponentType.typeOf(haxeClass);
        if (type == HaxeComponentType.CLASS) {
            body = PsiTreeUtil.getChildOfAnyType(haxeClass, HaxeClassBody.class, HaxeExternClassDeclarationBody.class);
        }
        else if (type == HaxeComponentType.INTERFACE) {
            body = PsiTreeUtil.getChildOfType(haxeClass, HaxeInterfaceBody.class);
        }
        else if (type == HaxeComponentType.ENUM) {
            body = PsiTreeUtil.getChildOfType(haxeClass, HaxeEnumBody.class);
        }
        else if (haxeClass instanceof HaxeTypedefDeclaration typedefDecl) {
            HaxeTypeOrAnonymous typeOrAnonymous = ContainerUtil.getFirstItem(typedefDecl.getTypeOrAnonymousList());
            if (typeOrAnonymous != null && typeOrAnonymous.getAnonymousType() != null) {
                typeOrAnonymous.getAnonymousType();
            }
            else if (typeOrAnonymous != null) {
                HaxeClass typeClass = getHaxeClassResolveResult(typeOrAnonymous.getType()).getHaxeClass();
                assert typeClass != typedefDecl;
                return getNamedSubComponents(typeClass);
            }
        }

        List<HaxeNamedComponent> result = new ArrayList<>();
        if (haxeClass instanceof HaxeAnonymousType anonymousType) {
            HaxeAnonymousTypeFieldList typeFieldList = anonymousType.getAnonymousTypeBody().getAnonymousTypeFieldList();
            if (typeFieldList != null) {
                result.addAll(typeFieldList.getAnonymousTypeFieldList());
            }
            body = ((HaxeAnonymousType) haxeClass).getAnonymousTypeBody().getInterfaceBody();
        }
        if (body == null) {
            return result;
        }
        HaxeNamedComponent[] namedComponents = PsiTreeUtil.getChildrenOfType(body, HaxeNamedComponent.class);
        HaxeVarDeclaration[] variables = PsiTreeUtil.getChildrenOfType(body, HaxeVarDeclaration.class);
        if (namedComponents != null) {
            ContainerUtil.addAll(result, namedComponents);
        }
        if (variables == null) {
            return result;
        }
        for (HaxeVarDeclaration varDeclaration : variables) {
            result.addAll(varDeclaration.getVarDeclarationPartList());
        }
        return result;
    }

    @RequiredReadAction
    public static List<HaxeVarDeclaration> getClassVarDeclarations(HaxeClass haxeClass) {
        PsiElement body = null;
        HaxeComponentType type = HaxeComponentType.typeOf(haxeClass);
        if (type == HaxeComponentType.CLASS) {
            body = PsiTreeUtil.getChildOfAnyType(haxeClass, HaxeClassBody.class, HaxeExternClassDeclarationBody.class);
        }

        List<HaxeVarDeclaration> result = new ArrayList<>();

        if (body == null) {
            return result;
        }

        HaxeVarDeclaration[] variables = PsiTreeUtil.getChildrenOfType(body, HaxeVarDeclaration.class);

        if (variables == null) {
            return result;
        }
        Collections.addAll(result, variables);
        return result;
    }

    @Nullable
    @RequiredReadAction
    public static List<HaxeType> getFunctionParameters(HaxeNamedComponent component) {
        if (HaxeComponentType.typeOf(component) != HaxeComponentType.METHOD) {
            return null;
        }
        HaxeParameterList parameterList = PsiTreeUtil.getChildOfType(component, HaxeParameterList.class);
        if (parameterList == null) {
            return Collections.emptyList();
        }
        return ContainerUtil.map(parameterList.getParameterList(), parameter -> {
            HaxeTypeTag typeTag = parameter.getTypeTag();
            return typeTag == null ? null : typeTag.getTypeOrAnonymousList().get(0).getType();
        });
    }


    @Nonnull
    @RequiredReadAction
    public static HaxeClassResolveResult getHaxeClassResolveResult(@Nullable PsiElement element) {
        return getHaxeClassResolveResult(element, new HaxeGenericSpecialization());
    }

    @Nonnull
    @RequiredReadAction
    public static HaxeClassResolveResult getHaxeClassResolveResult(
        @Nullable PsiElement element,
        @Nonnull HaxeGenericSpecialization specialization
    ) {
        if (element == null || element instanceof PsiPackage) {
            return HaxeClassResolveResult.create(null);
        }
        if (element instanceof HaxeComponentName) {
            return getHaxeClassResolveResult(element.getParent(), specialization);
        }
        if (element instanceof AbstractHaxeTypeDefImpl typeDef) {
            return typeDef.getTargetClass(specialization);
        }
        if (element instanceof HaxeClass haxeClass) {
            return HaxeClassResolveResult.create(haxeClass);
        }
        if (element instanceof HaxeForStatement forStmt) {
            HaxeIterable iterable = forStmt.getIterable();
            assert iterable != null;
            if (iterable.getExpression() instanceof HaxeReference ref) {
                HaxeClassResolveResult resolveResult = ref.resolveHaxeClass();
                HaxeClass resolveResultHaxeClass = resolveResult.getHaxeClass();
                // try next
                HaxeClassResolveResult result = getHaxeClassResolveResult(resolveResultHaxeClass == null
                    ? null
                    : resolveResultHaxeClass.findMethodByName("next"), resolveResult.getSpecialization());
                if (result.getHaxeClass() != null) {
                    return result;
                }
                // try iterator
                result = getHaxeClassResolveResult(
                    resolveResultHaxeClass == null ? null : resolveResultHaxeClass.findMethodByName("iterator"),
                    resolveResult.getSpecialization()
                );
                return result.getSpecialization().containsKey(null, "T") ? result.getSpecialization()
                    .get(null, "T") : HaxeClassResolveResult.EMPTY;
            }
            return HaxeClassResolveResult.EMPTY;
        }

        HaxeClassResolveResult result = tryResolveClassByTypeTag(element, specialization);
        if (result.getHaxeClass() != null) {
            return result;
        }

        if (specialization.containsKey(null, element.getText())) {
            return specialization.get(null, element.getText());
        }
        HaxeVarInit varInit = PsiTreeUtil.getChildOfType(element, HaxeVarInit.class);
        HaxeExpression initExpression = varInit == null ? null : varInit.getExpression();
        if (initExpression instanceof HaxeReference ref) {
            result = ref.resolveHaxeClass();
            result.specialize(ref);
            return result;
        }
        return getHaxeClassResolveResult(initExpression);
    }

    @Nonnull
    @RequiredReadAction
    public static HaxeClassResolveResult tryResolveClassByTypeTag(PsiElement element, HaxeGenericSpecialization specialization) {
        HaxeTypeTag typeTag = PsiTreeUtil.getChildOfType(element, HaxeTypeTag.class);
        HaxeTypeOrAnonymous typeOrAnonymous = typeTag == null ? null : ContainerUtil.getFirstItem(typeTag.getTypeOrAnonymousList());
        HaxeType type = typeOrAnonymous != null ? typeOrAnonymous.getType() : element instanceof HaxeType haxeType ? haxeType : null;

        HaxeClass haxeClass = type == null ? null : tryResolveClassByQName(type);
        if (haxeClass == null && type != null && specialization.containsKey(element, type.getText())) {
            return specialization.get(element, type.getText());
        }

        HaxeClassResolveResult result = getHaxeClassResolveResult(haxeClass, specialization.getInnerSpecialization(element));
        if (result.getHaxeClass() != null) {
            result.specializeByParameters(type == null ? null : type.getTypeParam());
            return result;
        }

        if (typeTag != null) {
            return tryResolveFunctionType(ContainerUtil.getFirstItem(typeTag.getFunctionTypeList()), specialization);
        }

        return HaxeClassResolveResult.EMPTY;
    }

    @RequiredReadAction
    private static HaxeClassResolveResult tryResolveFunctionType(
        @Nullable HaxeFunctionType functionType,
        HaxeGenericSpecialization specialization
    ) {
        if (functionType == null) {
            return HaxeClassResolveResult.EMPTY;
        }
        HaxeTypeOrAnonymous returnTypeOrAnonymous =
            functionType.getTypeOrAnonymousList().get(functionType.getTypeOrAnonymousList().size() - 1);
        HaxeClassResolveResult result = tryResolveClassByTypeTag(returnTypeOrAnonymous.getType(), specialization);
        functionType = functionType.getFunctionType();
        while (functionType != null) {
            // todo: anonymous types :(
            List<HaxeTypeOrAnonymous> typeList = functionType.getTypeOrAnonymousList();
            Collections.reverse(typeList);
            for (HaxeTypeOrAnonymous typeOrAnonymous : typeList) {
                result.getFunctionTypes().add(tryResolveClassByTypeTag(typeOrAnonymous.getType(), specialization));
            }
            functionType = functionType.getFunctionType();
        }
        Collections.reverse(result.getFunctionTypes());
        return result;
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeClass> tyrResolveClassesByQName(@Nonnull List<HaxeType> types) {
        List<HaxeClass> result = new ArrayList<>();
        for (HaxeType haxeType : types) {
            String text = haxeType.getText();
            HaxeClass haxeClass = tryResolveClassByQName(haxeType);
            if (haxeClass != null) {
                result.add(haxeClass);
            }
        }
        return result;
    }

    @Nullable
    @RequiredReadAction
    public static HaxeClass tryResolveClassByQName(@Nullable PsiElement type) {
        if (type == null || type.getContext() == null) {
            return null;
        }

        String name = getQName(type, false);
        HaxeClass result = findClassByQName(name, type.getContext());
        result = result != null ? result : tryFindHelper(type);
        result = result != null ? result : findClassByQNameInSuperPackages(type);
        return result;
    }

    @Nullable
    @RequiredReadAction
    private static HaxeClass findClassByQNameInSuperPackages(PsiElement type) {
        HaxePackageStatement packageStatement = PsiTreeUtil.getChildOfType(type.getContainingFile(), HaxePackageStatement.class);
        String packageName = getPackageName(packageStatement);
        String[] packages = packageName.split("\\.");
        String typeName = type.getText();
        for (int i = packages.length - 1; i >= 0; --i) {
            StringBuilder qNameBuilder = new StringBuilder();
            for (int j = 0; j <= i; ++j) {
                if (!packages[j].isEmpty()) {
                    qNameBuilder.append(packages[j]).append('.');
                }
            }
            qNameBuilder.append(typeName);
            HaxeClass haxeClass = findClassByQName(qNameBuilder.toString(), type);
            if (haxeClass != null) {
                return haxeClass;
            }
        }
        return null;
    }

    @Nullable
    @RequiredReadAction
    private static HaxeClass tryFindHelper(PsiElement element) {
        HaxeClass ownerClass = findClassByQName(UsefulPsiTreeUtil.findHelperOwnerQName(element, element.getText()), element);
        return ownerClass == null ? null : findComponentDeclaration(ownerClass.getContainingFile(), element.getText());
    }

    @RequiredReadAction
    public static String getQName(@Nonnull PsiElement type, boolean searchInSamePackage) {
        HaxeImportStatementWithInSupport importStatementWithInSupport =
            PsiTreeUtil.getParentOfType(type, HaxeImportStatementWithInSupport.class, false);
        if (importStatementWithInSupport != null) {
            return importStatementWithInSupport.getReferenceExpression().getText();
        }

        if (type instanceof HaxeType haxeType) {
            type = haxeType.getReferenceExpression();
        }

        String result = type.getText();
        if (result.indexOf('.') == -1) {
            PsiFile psiFile = type.getContainingFile();
            PsiElement[] fileChildren = psiFile.getChildren();
            return getQName(fileChildren, result, searchInSamePackage);
        }
        return result;
    }

    @RequiredReadAction
    public static String getQName(PsiElement[] fileChildren, String result, boolean searchInSamePackage) {
        HaxeImportStatementRegular importStatement = (HaxeImportStatementRegular) ContainerUtil.find(
            fileChildren,
            element -> element instanceof HaxeImportStatementRegular regularImport
                && UsefulPsiTreeUtil.importStatementForClassName(regularImport, result)
        );

        HaxeImportStatementWithInSupport importStatementWithInSupport = (HaxeImportStatementWithInSupport) ContainerUtil.find(
            fileChildren,
            element -> element instanceof HaxeImportStatementWithInSupport iswis
                && UsefulPsiTreeUtil.importInStatementForClassName(iswis, result)
        );

        List<PsiElement> importStatementWithWildcardList =
            ContainerUtil.findAll(fileChildren, element -> element instanceof HaxeImportStatementWithWildcard);

        HaxeImportStatementWithWildcard importStatementWithWildcard = (HaxeImportStatementWithWildcard) ContainerUtil.find(
            importStatementWithWildcardList,
            element -> element instanceof HaxeImportStatementWithWildcard isww
                && (UsefulPsiTreeUtil.importStatementWithWildcardForClassName(isww, result) ||
                UsefulPsiTreeUtil.importStatementWithWildcardTypeForClassName(isww, result))
        );

        /*String qName = null;

        for (PsiElement element : importStatementWithWildcardList) {
            HaxeImportStatementWithWildcard importStatementWithWildcard1 = (HaxeImportStatementWithWildcard)element;
            List<HaxeNamedComponent> namedSubComponents = UsefulPsiTreeUtil
                .getImportStatementWithWildcardTypeNamedSubComponents(importStatementWithWildcard1, element.getContainingFile());

            for (HaxeNamedComponent namedComponent : namedSubComponents) {
                if (namedComponent.getName().equals(result)) {
                    //namedComponent.getComponentName()
                    //namedComponent.getText()
                    qName = UsefulPsiTreeUtil.getQNameForImportStatementWithWildcardType(importStatementWithWildcard1) + "." + result;
                    break;
                }
            }
        }*/

        /*
        final HaxeImportStatementWithWildcard importStatementWithWildcardType = (HaxeImportStatementWithWildcard)ContainerUtil.find(
            importStatementWithWildcardList,
            element -> {
                if (element instanceof HaxeImportStatementWithWildcard) {
                    HaxeImportStatementWithWildcard importStatementWithWildcard1 = (HaxeImportStatementWithWildcard)element;
                    List<HaxeNamedComponent> namedSubComponents = UsefulPsiTreeUtil
                        .getImportStatementWithWildcardTypeNamedSubComponents(importStatementWithWildcard1, element.getContainingFile());

                    for (HaxeNamedComponent namedComponent : namedSubComponents) {
                        if (namedComponent.getName().equals(result)) {
                          qName = UsefulPsiTreeUtil.getQNameForImportStatementWithWildcardType(importStatementWithWildcard1) + "." + result;
                          return true;
                        }
                    }
                }

                return false;
            }
        );
        */

        HaxeExpression importStatementExpression = importStatement == null ? null : importStatement.getReferenceExpression();
        HaxeExpression importStatementWithInExpression =
            importStatementWithInSupport == null ? null : importStatementWithInSupport.getReferenceExpression();
        String packageName = getPackageName((HaxePackageStatement) ContainerUtil.find(
            fileChildren,
            element -> element instanceof HaxePackageStatement
        ));

        HaxeClass classForType = (HaxeClass) ContainerUtil.find(
            fileChildren,
            element -> element instanceof HaxeClass haxeClass && result.equals(haxeClass.getName())
        );

        if (classForType != null) {
            return classForType.getQualifiedName();
        }
        else if (importStatement != null && importStatementExpression != null) {
            return importStatementExpression.getText();
        }
        else if (importStatementWithInSupport != null && importStatementWithInExpression != null) {
            String text = importStatementWithInExpression.getText();
            return text;
        }
        else if (importStatementWithWildcard != null) {
            String text = importStatementWithWildcard.getReferenceExpression().getText();

            if (text.endsWith("." + result + ".*")) {
                return text.substring(0, text.length() - 2);
            }
            else {
                return UsefulPsiTreeUtil.getPackageStatementForImportStatementWithWildcard(importStatementWithWildcard) + "." + result;
            }
        }
        else if (searchInSamePackage && !packageName.isEmpty()) {
            return packageName + "." + result;
        }
        return result;
    }

    @Nullable
    public static PsiComment findDocumentation(HaxeNamedComponent element) {
        PsiElement candidate = UsefulPsiTreeUtil.getPrevSiblingSkipWhiteSpaces(element, true);
        return candidate instanceof PsiComment comment ? comment : null;
    }

    @RequiredReadAction
    public static Set<IElementType> getDeclarationTypes(@Nullable HaxeDeclarationAttribute[] attributeList) {
        return attributeList == null ? Collections.<IElementType>emptySet() : getDeclarationTypes(Arrays.asList(attributeList));
    }

    @RequiredReadAction
    public static Set<IElementType> getDeclarationTypes(@Nullable List<HaxeDeclarationAttribute> attributeList) {
        if (attributeList == null || attributeList.isEmpty()) {
            return Collections.emptySet();
        }
        Set<IElementType> resultSet = new HashSet<>();
        for (HaxeDeclarationAttribute attribute : attributeList) {
            PsiElement result = attribute.getFirstChild();
            HaxeAccess access = attribute.getAccess();
            if (access != null) {
                result = access.getFirstChild();
            }
            if (result instanceof LeafPsiElement leafElem) {
                resultSet.add(leafElem.getElementType());
            }
        }
        return resultSet;
    }

    @Nonnull
    @RequiredReadAction
    public static List<HaxeClass> findUsingClasses(PsiFile file) {
        HaxeUsingStatement[] usingStatements = PsiTreeUtil.getChildrenOfType(file, HaxeUsingStatement.class);
        if (usingStatements == null) {
            return Collections.emptyList();
        }
        List<HaxeClass> result = new ArrayList<>();
        for (HaxeUsingStatement usingStatement : usingStatements) {
            HaxeExpression usingStatementExpression = usingStatement.getReferenceExpression();
            if (usingStatementExpression == null) {
                continue;
            }
            HaxeClass haxeClass = findClassByQName(usingStatementExpression.getText(), file);
            if (haxeClass != null) {
                result.add(haxeClass);
            }
        }
        return result;
    }

    @Nonnull
    public static List<HaxeComponentName> getComponentNames(List<? extends HaxeNamedComponent> components) {
        return ContainerUtil.map(components, HaxeNamedComponent::getComponentName);
    }

    @Nonnull
    @RequiredReadAction
    public static HaxeClassResolveResult findFirstParameterClass(HaxeNamedComponent haxeNamedComponent) {
        HaxeParameterList parameterList = PsiTreeUtil.getChildOfType(haxeNamedComponent, HaxeParameterList.class);
        if (parameterList == null) {
            return HaxeClassResolveResult.EMPTY;
        }
        List<HaxeParameter> parameters = parameterList.getParameterList();
        if (!parameters.isEmpty()) {
            HaxeParameter parameter = parameters.iterator().next();
            return getHaxeClassResolveResult(parameter, HaxeGenericSpecialization.EMPTY);
        }
        return HaxeClassResolveResult.EMPTY;
    }
}
