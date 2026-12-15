package com.intellij.plugins.haxe.v2.buildtools.server;
import consulo.annotation.component.TopicAPI;
import consulo.annotation.component.ComponentScope;


/**
 * Project message bus topic for compilation-server state changes: a server
 * started, stopped, died or moved to a new port. Delivered on the EDT.
 */
@FunctionalInterface
// Consulo: topics are the listener classes themselves
@TopicAPI(ComponentScope.PROJECT)
public interface HaxeCompilationServerListener {


  void serverStateChanged();
}
