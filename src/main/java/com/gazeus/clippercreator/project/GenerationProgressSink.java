package com.gazeus.clippercreator.project;

@FunctionalInterface
public interface GenerationProgressSink {

    void update(String message, Long clipId);

    static GenerationProgressSink noop() {
        return (message, clipId) -> {
        };
    }
}
