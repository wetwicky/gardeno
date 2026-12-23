"""Verify bundled assets against a sha256sum-style manifest ("<hex>  <path>" or "<hex> *<path>")."""

import hashlib
import sys
from pathlib import Path


def verify(manifest: Path, root: Path) -> list[str]:
    problems = []
    for number, line in enumerate(manifest.read_text().splitlines(), start=1):
        if not line.strip():
            continue
        fields = line.split(maxsplit=1)
        if len(fields) != 2:
            problems.append(f"line {number}: malformed (expected '<sha256>  <path>')")
            continue
        expected, name = fields
        name = name.strip().removeprefix("*")
        path = root / name
        if not path.is_file():
            problems.append(f"{name}: file not found")
        elif hashlib.sha256(path.read_bytes().replace(b"\r\n", b"\n")).hexdigest() != expected:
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
