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
