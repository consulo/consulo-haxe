/*
 * Copyright 2000-2013 JetBrains s.r.o.
 * Copyright 2014-2014 AS3Boyan
 * Copyright 2014-2014 Elias Ku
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
/*
 * Copyright 2013-2026 consulo.io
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
package com.intellij.plugins.haxe;

import consulo.localize.LocalizeKey;
import consulo.localize.LocalizeValue;

/**
 * Consulo: messages live in LOCALIZE-LIB ({@code consulo.haxe.HaxeRefactoringBundleLocalize.yaml}, converted from
 * upstream's {@code messages/HaxeRefactoringBundle.properties}); keys are looked up dynamically so upstream call sites stay as they are.
 */
public final class HaxeRefactoringBundle {
  public static final String ID = "consulo.haxe.HaxeRefactoringBundleLocalize";

  private HaxeRefactoringBundle() {
  }

  public static String message(String key, Object... params) {
    return messageValue(key, params).get();
  }

  public static LocalizeValue messageValue(String key, Object... params) {
    // Consulo: localize keys must be valid identifiers - "-" is stored as "_"
    return LocalizeKey.of(ID, key.replace('-', '_')).getValue(params);
  }
}
