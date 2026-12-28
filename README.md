# Resume Maker

Generate a single A3 landscape Japanese résumé (履歴書) from a UTF-8 YAML file.
The CLI fills the [MHLW A3 template](https://www.mhlw.go.jp/content/11600000/06.pdf) using Apache PDFBox and [Noto Serif JP](https://fonts.google.com/noto/specimen/Noto+Serif+JP).

## Quick start

Install JDK 25 and run the following from the project root. The Maven Wrapper
downloads Maven and dependencies on first use. On Windows, use `mvnw.cmd`
and enter the command on one line.

```sh
./mvnw spring-boot:run \
  -Dspring-boot.run.arguments="--input=examples/resume.yaml --output=out/example.pdf"
```

Open `out/example.pdf` and compare it with the preview below. The
[example YAML](examples/resume.yaml) contains fictional data.

![Sample résumé with a profile and work history on the left and qualifications and motivation on the right](examples/preview.png)

## Generate your own résumé

Copy the example to a new file outside this public repository before adding
personal details. The root directories `private/` and `out/` are also ignored
by Git. Check your staged files before committing.

Build once after changing the code, template, or font:

```sh
./mvnw verify
```

After editing only the YAML or photo, reuse the JAR. Replace the input path
with the location of your YAML file.

```sh
java -jar target/resume-maker-0.0.1-SNAPSHOT.jar \
  --input="/path/to/resume.yaml" \
  --output="out/resume.pdf"
```

### Exit codes and file safety

Supply each option exactly once with a nonblank path. The CLI creates missing
output directories. It writes a temporary PDF next to the destination and
atomically replaces an existing regular file only after the write succeeds.
Choose a filesystem that supports atomic moves. Output directories, symbolic
links, and aliases of the input YAML or photo (including hard links) are rejected.

| Exit code | Meaning |
| --- | --- |
| `0` | PDF generated. Check warnings for missing photos and truncated text. |
| `1` | CLI error, such as missing arguments, unreadable or invalid YAML, missing required fields, conflicting paths, or PDF generation failure. Check standard error. |

## YAML reference

Include `date`, `profile`, `profile.birthDate`, `profile.address`, and
`profile.contact`. Use empty mappings (`{}`) for an unused address or contact.
Other fields can be omitted. Quote phone numbers and postal codes to preserve
leading zeros.

| Field | Format and behavior |
| --- | --- |
| `date` | Submission date in `YYYY-MM-DD` format. |
| `profile.birthDate` | Birth date in `YYYY-MM-DD` format. Age is calculated on the submission date. |
| `profile.name`, `profile.kana`, `profile.gender` | Display name, phonetic reading, and gender text. |
| `profile.photoPath` | Absolute path or path relative to the process working directory. Use a JPEG or PNG. The image is center-cropped to fill the frame. An omitted or blank path leaves the frame empty. A specified file that does not exist produces a warning and the PDF is generated without a photo. |
| `profile.address` | Use `postalCode`, `prefectureAndCity` (the full address including building and unit), and `kana`. |
| `profile.contact` | Use `phone` and `email`. The second contact block adds the `e-mail: ` prefix automatically. |
| `histories` | List of entries with `type` (`education` or `work`), `content`, and optional integer `year` and `month`. Other types are ignored. |
| `licenses` | List of entries with `content` and optional integer `year` and `month`. |
| `motivation` | Motivation and relevant skills. |
| `requests` | Personal requests. Blank or absent values default to `貴社規定に従います。` |

### Dates and ordering

Education appears before employment. Entries keep their input order within
each group. Omit either date component or set it to `null` to leave that cell
blank. Use a separate undated row for a job description or a pending qualification.

```yaml
histories:
  - {type: work, year: 2022, month: 3, content: "Joined Example Inc."}
  - {type: work, content: "Developed and maintained backend services."}
licenses:
  - {content: "Certification exam results pending"}
```

### Layout limits

The PDF never adds another page. Check the last visible entry in each section
before submitting the document.

| Section | Capacity | Overflow behavior |
| --- | --- | --- |
| Education and employment | 15 left rows + 7 right rows, including headings and the closing marker (以上) | A warning reports the number of omitted rows. |
| Qualifications | 6 rows | A warning reports the number of omitted rows. |
| Current address | 2 lines | Remaining text is omitted with a console warning. |
| Motivation | 9 lines | Remaining text is omitted with a console warning. |
| Personal requests | 4 lines | Remaining text is omitted with a console warning. |

Each overflowing table emits one warning and the CLI still exits with code 0
if generation succeeds. The history count includes the closing marker even
when it is the only omitted row. Warnings do not include the row contents.

```text
History exceeded the 22-row limit. 1 row was omitted.
Licenses exceeded the 6-row limit. 2 rows were omitted.
```

Multiline fields wrap at Japanese line break opportunities. English words
move to the next line unless a single word exceeds the full line width.
Use a YAML literal block (`|-`) to preserve intentional line breaks and blank
lines. Single-line table entries shrink to fit their cells.

## Development

Run `./mvnw test` for fast feedback. Run `./mvnw verify` to also package the CLI and test the JAR in separate JVM processes using Maven Failsafe.
For a layout inspection, add `-Dresume.debug=true` **before** `-jar` in the Java
command and choose a separate output path. The overlay shows cell bounds,
horizontal centers, and text baselines.

## License and attribution

Resume Maker's original code is licensed under the [MIT License](LICENSE).
The [third-party notices](THIRD_PARTY_NOTICES.md) cover the bundled font,
template, Maven Wrapper, and libraries.

The [Ministry of Health, Labour and Welfare (MHLW), Japan](https://www.mhlw.go.jp/stf/seisakunitsuite/bunya/koyou_roudou/koyou/newpage_56780.html)
publishes the sample résumé form
under [PDL 1.0](https://www.digital.go.jp/resources/open_data/public_data_license_v1.0).
The project maintainers filled the form with fictional data for the preview.
Generated PDFs include the source and a description of the changes in
their document properties.
