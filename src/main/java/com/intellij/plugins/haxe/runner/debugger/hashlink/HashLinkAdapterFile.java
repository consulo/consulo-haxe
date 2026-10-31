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
package com.intellij.plugins.haxe.runner.debugger.hashlink;

import com.intellij.plugins.haxe.HaxeDebuggerBundle;
import consulo.container.boot.ContainerPathManager;
import consulo.process.ExecutionException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * The HashLink debug adapter bytecode, bundled as a plugin resource (built by
 * {@code tools/build-hl-adapter.sh}) and copied to the system directory for
 * {@code hl} to load: one file per adapter build, so an update never runs a
 * stale copy and a running session's file is never overwritten.
 */
final class HashLinkAdapterFile {
  private static final String RESOURCE = "/adapter/hl-debug-adapter.hl";

  private HashLinkAdapterFile() {
  }

  static Path get() throws ExecutionException {
    byte[] bytes;
    try (InputStream stream = HashLinkAdapterFile.class.getResourceAsStream(RESOURCE)) {
      if (stream == null) {
        throw new ExecutionException(HaxeDebuggerBundle.message("haxe.hl.adapter.missing", RESOURCE));
      }
      bytes = stream.readAllBytes();
    }
    catch (IOException e) {
      throw new ExecutionException(e.getMessage(), e);
    }

    Path directory = ContainerPathManager.get().getSystemDir().resolve("haxe").resolve("hl-debug-adapter");
    Path target = directory.resolve("hl-debug-adapter-" + shortHash(bytes) + ".hl");
    if (Files.isRegularFile(target)) {
      return target;
    }
    try {
      Files.createDirectories(directory);
      // written aside and moved, so a concurrent session never loads a half-written file
      Path temporary = Files.createTempFile(directory, "hl-debug-adapter", ".tmp");
      Files.write(temporary, bytes);
      Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      return target;
    }
    catch (IOException e) {
      throw new ExecutionException(HaxeDebuggerBundle.message("haxe.hl.adapter.missing", target.toString()), e);
    }
  }

  private static String shortHash(byte[] bytes) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(bytes);
      return HexFormat.of().formatHex(digest, 0, 8);
    }
    catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
