package io.testsmell.core;

import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.SmellDetail;

import java.nio.file.Path;

public interface AnalysisListener {

    void onFileStarted(Path filePath);

    void onFileCompleted(Path filePath, ClassSmellResult result);

    void onFileFailed(Path filePath, Exception exception);

    void onSmellFound(String smellName, SmellDetail detail);

    void onProgress(int current, int total);
}
