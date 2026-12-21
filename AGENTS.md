# Working on Resume Maker

## Build and verify

- Use JDK 25 and the checked-in Maven Wrapper from the repository root.
- Run `./mvnw test` for fast feedback and `./mvnw verify` before submitting code changes.
- For a CLI smoke test, run the quick start in README.md. Write generated files under `out/` using a fresh filename. Check the PDF itself because missing CLI arguments can produce a successful exit without output.
- Use English for code comments, documentation, logs, warnings, commits, and pull requests. Preserve Japanese résumé labels and example data.

## Implementation

- Keep YAML mapping and age calculation in `ResumeData`, CLI handling in `ResumeMakerRunner`, and document assembly in `ResumePdfService`.
- Define geometry in `ResumeTemplateLayout` in points from the top left. Keep font measurement, line breaking, and baseline conversion in `PdfTextRenderer`.
- For layout changes, extend `ResumeLayoutTest` with assertions against independently measured positions. Render the fictional sample and inspect the result for clipped glyphs, misplaced dates, and overlapping rules. Update the README preview when its appearance changes.
- Document changes to YAML keys, defaults, row limits, or CLI behavior in README.md and update the example where relevant.

## Review guidelines

- Check for dropped rows, partial words, and regressions at the left-to-right table boundary. Count headings and the closing marker when checking capacity.
- Use only synthetic inputs in tests, CI, screenshots, and PRs. Never commit personal YAML, photos, or generated personal PDFs. Avoid printing résumé contents in logs.
- Check the staged diff, including generated assets, for accidental personal data before committing.
