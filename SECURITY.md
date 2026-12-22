# Security policy

## Reporting a vulnerability

[Report a vulnerability privately](https://github.com/inageryo/resume-maker/security/advisories/new) through GitHub. You can also open the repository’s **Security** tab and select **Report a vulnerability**.

Keep vulnerability details and reproduction steps out of public issues, pull requests, and discussions.

In a private report, include the affected commit or release, the expected and observed behavior, and steps to reproduce with fictional data. Never attach a real résumé, portrait, credentials, or logs containing personal information.

## Local use and trust boundaries

Resume Maker is a local CLI. It reads a YAML file and can read an image from the path specified by the YAML's `profile.photoPath`. Relative photo paths resolve from the working directory. The CLI writes a PDF to the caller's chosen output path and can replace an existing file.

- Inspect third-party YAML before running it. A photo path can point to a private local image that would then be embedded in the PDF.
- Choose a separate output file. Check that it does not point to the input YAML, source photo, or another file you need to keep.
- Keep personal inputs and outputs outside the public repository. Git ignore rules do not prevent access by other local users or backups.

## Security review guidance

Prioritize changes that could expose personal data or damage source files.

- **Data disclosure:** Flag résumé content, photos, or sensitive paths sent to external services or included in logs, errors, test reports, or CI artifacts. Use synthetic data in examples and automation.
- **File access:** Check whether untrusted input can redirect output, trigger unexpected reads, or overwrite source files. Distinguish these cases from intentionally replacing the selected output PDF.
- **Build and dependencies:** Check for unnecessary workflow permissions, exposure of secrets to untrusted code, and newly introduced vulnerable dependencies. Explain which inputs can reach the affected functionality.

Describe the data at risk, who can trigger the issue, and the impact. Treat ordinary layout defects as correctness issues unless they expose data or affect file integrity.
