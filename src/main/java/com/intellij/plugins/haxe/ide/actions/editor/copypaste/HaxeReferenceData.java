package com.intellij.plugins.haxe.ide.actions.editor.copypaste;

import org.jspecify.annotations.Nullable;

import java.awt.datatransfer.DataFlavor;
import java.io.Serializable;

// Consulo: IntelliJ's ReferenceData base class does not exist; its fields are declared here (as consulo-java's JavaReferenceData does)
public class HaxeReferenceData implements Cloneable, Serializable {
    public static @Nullable DataFlavor ourFlavor;

    public int startOffset;
    public int endOffset;
    public final String qClassName;
    public final @Nullable String staticMemberName;

    public final boolean isStatic;
    public final boolean isExtensionMethod;

    public HaxeReferenceData(int startOffset, int endOffset, String qualifiedName, boolean isStatic, boolean isExtensionMethod) {
        this.startOffset = startOffset;
        this.endOffset = endOffset;
        this.qClassName = qualifiedName;
        this.staticMemberName = null;
        this.isStatic = isStatic;
        this.isExtensionMethod = isExtensionMethod;
    }

    @Override
    public Object clone() {
        try {
            return super.clone();
        } catch (Exception exception) {
            throw new RuntimeException();
        }
    }

    public static @Nullable DataFlavor getDataFlavor() {
        if (ourFlavor != null) {
            return ourFlavor;
        } else {
            try {
                ourFlavor = new DataFlavor("application/x-haxe-local-objectref;class=" + HaxeReferenceData.class.getName(), "HaxeReferenceData", HaxeReferenceData.class.getClassLoader());
            } catch (IllegalArgumentException | ClassNotFoundException | NoClassDefFoundError var1) {
                return null;
            }

            return ourFlavor;
        }
    }
}
