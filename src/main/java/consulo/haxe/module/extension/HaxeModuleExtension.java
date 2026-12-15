/*
 * Copyright 2013-2014 must-be.org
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
package consulo.haxe.module.extension;

import jakarta.annotation.Nullable;
import consulo.module.Module;
import consulo.language.util.ModuleUtilCore;
import com.intellij.plugins.haxe.config.sdk.HaxeSdkType;
import consulo.content.bundle.SdkType;
import consulo.module.content.layer.ModuleRootLayer;
import consulo.module.extension.ModuleExtensionWithSdk;
import consulo.module.content.layer.extension.ModuleExtensionWithSdkBase;
import org.jdom.Element;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.annotation.Nonnull;

/**
 * @author VISTALL
 * @since 13:54/16.06.13
 */
public class HaxeModuleExtension extends ModuleExtensionWithSdkBase<HaxeModuleExtension>
{
	public HaxeModuleExtension(@Nonnull String id, @Nonnull ModuleRootLayer module)
	{
		super(id, module);
	}

	/**
	 * The module's own conditional compilation defines ({@code -D}), as the user wrote
	 * them: {@code name} or {@code name=value}. They apply on top of the defines the
	 * file's build file sets, when evaluating {@code #if}.
	 */
	protected final List<String> myDefines = new ArrayList<>();

	public List<String> getDefines()
	{
		return Collections.unmodifiableList(myDefines);
	}

	/** {@link #getDefines()} as name to value; a define without a value counts as {@code "1"}, as haxe does. */
	public Map<String, String> getDefinesMap()
	{
		return parseDefines(myDefines);
	}

	/** The defines as compiler arguments: {@code -D name} or {@code -D name=value}. */
	public List<String> getDefineArguments()
	{
		List<String> arguments = new ArrayList<>();
		for(Map.Entry<String, String> define : getDefinesMap().entrySet())
		{
			arguments.add("-D");
			arguments.add("1".equals(define.getValue()) ? define.getKey() : define.getKey() + "=" + define.getValue());
		}
		return arguments;
	}

	/** {@link #getDefineArguments()} of the module's Haxe extension; empty without one. */
	public static List<String> defineArgumentsOf(@Nullable Module module)
	{
		HaxeModuleExtension extension = module == null ? null : ModuleUtilCore.getExtension(module, HaxeModuleExtension.class);
		return extension == null ? List.of() : extension.getDefineArguments();
	}

	public static Map<String, String> parseDefines(List<String> defines)
	{
		Map<String, String> result = new LinkedHashMap<>();
		for(String define : defines)
		{
			String trimmed = define.trim();
			if(trimmed.isEmpty())
			{
				continue;
			}
			int equals = trimmed.indexOf('=');
			String name = equals < 0 ? trimmed : trimmed.substring(0, equals).trim();
			String value = equals < 0 ? "1" : trimmed.substring(equals + 1).trim();
			// haxe accepts dashes in define names and reads them as underscores
			result.put(name.replace('-', '_'), value);
		}
		return result;
	}

	@Override
	public void commit(HaxeModuleExtension mutableModuleExtension)
	{
		super.commit(mutableModuleExtension);
		myDefines.clear();
		myDefines.addAll(mutableModuleExtension.myDefines);
	}

	@Override
	public boolean isModifiedImpl(ModuleExtensionWithSdk<HaxeModuleExtension> originExtension)
	{
		return super.isModifiedImpl(originExtension) || !myDefines.equals(((HaxeModuleExtension) originExtension).myDefines);
	}

	@Override
	protected void getStateImpl(Element element)
	{
		super.getStateImpl(element);
		for(String define : myDefines)
		{
			element.addContent(new Element("define").setText(define));
		}
	}

	@Override
	protected void loadStateImpl(Element element)
	{
		super.loadStateImpl(element);
		myDefines.clear();
		for(Element defineElement : element.getChildren("define"))
		{
			myDefines.add(defineElement.getText());
		}
	}

	@Nonnull
	@Override
	public Class<? extends SdkType> getSdkTypeClass()
	{
		return HaxeSdkType.class;
	}
}
