package com.intellij.plugins.haxe.lang.psi.indexes.filebased.extension;

import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeSdkInputFilter;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.externalizer.HaxeComponentExternalizer;
import consulo.language.psi.stub.FileBasedIndex;
import consulo.language.psi.stub.FileBasedIndexExtension;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.EnumeratorStringDescriptor;
import consulo.index.io.KeyDescriptor;

public abstract class HaxeComponentBaseIndex  extends FileBasedIndexExtension<String, HaxeComponentIndexData> {

    @Override
    public KeyDescriptor<String> getKeyDescriptor() {
        return EnumeratorStringDescriptor.INSTANCE;
    }

    @Override
    public FileBasedIndex.InputFilter getInputFilter() {
        return HaxeSdkInputFilter.INSTANCE;
    }

    @Override
    public DataExternalizer<HaxeComponentIndexData> getValueExternalizer() {
        return HaxeComponentExternalizer.INSTANCE;
    }

    @Override
    public boolean dependsOnFileContent() {
        return true;
    }

    public boolean traceKeyHashToVirtualFileMapping() {
        return true;
    }
}
