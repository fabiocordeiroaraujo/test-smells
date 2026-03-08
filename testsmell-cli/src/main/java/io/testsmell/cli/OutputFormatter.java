package io.testsmell.cli;

import io.testsmell.model.AnalysisResult;

interface OutputFormatter {

    String format(AnalysisResult result);
}
