package org.example.resumemaker.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class ResumeDataTest {

    @ParameterizedTest
    @CsvSource({
            "1995-05-15, 2026-05-14, 30", // 誕生日の前日（まだ歳をとらない）
            "1995-05-15, 2026-05-15, 31", // 誕生日当日
            "1995-05-15, 2026-12-13, 31", // 誕生日の後
            "2000-02-29, 2026-02-28, 25", // うるう年（平年の2/28時点）
            "2000-02-29, 2026-03-01, 26"  // うるう年（平年の3/1時点）
    })
    void calculateAge_returnsExactAgeOnTargetDate(LocalDate birthDate, LocalDate targetDate, int expectedAge) {
        var profile = new ResumeData.Profile("山田 太郎", "やまだ たろう", birthDate, null, null, null, null);
        var resume = new ResumeData(targetDate, profile, List.of(), List.of(), "", "");

        assertThat(resume.calculateAge()).isEqualTo(expectedAge);
    }

    @Test
    void calculateAge_whenProfileOrDatesAreNull_returnsZero() {
        var noProfile = new ResumeData(LocalDate.now(), null, List.of(), List.of(), "", "");
        assertThat(noProfile.calculateAge()).isZero();

        var profileWithoutBirth = new ResumeData.Profile("山田 太郎", "やまだ たろう", null, null, null, null, null);
        var noBirthDate = new ResumeData(LocalDate.now(), profileWithoutBirth, List.of(), List.of(), "", "");
        assertThat(noBirthDate.calculateAge()).isZero();
    }
}
