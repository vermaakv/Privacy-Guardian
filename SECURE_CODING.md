# Secure coding

This project follows Ashok's **Secure Coding SOP v2.1**:
https://claude.ai/artifact/AEVy4gJgYo8FaQTDULeTER

Every push and pull request runs `.github/workflows/quality.yml` (unit tests, Android Lint, detekt,
secret scan). Every build also has to pass the 27-point security checklist, reported in each pull request.
