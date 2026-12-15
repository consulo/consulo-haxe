package com.intellij.plugins.haxe.lang.psi.indexes.filebased.externalizer;

import com.intellij.plugins.haxe.HaxeComponentType;
import com.intellij.plugins.haxe.lang.psi.indexes.filebased.data.HaxeComponentIndexData;
import consulo.index.io.data.DataExternalizer;
import consulo.index.io.data.IOUtil;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

public class HaxeComponentExternalizer implements DataExternalizer<HaxeComponentIndexData> {

    public static final  HaxeComponentExternalizer INSTANCE = new HaxeComponentExternalizer();

    @Override
    public void save(DataOutput out, HaxeComponentIndexData value) throws IOException {
        HaxeFqnExternalizer.INSTANCE.save(out, value.getFqn());
        IOUtil.writeUTF(out, value.getName());
        out.writeInt(value.getType().getKey());
        IOUtil.writeStringList(out, value.getTargets());
        out.writeBoolean(value.isPublic());
        out.writeBoolean(value.isVisibilityInherited());
    }

    @Override
    public HaxeComponentIndexData read(DataInput in) throws IOException {
        HaxeComponentIndexData data = new HaxeComponentIndexData();
        read(in, data);
        return data;
    }

    public HaxeComponentIndexData read(DataInput in, HaxeComponentIndexData data) throws IOException {
        data.setFqn(HaxeFqnExternalizer.INSTANCE.read(in));
        data.setName(IOUtil.readUTF(in));
        data.setType(HaxeComponentType.valueOf(in.readInt()));
        data.setTargets(IOUtil.readStringList(in));
        data.setPublic(in.readBoolean());
        data.setVisibilityInherited(in.readBoolean());
        return data;
    }
}
