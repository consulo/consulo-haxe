package com.intellij.plugins.haxe.ide.quickfix.typedialog;

import consulo.ui.ex.InputValidator;

import java.util.function.Predicate;
import java.util.regex.Pattern;

public class HaxeTypeQnameNameValidator implements InputValidator {
    private final static Predicate<String> qNameTest = Pattern.compile("([^<>:()\\[\\]])+(\\.[^<>:()\\[\\]]+)*").asMatchPredicate();

    @Override
    public boolean checkInput(String inputString) {
        return isValid(inputString);
    }

    @Override
    public boolean canClose(String inputString) {
        return isValid(inputString);
    }

    private static boolean isValid(String inputString) {
//        PsiDirectoryFactory.getInstance(myProject).isValidPackageName()
        if(!qNameTest.test(inputString)) return false;
        int index = inputString.lastIndexOf(".");
        return Character.isUpperCase(inputString.charAt(index+1));
    }
}
