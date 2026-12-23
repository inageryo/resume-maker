package org.example.resumemaker.runner;

import lombok.RequiredArgsConstructor;
import org.example.resumemaker.service.ResumeInputException;
import org.example.resumemaker.service.ResumePdfService;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ResumeMakerRunner implements ApplicationRunner, ExitCodeGenerator {
    private final ResumePdfService resumePdfService;
    private int exitCode;

    @Override
    public void run(@NonNull ApplicationArguments args) {
        exitCode = 1;
        try {
            var input = requiredPath(args, "input");
            var output = requiredPath(args, "output");
            resumePdfService.generate(input, output);
            exitCode = 0;
        } catch (ResumeInputException e) {
            System.err.println("ERROR: " + e.getMessage());
        } catch (JacksonException e) {
            System.err.println("ERROR: Cannot read the input YAML. Check the file, syntax, and field types.");
        } catch (InvalidPathException e) {
            System.err.println("ERROR: Invalid file path.");
        } catch (IOException | RuntimeException e) {
            // Library exceptions can contain paths, personal data, or fragments of YAML.
            System.err.println("ERROR: Cannot generate the PDF. Check the input, photo, and output permissions.");
        }
    }

    private Path requiredPath(ApplicationArguments args, String name) {
        List<String> values = args.getOptionValues(name);
        if (values == null || values.size() != 1 || values.getFirst().isBlank()) {
            throw new ResumeInputException("Specify --" + name + " exactly once with a nonblank path. "
                    + "Usage: --input=<path/to/resume.yaml> --output=<path/to/resume.pdf>");
        }
        return Path.of(values.getFirst());
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
