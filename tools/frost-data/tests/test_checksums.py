import hashlib
from pathlib import Path

from frost_data.checksums import verify


def _manifest(tmp_path: Path, lines: list[str]) -> Path:
    manifest = tmp_path / "checksums.sha256"
    manifest.write_text("".join(f"{line}\n" for line in lines))
    return manifest


def _sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def test_empty_manifest_has_no_problems(tmp_path):
    assert verify(_manifest(tmp_path, []), tmp_path) == []


def test_matching_file_has_no_problems(tmp_path):
    (tmp_path / "a.json").write_bytes(b"{}")
    manifest = _manifest(tmp_path, [f"{_sha256(b'{}')}  a.json"])
    assert verify(manifest, tmp_path) == []


def test_changed_file_is_reported(tmp_path):
    (tmp_path / "a.json").write_bytes(b"{\"changed\": true}")
    manifest = _manifest(tmp_path, [f"{_sha256(b'{}')}  a.json"])
    assert verify(manifest, tmp_path) == ["a.json: checksum mismatch"]


def test_missing_file_is_reported(tmp_path):
    manifest = _manifest(tmp_path, [f"{_sha256(b'{}')}  missing.json"])
    assert verify(manifest, tmp_path) == ["missing.json: file not found"]


def test_binary_mode_manifest_line_is_accepted(tmp_path):
    (tmp_path / "a.json").write_bytes(b"{}")
    manifest = _manifest(tmp_path, [f"{_sha256(b'{}')} *a.json"])
    assert verify(manifest, tmp_path) == []


def test_malformed_line_is_reported(tmp_path):
    manifest = _manifest(tmp_path, ["deadbeef"])
    assert verify(manifest, tmp_path) == ["line 1: malformed (expected '<sha256>  <path>')"]
