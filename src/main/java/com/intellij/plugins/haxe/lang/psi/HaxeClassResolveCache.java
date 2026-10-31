/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
 * Copyright 2017-2017 Ilya Malanin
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
package com.intellij.plugins.haxe.lang.psi;

import jakarta.inject.Inject;
import consulo.application.progress.ProgressIndicatorProvider;
import consulo.project.Project;
import consulo.language.psi.AnyPsiChangeListener;
import consulo.util.collection.ContainerUtil;
import consulo.component.messagebus.MessageBus;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.ConcurrentMap;
import jakarta.inject.Singleton;
import consulo.annotation.component.ServiceImpl;
import consulo.annotation.component.ServiceAPI;
import consulo.annotation.component.ComponentScope;

/**
 * @author: Fedor.Korotkov
 */
@Singleton
@ServiceImpl
@ServiceAPI(ComponentScope.PROJECT)
public class HaxeClassResolveCache {
  private final ConcurrentMap<HaxeClass, HaxeResolveResult> myMap = ContainerUtil.createConcurrentWeakMap();

  public static HaxeClassResolveCache getInstance(Project project) {
    ProgressIndicatorProvider.checkCanceled(); // We hope this method is being called often enough to cancel daemon processes smoothly
    return project.getService(HaxeClassResolveCache.class);
  }

  @Inject

  public HaxeClassResolveCache(Project project) { project.getMessageBus().connect().subscribe(AnyPsiChangeListener.class, new AnyPsiChangeListener() {
    @Override
    public void beforePsiChanged(boolean isPhysical) {
      myMap.clear();
    }

    @Override
    public void afterPsiChanged(boolean isPhysical) {
    }
  });
  }

  /** Drops every entry; part of the plugin-wide clear ({@code HaxeResolveCaches}), which also runs on roots changes. */
  public void clear() {
    myMap.clear();
  }

  public void put(HaxeClass haxeClass, HaxeResolveResult result) {
    myMap.put(haxeClass, result);
  }

  @Nullable
  public HaxeResolveResult get(HaxeClass haxeClass) {
    return myMap.get(haxeClass);
  }
}
