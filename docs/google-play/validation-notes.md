# Validation notes

- The original account-deletion and policy-readiness changes passed backend tests and Worker build in the recorded Verification run.
- Android CI now builds both `fullDebug` and `playDebug`; unit and emulator instrumentation tests run against `fullDebug`.
- The signed Play AAB is built separately by the manual **Build Google Play AAB** workflow and is not part of GitHub Releases.
- Re-run Verification on the latest PR head before merging.
- Inspect the final Play AAB and merged manifest before uploading it to Play Console.
