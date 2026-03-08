package io.testsmell.core;

import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.SmellDetail;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;

public final class LoggingAnalysisListener implements AnalysisListener {

    private static final Logger LOGGER = LoggerFactory.getLogger(LoggingAnalysisListener.class);

    @Override
    public void onFileStarted(Path filePath) {
        LOGGER.info("Analyzing file: {}", filePath);
    }

    @Override
    public void onFileCompleted(Path filePath, ClassSmellResult result) {
        LOGGER.info(
                "Completed file: {} (class={}, methods={})",
                filePath,
                result.className(),
                result.methods().size());
    }

    @Override
    public void onFileFailed(Path filePath, Exception exception) {
        LOGGER.warn("Failed file analysis: {}", filePath, exception);
    }

    @Override
    public void onSmellFound(String smellName, SmellDetail detail) {
        LOGGER.debug(
                "Smell detected: {} (count={}, severity={})",
                smellName,
                detail.count(),
                detail.severity());
    }

    @Override
    public void onProgress(int current, int total) {
        LOGGER.info("Analysis progress: {}/{}", current, total);
    }
}