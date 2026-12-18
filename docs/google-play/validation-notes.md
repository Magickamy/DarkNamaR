# Validation notes

- The AAB-only workflow change previously passed Android build, unit tests, backend tests and emulator instrumentation.
- The first full policy-readiness run exposed unescaped apostrophes in two Android string resources. The affected `remote's` text was escaped in both English and Persian resources.
- Re-run the full Verification workflow on the latest PR head before merging.
- Release bundle generation itself is not part of the Verification workflow; the manual Build and Release workflow remains responsible for producing the signed APK and AAB after merge.
