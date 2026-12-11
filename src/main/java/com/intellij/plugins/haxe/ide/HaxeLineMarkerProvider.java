/*
 * Copyright 2000-2013 JetBrains s.r.o.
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
package com.intellij.plugins.haxe.ide;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.HaxeLanguage;
import com.intellij.plugins.haxe.ide.index.HaxeInheritanceDefinitionsSearchExecutor;
import com.intellij.plugins.haxe.lang.lexer.HaxeTokenTypes;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.annotation.access.RequiredReadAction;
import consulo.annotation.component.ExtensionImpl;
import consulo.application.Application;
import consulo.codeEditor.markup.GutterIconRenderer;
import consulo.haxe.localize.HaxeLocalize;
import consulo.language.Language;
import consulo.language.editor.Pass;
import consulo.language.editor.gutter.LineMarkerInfo;
import consulo.language.editor.gutter.LineMarkerProvider;
import consulo.language.editor.localize.DaemonLocalize;
import consulo.language.editor.ui.navigation.PsiTargetNavigationService;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import consulo.localize.LocalizeValue;
import consulo.platform.base.icon.PlatformIconGroup;
import consulo.ui.image.Image;
import consulo.util.collection.ContainerUtil;
import jakarta.annotation.Nonnull;
import jakarta.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * @author Fedor.Korotkov
 */
@ExtensionImpl
public class HaxeLineMarkerProvider implements LineMarkerProvider {
    @Override
    public LineMarkerInfo getLineMarkerInfo(@Nonnull PsiElement element) {
        return null;
    }

    @Override
    @RequiredReadAction
    public void collectSlowLineMarkers(@Nonnull List<PsiElement> elements, @Nonnull Collection<LineMarkerInfo> result) {
        for (PsiElement element : elements) {
            if (element instanceof HaxeClass haxeClass) {
                collectClassMarkers(result, haxeClass);
            }
        }
    }

    @RequiredReadAction
    private static void collectClassMarkers(Collection<LineMarkerInfo> result, @Nonnull HaxeClass haxeClass) {
        List<HaxeClass> supers = HaxeResolveUtil.tyrResolveClassesByQName(haxeClass.getExtendsList());
        supers.addAll(HaxeResolveUtil.tyrResolveClassesByQName(haxeClass.getImplementsList()));
        List<HaxeNamedComponent> superItems = HaxeResolveUtil.findNamedSubComponents(supers.toArray(new HaxeClass[supers.size()]));

        List<HaxeClass> subClasses = HaxeInheritanceDefinitionsSearchExecutor.getItemsByQName(haxeClass);
        List<HaxeNamedComponent> subItems = new ArrayList<>();
        for (HaxeClass subClass : subClasses) {
            subItems.addAll(HaxeResolveUtil.getNamedSubComponents(subClass));
        }

        boolean isInterface = HaxeComponentType.typeOf(haxeClass) == HaxeComponentType.INTERFACE;
        for (HaxeNamedComponent haxeNamedComponent : HaxeResolveUtil.getNamedSubComponents(haxeClass)) {
            HaxeComponentType type = HaxeComponentType.typeOf(haxeNamedComponent);
            if (type == HaxeComponentType.METHOD || type == HaxeComponentType.FIELD) {
                LineMarkerInfo item = tryCreateOverrideMarker(haxeNamedComponent, superItems);
                if (item != null) {
                    result.add(item);
                }
                item = tryCreateImplementationMarker(haxeNamedComponent, subItems, isInterface);
                if (item != null) {
                    result.add(item);
                }
            }
        }

        if (!subClasses.isEmpty()) {
            LineMarkerInfo marker = createImplementationMarker(haxeClass, subClasses);
            if (marker != null) {
                result.add(marker);
            }
        }
    }

    @Nullable
    @RequiredReadAction
    private static LineMarkerInfo tryCreateOverrideMarker(HaxeNamedComponent namedComponent, List<HaxeNamedComponent> superItems) {
        String methodName = namedComponent.getName();
        if (methodName == null) {
            return null;
        }
        List<HaxeNamedComponent> filteredSuperItems =
            ContainerUtil.filter(superItems, component -> methodName.equals(component.getName()));
        if (filteredSuperItems.isEmpty()) {
            return null;
        }
        PsiElement element = namedComponent.getComponentName();
        HaxeComponentWithDeclarationList componentWithDeclarationList =
            namedComponent instanceof HaxeComponentWithDeclarationList hcwdl ? hcwdl : null;
        boolean overrides = componentWithDeclarationList != null
            && HaxeResolveUtil.getDeclarationTypes(componentWithDeclarationList.getDeclarationAttributeList())
                .contains(HaxeTokenTypes.KOVERRIDE);
        Image icon = overrides ? PlatformIconGroup.gutterOverridingmethod() : PlatformIconGroup.gutterImplementingmethod();
        assert element != null;
        return new LineMarkerInfo<>(
            element,
            element.getTextRange(),
            icon,
            Pass.UPDATE_ALL,
            thisElement -> {
                HaxeClass superHaxeClass = PsiTreeUtil.getParentOfType(namedComponent, HaxeClass.class);
                if (superHaxeClass == null) {
                    return "null";
                }
                if (overrides) {
                    return HaxeLocalize.overridesMethodIn(namedComponent.getName(), superHaxeClass.getQualifiedName()).get();
                }
                return HaxeLocalize.implementsMethodIn(namedComponent.getName(), superHaxeClass.getQualifiedName()).get();
            },
            (e, elt) -> Application.get().getInstance(PsiTargetNavigationService.class)
                .newNavigator(() -> HaxeResolveUtil.getComponentNames(filteredSuperItems))
                .title(DaemonLocalize.navigationTitleSuperMethod(namedComponent.getName()))
                .findUsagesTitle(DaemonLocalize.navigationFindusagesTitleSuperMethod(namedComponent.getName()))
                .navigate(e, namedComponent.getProject()),
            GutterIconRenderer.Alignment.LEFT
        );
    }

    @Nullable
    @RequiredReadAction
    private static LineMarkerInfo tryCreateImplementationMarker(
        HaxeNamedComponent namedComponent,
        List<HaxeNamedComponent> subItems,
        boolean isInterface
    ) {
        PsiElement componentName = namedComponent.getComponentName();
        String methodName = namedComponent.getName();
        if (methodName == null) {
            return null;
        }
        List<HaxeNamedComponent> filteredSubItems =
            ContainerUtil.filter(subItems, component -> methodName.equals(component.getName()));
        if (filteredSubItems.isEmpty() || componentName == null) {
            return null;
        }
        return new LineMarkerInfo<>(
            componentName,
            componentName.getTextRange(),
            isInterface ? PlatformIconGroup.gutterImplementedmethod() : PlatformIconGroup.gutterOverridenmethod(),
            Pass.UPDATE_ALL,
            element -> isInterface
                ? DaemonLocalize.methodIsImplementedTooMany().get()
                : DaemonLocalize.methodIsOverriddenTooMany().get(),
            (e, elt) -> {
                LocalizeValue title = isInterface
                    ? DaemonLocalize.navigationTitleImplementationMethod(namedComponent.getName(), filteredSubItems.size())
                    : DaemonLocalize.navigationTitleOverriderMethod(namedComponent.getName(), filteredSubItems.size());

                Application.get().getInstance(PsiTargetNavigationService.class)
                    .newNavigator(() -> HaxeResolveUtil.getComponentNames(filteredSubItems))
                    .title(title)
                    .findUsagesTitle(LocalizeValue.localizeTODO("Implementations of " + namedComponent.getName()))
                    .navigate(e, namedComponent.getProject());
            },
            GutterIconRenderer.Alignment.RIGHT
        );
    }

    @Nullable
    @RequiredReadAction
    private static LineMarkerInfo createImplementationMarker(HaxeClass componentWithDeclarationList, List<HaxeClass> items) {
        HaxeComponentName componentName = componentWithDeclarationList.getComponentName();
        if (componentName == null) {
            return null;
        }
        return new LineMarkerInfo<PsiElement>(
            componentName,
            componentName.getTextRange(),
            componentWithDeclarationList instanceof HaxeInterfaceDeclaration
                ? PlatformIconGroup.gutterImplementedmethod()
                : PlatformIconGroup.gutterOverridenmethod(),
            Pass.UPDATE_ALL,
            element -> DaemonLocalize.methodIsImplementedTooMany().get(),
            (e, elt) -> Application.get().getInstance(PsiTargetNavigationService.class)
                .newNavigator(() -> HaxeResolveUtil.getComponentNames(items))
                .title(DaemonLocalize.navigationTitleSubclass(componentWithDeclarationList.getName(), items.size(), ""))
                .findUsagesTitle(LocalizeValue.localizeTODO("Subclasses of " + componentWithDeclarationList.getName()))
                .navigate(e, componentWithDeclarationList.getProject()),
            GutterIconRenderer.Alignment.RIGHT
        );
    }

    @Nonnull
    @Override
    public Language getLanguage() {
        return HaxeLanguage.INSTANCE;
    }
}
