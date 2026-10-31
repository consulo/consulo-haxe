package com.intellij.plugins.haxe.model.type;

import consulo.project.Project;
import com.intellij.openapi.util.Key;
import consulo.component.util.ModificationTracker;
import com.intellij.plugins.haxe.lang.psi.HaxeClass;
import com.intellij.plugins.haxe.util.HaxeResolveUtil;
import consulo.language.psi.PsiElement;
import consulo.application.util.CachedValueProvider;
import consulo.application.util.CachedValuesManager;
import consulo.application.util.ParameterizedCachedValue;

public class HaxeConstraintsTypeUtil {

    private static final Key<ParameterizedCachedValue<HaxeClass, PsiElement>> CONSTRUCTABLE_KEY = Key.create("CONSTRUCTABLE_KEY");
    public static final String QNAME_CONSTRUCTIBLE = "haxe.Constraints.Constructible";

    public static SpecificHaxeClassReference createConstructable(PsiElement context, ResultHolder specific) {
        HaxeClass classByQName = getConstructableType(context);
        HaxeClassReference reference = classByQName != null
                ? new HaxeClassReference(classByQName.getModel(), context)
                : HaxeClassReference.createNoModelClassReference(QNAME_CONSTRUCTIBLE, context);

        return SpecificHaxeClassReference.withGenerics(reference, new ResultHolder[]{specific});
    }

    public static HaxeClass getConstructableType(PsiElement context) {
        return getCachedConstructable(context, context.getProject());
    }

    private static HaxeClass getCachedConstructable(PsiElement context, Project project) {
        return CachedValuesManager.getManager(project).getParameterizedCachedValue(project, CONSTRUCTABLE_KEY, c -> {
            HaxeClass haxeClass = HaxeResolveUtil.findClassByQName(QNAME_CONSTRUCTIBLE, c);
            return new CachedValueProvider.Result<>(haxeClass, ModificationTracker.EVER_CHANGED);
        }, false, context);
    }
}
