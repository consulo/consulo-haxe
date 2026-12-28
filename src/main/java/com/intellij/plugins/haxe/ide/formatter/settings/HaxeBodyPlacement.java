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
package com.intellij.plugins.haxe.ide.formatter.settings;

/**
 * Where the body of a statement goes when it is not a block, hxformat's {@code sameLine.*Body}.
 *
 * @author VISTALL
 * @since 2026-12-28
 */
public enum HaxeBodyPlacement {
    /**
     * Left to "keep control statement in one line": {@link #KEEP} while it is on, {@link #NEXT_LINE} otherwise.
     */
    DEFAULT,
    NEXT_LINE,
    SAME_LINE,
    /**
     * As it is written.
     */
    KEEP
}
