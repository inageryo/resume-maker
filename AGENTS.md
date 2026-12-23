# Working on Resume Maker

## Build and verify

- Use JDK 25 and the checked-in Maven Wrapper from the repository root.
- Run `./mvnw test` for fast feedback and `./mvnw verify` before submitting code changes.
- For a CLI smoke test, run the quick start in README.md. Write generated files under `out/` using a fresh filename. Check the exit code and inspect the generated PDF. Cover CLI failures and source file preservation in `ResumeCliIT`.
- Use English for code comments, documentation, logs, warnings, commits, and pull requests. Preserve Japanese résumé labels and example data.

## Implementation

- Keep YAML mapping and age calculation in `ResumeData`, CLI handling in `ResumeMakerRunner`, and document assembly in `ResumePdfService`.
- Define geometry in `ResumeTemplateLayout` in points from the top left. Keep font measurement, line breaking, and baseline conversion in `PdfTextRenderer`.
- For layout changes, extend `ResumeLayoutTest` with assertions against independently measured positions. Render the fictional sample and inspect the result for clipped glyphs, misplaced dates, and overlapping rules. Update the README preview when its appearance changes.
- Document changes to YAML keys, defaults, row limits, or CLI behavior in README.md and update the example where relevant.

## Code Review Rules

### PDF layout and content

- Check the transition from history row 15 on the left to row 16 on the right. Count headings and the closing marker when checking the 22-row limit.
- For changes to wrapping, check mixed Japanese and English text, explicit breaks, and the last visible line. Flag missing text that should fit within the documented limits.
- When reviewing date mapping, verify that omitted years and months leave blank cells without shifting the following rows.

### Privacy and file handling

- Use only synthetic inputs in tests, CI, screenshots, and PRs. Check staged files and generated assets for personal YAML, photos, or PDFs before committing.
- Flag changes that expose résumé text, contact details, or photos in logs, exception messages, or CI artifacts. Truncation warnings should identify the field and limit without quoting its contents.
- Check that changes to output path handling cannot overwrite the input YAML or source photo.
