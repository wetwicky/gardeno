import hashlib
import io
import zipfile

import pytest

from frost_data.build import check_lock, zip_members


def _zip(files: dict[str, bytes]) -> bytes:
    buffer = io.BytesIO()
    with zipfile.ZipFile(buffer, "w") as archive:
        for name, data in files.items():
            archive.writestr(name, data)
    return buffer.getvalue()


def test_zip_members_are_read_by_name():
    assert zip_members(_zip({"a.csv": b"x", "b.csv": b"y"})) == {"a.csv": b"x", "b.csv": b"y"}


def test_a_download_matching_the_lock_passes():
    lock = {"a.csv": hashlib.sha256(b"x").hexdigest()}
    assert check_lock({"a.csv": b"x"}, lock) == []


def test_a_changed_or_new_upstream_file_is_reported():
    lock = {"a.csv": hashlib.sha256(b"x").hexdigest()}
    assert check_lock({"a.csv": b"changed", "b.csv": b"y"}, lock) == [
        "a.csv: SHA-256 differs from sources.lock.json",
        "b.csv: not in sources.lock.json",
    ]


def test_the_lock_must_cover_every_download(tmp_path):
    with pytest.raises(SystemExit):
        from frost_data.build import main

        main(["--offline", "--cache", str(tmp_path / "cache"), "--out", str(tmp_path / "out")])
