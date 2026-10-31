package com.intellij.plugins.haxe.lang.psi.indexes.filebased.indexer;

import com.intellij.plugins.haxe.lang.psi.HaxeFile;
import com.intellij.plugins.haxe.lang.psi.HaxeModule;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexUtil;
import com.intellij.plugins.haxe.model.HaxeModuleModel;
import consulo.index.io.DataIndexer;
import consulo.language.psi.stub.FileContent;
import org.jspecify.annotations.NonNull;

import java.util.Map;

import static com.intellij.plugins.haxe.lang.psi.indexes.utils.HaxeIndexDataUtil.createIndexData;

public class HaxeModuleInPackageIndexer implements DataIndexer<String, HaxeComponentIndexData, FileContent> {

    @Override
    public Map<String, HaxeComponentIndexData> map(@NonNull FileContent inputData) {
        if (inputData.getPsiFile() instanceof HaxeFile haxeFile) {

            if (HaxeIndexUtil.fileBelongToPlatformSpecificStd(haxeFile)) {
                return Map.of();
            }

            HaxeModule module = haxeFile.getHaxeModule();
            if(module != null && module.getModel() instanceof HaxeModuleModel moduleModel ) {
                String packageName = moduleModel.getPackageName();
                return Map.of(packageName, createIndexData(moduleModel));
            }
        }
        return Map.of();
    }

}
