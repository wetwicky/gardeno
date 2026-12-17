#!/usr/bin/env python3
"""Check source synchronization, then model-check the garden flush protocol."""

import hashlib
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[2]
SKILL = ROOT / ".agents" / "skills" / "verify-garden-flush" / "SKILL.md"
FILES = (
    "core/src/main/kotlin/io/github/wetwicky/gardeno/core/DataStoreGardenRepository.kt",
    "core/src/main/kotlin/io/github/wetwicky/gardeno/core/GardenRepository.kt",
    "core/src/main/kotlin/io/github/wetwicky/gardeno/core/GardenService.kt",
    "app/src/main/kotlin/io/github/wetwicky/gardeno/GardenViewModel.kt",
    "app/src/main/kotlin/io/github/wetwicky/gardeno/MainActivity.kt",
)


def main():
    match = re.search(r"^  sync_commit: ([0-9a-f]{40})$", SKILL.read_text(encoding="utf-8"), re.MULTILINE)
    if not match:
        sys.exit("Missing or invalid sync_commit in the verification skill.")
    commit = match.group(1)
    for path in FILES:
        result = subprocess.run(
            ["git", "show", f"{commit}:{path}"], cwd=ROOT, capture_output=True
        )
        if result.returncode:
            sys.exit(f"Cannot read {path} at {commit}: {result.stderr.decode(errors='replace')}")
        current = (ROOT / path).read_bytes().replace(b"\r\n", b"\n")
        if current != result.stdout.replace(b"\r\n", b"\n"):
            sys.exit(f"Source changed since {commit}: {path}. Review model synchronization before checking.")

    jar = os.environ.get("TLA2TOOLS_JAR")
    if not jar or not Path(jar).is_file():
        sys.exit("Set TLA2TOOLS_JAR to the pinned tla2tools.jar described in the skill.")
    digest = hashlib.sha256(Path(jar).read_bytes()).hexdigest()
    if digest != "b6cd3c359d6b9f5ee8af6699fb8e0e87606cbbff644954fbe79fd8f4b68da6f7":
        sys.exit("TLA2TOOLS_JAR does not match the pinned v1.8.0 SHA-256.")
    def run_tlc(config, capture=False):
        with tempfile.TemporaryDirectory(prefix="gardeno-tlc-") as directory:
            for name in ("GardenFlush.tla", config):
                shutil.copyfile(ROOT / "tools" / "formal" / name, Path(directory) / name)
            return subprocess.run(
                ["java", "-XX:+UseParallelGC", "-cp", jar, "tlc2.TLC", "-workers", "1",
                 "-metadir", str(Path(directory) / "states"), "-config", config, "GardenFlush.tla"],
                cwd=directory, capture_output=capture, text=True,
            )

    result = run_tlc("GardenFlush.cfg")
    if result.returncode:
        sys.exit(result.returncode)
    mutant = run_tlc("GardenFlush-mutant.cfg", capture=True)
    if mutant.returncode != 12 or "Invariant LatestAfterFlush is violated" not in mutant.stdout:
        print(mutant.stdout, mutant.stderr, file=sys.stderr)
        sys.exit("Mutation check failed: removing serialization did not violate LatestAfterFlush.")
    print("Mutation check passed: removing serialization violates LatestAfterFlush.")


if __name__ == "__main__":
    main()
