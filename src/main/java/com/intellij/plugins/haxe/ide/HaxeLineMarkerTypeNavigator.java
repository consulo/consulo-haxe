
package com.intellij.plugins.haxe.ide;

import consulo.language.editor.gutter.GutterIconNavigationHandler;
import consulo.project.Project;
import consulo.application.util.RecursionGuard;
import consulo.application.util.RecursionManager;
import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeInheritanceDefinitionsUtil;
import com.intellij.plugins.haxe.lang.psi.*;
import com.intellij.plugins.haxe.model.type.HaxeTypeResolver;
import com.intellij.plugins.haxe.model.type.ResultHolder;
import com.intellij.plugins.haxe.model.type.SpecificHaxeClassReference;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.NavigatablePsiElement;
import consulo.language.psi.PsiElement;
import consulo.language.psi.util.PsiTreeUtil;
import lombok.CustomLog;
import org.jspecify.annotations.Nullable;

import java.util.*;
import consulo.application.Application;
import consulo.language.editor.ui.navigation.PsiTargetNavigationService;
import consulo.localize.LocalizeValue;
import java.util.List;
import consulo.ui.event.ComponentEvent;

@CustomLog
abstract class HaxeLineMarkerTypeNavigator implements GutterIconNavigationHandler<PsiElement> {

    protected final HaxeComponentType componentType;
    protected final String componentName;
    protected final boolean searchSuper;
    protected final boolean searchSub;
    private final boolean typeDefs;

    public HaxeLineMarkerTypeNavigator(HaxeComponentType componentType, String componentName, boolean searchSuper, boolean searchSub, boolean typeDefs) {
        super();
        this.componentType = componentType;
        this.componentName = componentName;
        this.searchSuper = searchSuper;
        this.searchSub = searchSub;
        this.typeDefs = typeDefs;
    }

    @Override
    public void navigate(ComponentEvent<?> event, PsiElement element) {

        HaxeClass haxeClass = PsiTreeUtil.getStubOrPsiParentOfType(element, HaxeClass.class);
        if (haxeClass == null) {
            log.warn("No HaxeClass for navigation");
            return;
        }

        Project project = element.getProject();
        List<HaxeNamedComponent> relatedComponents = findRelatedComponents(haxeClass);

        int itemCount = relatedComponents.size();

        NavigatablePsiElement[] psiElements = mapToNavigablePsiArray(relatedComponents);
        String popupTitle = getPopupTitle(itemCount);
        String tabTitle = getTabTitle();

        Application.get().getInstance(PsiTargetNavigationService.class)
                .<NavigatablePsiElement>newNavigator(() -> List.of(psiElements))
                .title(LocalizeValue.of(popupTitle))
                .findUsagesTitle(LocalizeValue.of(tabTitle))
                .navigate(event, project);
    }


    protected abstract String getTabTitle();

    protected abstract String getPopupTitle(int itemCount);

    private List<HaxeNamedComponent> findRelatedComponents(HaxeClass haxeClass) {
        List<HaxeNamedComponent> relatedComponents = new ArrayList<>();
        if (!typeDefs) {
            if (searchSub) relatedComponents.addAll(findRelatedSubTypes(haxeClass));
            if (searchSuper) relatedComponents.addAll(findRelatedSuperTypes(haxeClass));
        }else {
            if (searchSub) relatedComponents.addAll(findTypedefSource(haxeClass));
            if (searchSuper) relatedComponents.addAll(findTypedefTarget(haxeClass));
        }

        return relatedComponents;
    }

    private static NavigatablePsiElement[] mapToNavigablePsiArray(List<HaxeNamedComponent> relatedComponents) {
        return HaxeResolveUtil.getComponentNames(relatedComponents).toArray(NavigatablePsiElement[]::new);
    }

    private static List<HaxeNamedComponent> findRelatedSubTypes(HaxeClass haxeClass) {
        return HaxeResolveUtil.tryResolveClassesByQName(haxeClass.getHaxeExtendsList())
                .stream()
                .map(HaxeNamedComponent.class::cast)
                .toList();
    }

    private static List<HaxeNamedComponent> findRelatedSuperTypes(HaxeClass haxeClass) {
        Collection<HaxeClass> classCollection = HaxeInheritanceDefinitionsUtil.getItemsByQNameFirstLevelChildrenOnly(haxeClass);
        Set<HaxeClass> classSet = new HashSet<>();
        classCollection.forEach( hx -> {
            classSet.add(hx);
            classSet.addAll(collectSupers(hx));
        });
        return classSet
                .stream()
                .map(HaxeNamedComponent.class::cast)
                .toList();

    }

    private static final RecursionGuard<HaxeClass> collectSupersRecursionGuard = RecursionManager.createGuard("collectSupersRecursionGuard");

    private static Collection<? extends HaxeClass> collectSupers(HaxeClass hx) {
        List<HaxeClass> result = collectSupersRecursionGuard.doPreventingRecursion(hx, true, () -> {
            List<HaxeClass> hierarchyList = new ArrayList<>();
            Collection<HaxeClass> haxeClasses = HaxeInheritanceDefinitionsUtil.getItemsByQNameFirstLevelChildrenOnly(hx);
            haxeClasses.forEach(aClass -> hierarchyList.addAll(collectSupers(aClass)));
            hierarchyList.addAll(haxeClasses);

            return hierarchyList;
        });

        return result != null ? result : List.of();
    }

    private static List<HaxeNamedComponent> findTypedefTarget(HaxeClass haxeClass) {
        HaxeClass underlyingType = resolveTypedefTargetClass(haxeClass);
        if(underlyingType == null) return List.of();
        return List.of(underlyingType);
    }
    private static List<HaxeNamedComponent> findTypedefSource(HaxeClass haxeClass) {
        return HaxeInheritanceDefinitionsUtil.getItemsByQNameFirstLevelChildrenOnly(haxeClass)
                .stream()
                .filter(HaxeTypedefDeclaration.class::isInstance)
                .map(HaxeNamedComponent.class::cast)
                .toList();
    }

    private static @Nullable HaxeClass resolveTypedefTargetClass(HaxeClass haxeClass) {
        if( haxeClass instanceof HaxeTypedefDeclaration typedefDeclaration) {
            HaxeTypeOrAnonymous typeOrAnonymous = typedefDeclaration.getTypeOrAnonymous();
            if (typeOrAnonymous != null) {
                ResultHolder typeFromTypeOrAnonymous = HaxeTypeResolver.getTypeFromTypeOrAnonymous(typeOrAnonymous);
                SpecificHaxeClassReference classType = typeFromTypeOrAnonymous.getClassType();
                if(classType != null ) {
                    return classType.getHaxeClass();
                }
            }
        }
        return null;
    }


}
