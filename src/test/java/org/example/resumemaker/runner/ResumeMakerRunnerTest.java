package org.example.resumemaker.runner;

import org.example.resumemaker.service.ResumePdfService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import java.nio.file.Path;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ResumeMakerRunnerTest {
    @Mock
    private ResumePdfService resumePdfService;

    @InjectMocks
    private ResumeMakerRunner runner;

    @Test
    void run_withValidInputAndOutputArgs_invokesGenerateService() throws Exception {
        // Arrange
        var args = new DefaultApplicationArguments(
                "--input=data/company-a.yml",
                "--output=out/company-a.pdf"
        );

        // Act
        runner.run(args);

        // Assert
        assertThat(runner.getExitCode()).isZero();
        verify(resumePdfService).generate(
                Path.of("data/company-a.yml"),
                Path.of("out/company-a.pdf")
        );
    }

    @ParameterizedTest
    @MethodSource("invalidArgsProvider")
    void run_withMissingOrBlankArgs_skipsGeneration(String[] rawArgs) throws Exception {
        // Arrange
        var args = new DefaultApplicationArguments(rawArgs);

        // Act
        runner.run(args);

        // Assert: Service should never be called when required arguments are incomplete
        assertThat(runner.getExitCode()).isEqualTo(1);
        verifyNoInteractions(resumePdfService);
    }

    private static Stream<Arguments> invalidArgsProvider() {
        return Stream.of(
                Arguments.of((Object) new String[]{"--input=a", "--output=  "}),
                Arguments.of((Object) new String[]{"--input=a", "--input=b", "--output=c"}),
                Arguments.of((Object) new String[]{}),                                      // No arguments
                Arguments.of((Object) new String[]{"--input=data/company-a.yml"}),          // Missing --output
                Arguments.of((Object) new String[]{"--output=out/company-a.pdf"}),          // Missing --input
                Arguments.of((Object) new String[]{"--input", "--output=out/company-a.pdf"}), // Blank --input value
                Arguments.of((Object) new String[]{"--input=data/company-a.yml", "--output="}) // Empty --output value
        );
    }

}
