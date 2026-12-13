package org.example.resumemaker.runner;

import lombok.RequiredArgsConstructor;
import org.example.resumemaker.service.ResumePdfService;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ResumeMakerRunner implements ApplicationRunner {
    private final ResumePdfService resumePdfService;

    @Override
    public void run(@NonNull ApplicationArguments args) throws Exception {
        Optional<String> inputOpt = getOptionValue(args, "input");
        Optional<String> outputOpt = getOptionValue(args, "output");

        if (inputOpt.isEmpty() || outputOpt.isEmpty()) {
            System.out.println("Usage: --input=<path/to/resume.yml> --output=<path/to/out.pdf>");
            return;
        }

        resumePdfService.generate(Path.of(inputOpt.get()), Path.of(outputOpt.get()));
    }

    private Optional<String> getOptionValue(ApplicationArguments args, String name) {
        if (!args.containsOption(name)) {
            return Optional.empty();
        }
        return Objects.requireNonNull(args.getOptionValues(name)).stream()
                .filter(v -> !v.isBlank())
                .findFirst();
    }
}
