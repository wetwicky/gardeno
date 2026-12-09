"""Verify bundled assets against a sha256sum-style manifest ("<hex>  <path>")."""

import hashlib
import sys
from pathlib import Path


def verify(manifest: Path, root: Path) -> list[str]:
    problems = []
    for line in manifest.read_text().splitlines():
        if not line.strip():
            continue
        expected, name = line.split(maxsplit=1)
        path = root / name.strip()
        if not path.is_file():
            problems.append(f"{name}: file not found")
        elif hashlib.sha256(path.read_bytes()).hexdigest() != expected:
            problems.append(f"{name}: checksum mismatch")
    return problems


def main(argv: list[str]) -> int:
    manifest = Path(argv[0])
    root = Path(argv[1]) if len(argv) > 1 else Path.cwd()
    problems = verify(manifest, root)
    for problem in problems:
        print(problem, file=sys.stderr)
    print(f"{manifest}: {'FAILED' if problems else 'OK'}")
    return 1 if problems else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
