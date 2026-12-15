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
package com.intellij.plugins.haxe.runner.nodejs;

import com.github.kklisura.cdt.services.WebSocketService;
import com.github.kklisura.cdt.services.exceptions.WebSocketServiceException;
import consulo.application.Application;
import consulo.http.ws.WebSocketConnectionBuilderFactory;
import consulo.http.ws.WebSocketSession;
import consulo.platform.Platform;
import org.jspecify.annotations.Nullable;

import java.net.URI;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * The Chrome DevTools protocol connection to node's inspector, over the
 * platform's WebSocket client (as consulo-nodejs connects its own sessions).
 */
final class HaxeNodeWebSocketConnection implements WebSocketService {
  private final List<Consumer<String>> myConsumers = new CopyOnWriteArrayList<>();
  private volatile @Nullable WebSocketSession mySession;

  HaxeNodeWebSocketConnection(String wsUrl) throws Exception {
    WebSocketConnectionBuilderFactory factory = Application.get().getInstance(WebSocketConnectionBuilderFactory.class);
    mySession = factory.newBuilder(Platform.current())
      .onText((session, message) -> {
        for (Consumer<String> consumer : myConsumers) {
          consumer.accept(message);
        }
      })
      .connect(wsUrl);
  }

  @Override
  public void connect(URI uri) throws WebSocketServiceException {
    throw new UnsupportedOperationException();
  }

  @Override
  public void send(String message) throws WebSocketServiceException {
    WebSocketSession session = mySession;
    if (session != null) {
      session.send(message);
    }
  }

  @Override
  public void addMessageHandler(Consumer<String> consumer) throws WebSocketServiceException {
    myConsumers.add(consumer);
  }

  @Override
  public void close() {
    WebSocketSession session = mySession;
    mySession = null;
    if (session != null) {
      session.close();
    }
  }

  @Override
  public boolean closed() {
    return mySession == null;
  }
}
