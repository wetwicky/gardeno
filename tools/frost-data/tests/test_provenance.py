import json

import pytest

from frost_data.provenance import load_sources, provenance_block

SOURCES = {
    "ctq": {
        "name": "Toponymes officiels",
        "url": "https://example.test/ctq",
        "licence": "CC BY 4.0",
        "licenceUrl": "https://example.test/cc-by",
        "consulted": "2026-12-13",
        "updated": "2026-10-01",
        "inputs": ["ctq.csv"],
    },
    "eccc": {
        "name": "Normales climatiques",
        "url": "https://example.test/eccc",
        "licence": "OGL",
        "licenceUrl": "https://example.test/ogl",
        "consulted": "2026-12-13",
        "updated": None,
        "inputs": ["a.csv", "b.csv"],
    },
}
LOCK = {"ctq.csv": "c" * 64, "a.csv": "a" * 64, "b.csv": "b" * 64, "unrelated.csv": "d" * 64}


def test_a_provenance_block_lists_each_source_with_its_dates_and_input_hashes():
    block = provenance_block(["eccc", "ctq"], SOURCES, LOCK)

    assert [s["id"] for s in block["sources"]] == ["eccc", "ctq"]
    assert block["sources"][0] == {"id": "eccc", **SOURCES["eccc"], "inputs": {"a.csv": "a" * 64, "b.csv": "b" * 64}}
    assert block["sources"][1]["updated"] == "2026-10-01"
    assert block["sources"][1]["inputs"] == {"ctq.csv": "c" * 64}


def test_an_input_missing_from_the_lock_stops_the_run():
    with pytest.raises(ValueError, match="b.csv"):
        provenance_block(["eccc"], SOURCES, {"a.csv": "a" * 64})


def test_an_unknown_source_stops_the_run():
    with pytest.raises(ValueError, match="mamh"):
        provenance_block(["mamh"], SOURCES, LOCK)


def test_the_sources_file_is_read_and_its_dates_are_checked(tmp_path):
    path = tmp_path / "sources.json"
    path.write_text(json.dumps(SOURCES))
    assert load_sources(path) == SOURCES

    path.write_text(json.dumps({"ctq": {**SOURCES["ctq"], "consulted": "13/12/2026"}}))
    with pytest.raises(ValueError, match="ctq.*consulted"):
        load_sources(path)

    path.write_text(json.dumps({"ctq": {**SOURCES["ctq"], "updated": "yesterday"}}))
    with pytest.raises(ValueError, match="ctq.*updated"):
        load_sources(path)
