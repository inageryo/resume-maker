# Third-party notices

The MIT license in [LICENSE](LICENSE) covers Resume Maker's original code.
The materials below retain their own terms. The executable JAR includes
this document, the project license, and the accompanying license texts in
`META-INF/`.

## Japanese résumé form

- **Source:** [厚生労働省履歴書様式例 (A3), Ministry of Health, Labour and Welfare (MHLW), Japan](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/koyou_roudou/koyou/newpage_56780.html).
- **Terms:** [MHLW terms of use](https://www.mhlw.go.jp/chosakuken/index.html) and [Public Data License 1.0 (PDL 1.0)](https://www.digital.go.jp/resources/open_data/public_data_license_v1.0).
- **Original:** `src/main/resources/templates/mhlw-resume-a3.pdf` is an unmodified copy of the [MHLW A3 PDF](https://www.mhlw.go.jp/content/11600000/06.pdf).
  SHA-256: `669f2c8d1bb3beff939e914229d9281a092c9c49d59ab7990c79c56781461cfe`.
- **Adaptations:** Resume Maker fills the form with user-supplied text and an optional photo. The project maintainers rendered the example preview using fictional data. The completed example is a project illustration, independent of MHLW.

Keep the source attribution when redistributing the form. For adaptations,
identify the changes and who made them. The terms for the blank form do
not grant rights to an applicant's personal information or photo.

## Noto Serif JP Regular

`src/main/resources/fonts/NotoSerifJP-Regular.ttf` identifies itself as
Noto Serif JP Regular, version 2.003-H1, by Adobe.

(c) 2017-2024 Adobe (http://www.adobe.com/).

Distributed under the [SIL Open Font License 1.1](licenses/NotoSerifJP-OFL.txt).
Keep the copyright and license with redistributed copies of the font.
The OFL does not require documents created using the font to use the OFL.

- Download source: [Noto Serif JP on Google Fonts](https://fonts.google.com/noto/specimen/Noto+Serif+JP)
- [Google Fonts family metadata](https://github.com/google/fonts/blob/main/ofl/notoserifjp/METADATA.pb)
- [Upstream font license](https://github.com/notofonts/noto-cjk/blob/985fa52c81c1d6692ccdd82bc3656e8fb932fd89/Serif/LICENSE)
- Bundled font SHA-256: `92e9887a892942b992ee77ad60c1e747e0116575c2720492e4f2ea4dff9146e2`.

## Apache Maven Wrapper

The Maven Wrapper scripts (`mvnw` and `mvnw.cmd`) come from
[Apache Maven Wrapper](https://github.com/apache/maven-wrapper).
See the [Apache License 2.0](licenses/Apache-2.0.txt) and the
[upstream notice](licenses/Maven-Wrapper-NOTICE.txt).

## Libraries in the executable JAR

Spring Boot packages dependency JARs under `BOOT-INF/lib/`. Retain their
license and notice files when redistributing the application. Inspect the
filenames in that directory for the exact versions in a given build.

- Spring Boot, Spring Framework, Apache PDFBox (including FontBox and PDFBox IO), Apache Commons Logging, Apache Log4j, Jackson, Micrometer, JSpecify, SnakeYAML and SnakeYAML Engine use the [Apache License 2.0](licenses/Apache-2.0.txt). See the nested archives for additional component notices.
- SLF4J and Project Lombok include their own MIT license texts in their archives.
- Logback Classic and Core are distributed here under the [Eclipse Public License 2.0](licenses/EPL-2.0.txt). Copyright (C) 1999-2024, QOS.ch. All rights reserved. [Logback source and license](https://github.com/qos-ch/logback) are available under the tag matching the packaged version (for example, `v_1.6.8`).
- Jakarta Annotations is distributed under the [Eclipse Public License 2.0](licenses/EPL-2.0.txt). See the packaged NOTICE and LICENSE for secondary license terms. [Source code](https://github.com/jakartaee/common-annotations-api) is available for the corresponding release.
