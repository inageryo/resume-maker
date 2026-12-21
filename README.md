# [WIP] Resume Maker

## Optional dates in YAML

Each item in `histories` (education or work) and `licenses` occupies one row.
Omit `year` or `month`, or set either to `null`, to leave that cell blank.
Use a separate undated row for a job description or a pending qualification.

```yaml
histories:
  - {type: work, year: 2022, month: 3, content: "Joined Example Inc."}
  - {type: work, content: "Developed and maintained backend services."}
licenses:
  - {content: "Certification exam results pending"}
```

## Text wrapping

The current address, motivation, and personal requests fields wrap at Japanese
line break opportunities. English words move to the next line when needed.
A word wider than the entire field can split across lines. Use a YAML literal
block (`|-`) to preserve intentional line breaks and blank lines.

If the text exceeds the available rows, the PDF contains only the lines that
fit. The console warning identifies the affected field and its line limit.
