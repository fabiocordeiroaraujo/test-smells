package io.testsmell.core;

import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.SmellDetail;

import java.nio.file.Path;

public final class NoOpAnalysisListener implements AnalysisListener {

    public static final NoOpAnalysisListener INSTANCE = new NoOpAnalysisListener();

    private NoOpAnalysisListener() {
    }

    @Override
    public void onFileStarted(Path filePath) {
    }

    @Override
    public void onFileCompleted(Path filePath, ClassSmellResult result) {
    }

    @Override
    public void onFileFailed(Path filePath, Exception exception) {
    }

    @Override
    public void onSmellFound(String smellName, SmellDetail detail) {
    }

    @Override
    public void onProgress(int current, int total) {
    }
}