---
name: verify-garden-flush
description: Verify garden persistence when changing save, background writes, flush, or the Android on-stop path.
metadata:
  sync_commit: ce4b490278f0a88370190d4d9a129a103a797106
---

# Verify the garden flush

**Property:** after two completed saves, a completed flush has written the latest garden.
**Harm:** an older background write could replace a gardener's newer choices before the process is killed.

The bounded TLA+ model explores every interleaving of two sequential saves, one flush and a background writer. It models `AtomicReference.set`, channel send/receive, mutex acquisition, `getAndSet`, successful DataStore writes and lock release as separate steps. It assumes a single producer, one repository instance, an open channel, successful atomic writes, no timeout or cancellation, and no new save after flush starts. It does not cover I/O errors, process death during a write, actual DataStore internals or dependencies, or the one-second timeout. In particular, `flush()` does not report timeout or I/O failure to its caller, so a return alone is not proof of durable storage.

## Coverage and synchronization

The `sync_commit` in the frontmatter records the last code revision compared with the model. The check refuses to proceed if the working tree differs from that revision in these files:

- `core/src/main/kotlin/io/github/wetwicky/gardeno/core/DataStoreGardenRepository.kt`: `save`, `writePending`, the writer loop and `flush`.
- `core/src/main/kotlin/io/github/wetwicky/gardeno/core/GardenRepository.kt`: `save` and `flush` contract.
- `core/src/main/kotlin/io/github/wetwicky/gardeno/core/GardenService.kt`: state setter and `flush`.
- `app/src/main/kotlin/io/github/wetwicky/gardeno/GardenViewModel.kt`: `flush`.
- `app/src/main/kotlin/io/github/wetwicky/gardeno/MainActivity.kt`: `onStop`.

The source gate is conservative: it reports any edit to a covered file, not just an error, and does not prove that the model matches the code. Review each covered function and its call order against every model action, including atomicity and assumptions. Update the model and checks for intended changes. Move `sync_commit` to a committed revision only after confirming the model describes all covered code at that revision; then rerun the check. If a violation reflects real behavior, report the shortest sequence in code terms; do not weaken the property. If a transition is inaccurate, correct the model and rerun.

## Run

Install Java, Python 3 and Git. Download TLA+ Tools **v1.8.0** `tla2tools.jar` from `https://github.com/tlaplus/tlaplus/releases/download/v1.8.0/tla2tools.jar` and verify its SHA-256 is `b6cd3c359d6b9f5ee8af6699fb8e0e87606cbbff644954fbe79fd8f4b68da6f7`. Set `TLA2TOOLS_JAR` to its absolute path.

From the repository root:

```powershell
python tools\formal\check_garden_flush.py
```

The command also checks that the mutant model without serialization violates the property. Its expected counterexample is: the writer takes the latest garden, flush finds nothing pending and returns, and the writer has not yet written the garden.

Read every TLA+ result with `/statechart`, including the expected mutant violation: inspect each shortest path and, on a pass, the statechart. A source-sync failure means the check has not verified the new code, not that it has found a product bug. Compare any model counterexample with the real code and reproduce it before reporting it as a product defect.

For changes that missed this check, use `/maintain-formal-verification-skill` to bring the verification back in line.
