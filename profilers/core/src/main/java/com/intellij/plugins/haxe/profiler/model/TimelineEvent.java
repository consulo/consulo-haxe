package com.intellij.plugins.haxe.profiler.model;


/**
 * One instant event on a capture's timeline: a mark with a label the program
 * emitted (a tracy message, for example). Times are session-relative
 * nanoseconds; {@code color} is RGB with 0 meaning unspecified.
 */
public record TimelineEvent(int threadId, long timeNs, String text, int color) {
}
