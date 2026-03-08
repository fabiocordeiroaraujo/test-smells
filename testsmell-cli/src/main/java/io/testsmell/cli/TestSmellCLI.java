package io.testsmell.cli;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Spec;

import java.util.concurrent.Callable;

@Command(
        name = "testsmell",
        mixinStandardHelpOptions = true,
        version = "TestSmellDetector 3.0.0",
        description = "Detects test smells in Java test files.",
        subcommands = {
                AnalyzeCommand.class,
                ListTestsCommand.class,
                LegacyCommand.class
        },
        exitCodeOnInvalidInput = ExitCodes.ERROR,
        exitCodeOnExecutionException = ExitCodes.ERROR
)
public final class TestSmellCLI implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    public static void main(String[] args) {
        CommandLine commandLine = new CommandLine(new TestSmellCLI());
        commandLine.setCaseInsensitiveEnumValuesAllowed(true);
        int exitCode = commandLine.execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        spec.commandLine().usage(spec.commandLine().getOut());
        return ExitCodes.SUCCESS;
    }
}
