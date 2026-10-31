package com.intellij.plugins.haxe.model.evaluator.assign;

import com.intellij.plugins.haxe.model.HaxeMethodModel;
import org.jspecify.annotations.Nullable;

public class HaxeFunctionCompatible {

    static public boolean canImplement(@Nullable HaxeMethodModel implementModel, @Nullable HaxeMethodModel interfaceModel) {
        if (interfaceModel == null || implementModel == null) return false;
        return checkThisImplementsThat(interfaceModel, implementModel, false).result;
    }

    static public boolean canOverride(@Nullable HaxeMethodModel baseModel, @Nullable HaxeMethodModel overrideModel) {
        if (baseModel == null || overrideModel == null) return false;
        return checkThisOverrideThat(baseModel, overrideModel, false).result;
    }

    static public HaxeOverrideOrImplementEvaluation checkThisImplementsThat(HaxeMethodModel thisModel, HaxeMethodModel thatModel, boolean makeAnnotations) {
        return new HaxeOverrideOrImplementEvaluation(thisModel, thatModel, makeAnnotations).evaluateImplementation();
    }

    static public HaxeOverrideOrImplementEvaluation checkThisOverrideThat(HaxeMethodModel thisModel, HaxeMethodModel thatModel, boolean makeAnnotations) {
        return new HaxeOverrideOrImplementEvaluation(thisModel, thatModel, makeAnnotations)
                .evaluateOverride();
    }
}

