package org.example.resumemaker.model;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

public record ResumeData(
        LocalDate date,
        Profile profile,
        List<HistoryItem> histories,
        List<LicenseItem> licenses,
        String motivation,
        String requests
) {
    // 提出日時点の満年齢を自動計算
    public int calculateAge() {
        if (profile == null || profile.birthDate() == null || date == null) {
            return 0;
        }
        return Period.between(profile.birthDate(), date).getYears();
    }

    public record Profile(
            String name,
            String kana,
            LocalDate birthDate,
            String gender,
            String photoPath,
            Address address,
            Contact contact
    ) {}

    public record Address(String postalCode, String prefectureAndCity, String kana) {}
    public record Contact(String phone, String email) {}
    public record HistoryItem(String type, Integer year, Integer month, String content) {}
    public record LicenseItem(Integer year, Integer month, String content) {}
}
