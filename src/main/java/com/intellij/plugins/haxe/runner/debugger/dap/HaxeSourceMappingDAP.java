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
package com.intellij.plugins.haxe.runner.debugger.dap;

import consulo.execution.debugger.dap.protocol.*;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * A {@link DAP} whose stack frames carry absolute source paths. Haxe debug
 * adapters report a frame's file as the compiler recorded it - relative to a
 * classpath root ({@code Main.hx}, {@code pkg/Foo.hx}) - while the platform
 * DAP layer opens {@code source.path} as a local file; the resolver maps the
 * recorded path to the project file.
 */
public final class HaxeSourceMappingDAP implements DAP {
  /** The local path of a frame's recorded source, or null to leave the frame as it came. */
  @FunctionalInterface
  public interface SourceResolver {
    @Nullable String resolve(Source source, StackFrame frame);
  }

  private final DAP myDelegate;
  private final SourceResolver myResolver;

  public HaxeSourceMappingDAP(DAP delegate, SourceResolver resolver) {
    myDelegate = delegate;
    myResolver = resolver;
  }

  private StackTraceResult mapSources(StackTraceResult result) {
    if (result == null || result.stackFrames == null) {
      return result;
    }
    for (StackFrame frame : result.stackFrames) {
      Source source = frame.source;
      if (source == null || source.path == null) {
        continue;
      }
      String resolved = myResolver.resolve(source, frame);
      if (resolved != null) {
        source.path = resolved;
      }
    }
    return result;
  }

  @Override
  public CompletableFuture<Capabilities> initialize(InitializeRequestArguments arguments) {
    return myDelegate.initialize(arguments);
  }

  @Override
  public CompletableFuture<Object> startDebugging(StartDebuggingRequestArguments arguments) {
    return myDelegate.startDebugging(arguments);
  }

  @Override
  public CompletableFuture<Object> launch(LaunchRequestArguments arguments) {
    return myDelegate.launch(arguments);
  }

  @Override
  public CompletableFuture<ContinueResult> continue_(ContinueArguments arguments) {
    return myDelegate.continue_(arguments);
  }

  @Override
  public CompletableFuture<Object> configurationDone(ConfigurationDoneArguments arguments) {
    return myDelegate.configurationDone(arguments);
  }

  @Override
  public CompletableFuture<SetBreakpointsResult> setBreakpoints(SetBreakpointsArguments arguments) {
    return myDelegate.setBreakpoints(arguments);
  }

  @Override
  public CompletableFuture<StackTraceResult> stackTrace(StackTraceArguments arguments) {
    return myDelegate.stackTrace(arguments).thenApply(this::mapSources);
  }

  @Override
  public CompletableFuture<Object> pause(PauseArguments arguments) {
    return myDelegate.pause(arguments);
  }

  @Override
  public CompletableFuture<ScopesResult> scopes(ScopesArguments arguments) {
    return myDelegate.scopes(arguments);
  }

  @Override
  public CompletableFuture<VariablesResult> variables(VariablesArguments arguments) {
    return myDelegate.variables(arguments);
  }

  @Override
  public CompletableFuture<ThreadsResult> threads(ThreadsArguments arguments) {
    return myDelegate.threads(arguments);
  }

  @Override
  public CompletableFuture<Object> attach(AttachRequestArguments arguments) {
    return myDelegate.attach(arguments);
  }

  @Override
  public CompletableFuture<Object> next(NextArguments arguments) {
    return myDelegate.next(arguments);
  }

  @Override
  public CompletableFuture<Object> stepIn(StepInArguments arguments) {
    return myDelegate.stepIn(arguments);
  }

  @Override
  public CompletableFuture<Object> stepOut(StepOutArguments arguments) {
    return myDelegate.stepOut(arguments);
  }

  @Override
  public CompletableFuture<EvaluateResult> evaluate(EvaluateArguments arguments) {
    return myDelegate.evaluate(arguments);
  }

  @Override
  public CompletableFuture<DisassembleResult> disassemble(DisassembleArguments arguments) {
    return myDelegate.disassemble(arguments);
  }

  @Override
  public CompletableFuture<ReadMemoryResult> readMemory(ReadMemoryArguments arguments) {
    return myDelegate.readMemory(arguments);
  }

  @Override
  public CompletableFuture<SetBreakpointsResult> setFunctionBreakpoints(SetFunctionBreakpointsArguments arguments) {
    return myDelegate.setFunctionBreakpoints(arguments);
  }

  @Override
  public CompletableFuture<LocationsResult> locations(LocationsArguments arguments) {
    return myDelegate.locations(arguments);
  }

  @Override
  public CompletableFuture<Object> disconnect(DisconnectArguments arguments) {
    return myDelegate.disconnect(arguments);
  }

  @Override
  public CompletableFuture<Object> terminate(TerminateArguments arguments) {
    return myDelegate.terminate(arguments);
  }

  @Override
  public <R> CompletableFuture<R> request(String requestName, Object arguments, Class<R> resultClass) {
    return myDelegate.request(requestName, arguments, resultClass);
  }

  @Override
  public <V, T extends Supplier<V>> void registerEvent(Class<T> eventClass, Consumer<V> value) {
    myDelegate.registerEvent(eventClass, value);
  }

  @Override
  public void close() {
    myDelegate.close();
  }
}
