package io.testsmell.cli;

import io.testsmell.core.AnalysisListener;
import io.testsmell.model.ClassSmellResult;
import io.testsmell.model.SmellDetail;

import java.io.PrintWriter;
import java.nio.file.Path;

final class CliProgressListener implements AnalysisListener {

    private final PrintWriter err;
    private final boolean verbose;
    private final boolean progressEnabled;

    private volatile int current;
    private volatile int total;

    CliProgressListener(PrintWriter err, boolean verbose, boolean progressEnabled) {
        this.err = err;
        this.verbose = verbose;
        this.progressEnabled = progressEnabled;
    }

    @Override
    public void onFileStarted(Path filePath) {
        if (!progressEnabled) {
            return;
        }

        int resolvedTotal = Math.max(1, total);
        int resolvedCurrent = Math.min(Math.max(1, current + 1), resolvedTotal);
        err.printf("[%d/%d] Analyzing: %s%n", resolvedCurrent, resolvedTotal, fileName(filePath));
        err.flush();
    }

    @Override
    public void onFileCompleted(Path filePath, ClassSmellResult result) {
        if (verbose) {
            int methods = result == null ? 0 : result.methods().size();
            err.printf("Completed: %s (%d test method(s))%n", fileName(filePath), methods);
            err.flush();
        }
    }

    @Override
    public void onFileFailed(Path filePath, Exception exception) {
        if (progressEnabled || verbose) {
            String message = exception == null || exception.getMessage() == null
                    ? "unknown error"
                    : exception.getMessage();
            err.printf("Failed: %s (%s)%n", fileName(filePath), message);
            err.flush();
        }
    }

    @Override
    public void onSmellFound(String smellName, SmellDetail detail) {
        if (!verbose) {
            return;
        }

        int count = detail == null ? 0 : detail.count();
        String severity = detail == null ? "INFO" : detail.severity();
        err.printf("Detected: %s (count=%d, severity=%s)%n", smellName, count, severity);
        err.flush();
    }

    @Override
    public void onProgress(int current, int total) {
        this.current = Math.max(0, current);
        this.total = Math.max(0, total);
    }

    private String fileName(Path filePath) {
        if (filePath == null) {
            return "<unknown>";
        }
        if (filePath.getFileName() == null) {
            return filePath.toString();
        }
        return filePath.getFileName().toString();
    }
}
