"""The generated files that the app bundles (ADR 0002, revision 2026-12-13): shape, provenance, checksums, credits."""

import json
from pathlib import Path

import pytest

from frost_data.build import EXPECTED
from frost_data.checksums import verify
from frost_data.eccc import check_expected
from frost_data.provenance import load_sources, provenance_block

ROOT = Path(__file__).resolve().parents[3]
TOOL = ROOT / "tools" / "frost-data"
ASSETS = ROOT / "app" / "src" / "main" / "assets"
PLACE_FIELDS = {"id", "name", "type", "municipality", "region", "lat", "lon"}


def _asset(name: str) -> dict:
    return json.loads((ASSETS / name).read_text(encoding="utf-8"))


@pytest.fixture(scope="module")
def sources() -> dict:
    return load_sources(TOOL / "sources.json")


@pytest.fixture(scope="module")
def lock() -> dict:
    return json.loads((TOOL / "sources.lock.json").read_text())


def test_the_stations_keep_the_story_examples_and_the_station_count():
    assert check_expected(_asset("frost-stations.json")["stations"], EXPECTED) == []


def test_a_place_holds_only_its_identifier_names_region_and_coordinates():
    places = _asset("places-qc.json")["places"]
    assert len(places) == 6207
    assert {tuple(sorted(place)) for place in places} == {tuple(sorted(PLACE_FIELDS))}


def test_each_file_carries_the_provenance_of_its_sources(sources, lock):
    assert _asset("frost-stations.json")["provenance"] == provenance_block(["eccc-normals"], sources, lock)
    assert _asset("places-qc.json")["provenance"] == provenance_block(["ctq-toponymes", "mamh-municipalites"], sources, lock)
    assert _asset("frost-grid-qc.json")["provenance"] == provenance_block(["aafc-frost-grid"], sources, lock)


def test_the_aafc_grid_is_clipped_and_contains_paired_1991_2020_values():
    grid = _asset("frost-grid-qc.json")
    assert grid["source"] == "AAFC, moyenne du dernier gel printanier et du premier gel automnal, normales 1991–2020"
    assert grid["datasetVersion"] == "aafc-1991-2020"
    assert grid["period"] == {"firstYear": 1991, "lastYear": 2020, "isNormal19912020": True}
    assert grid["rows"] * grid["columns"] == len(grid["lastFrostDayOfYear"])
    assert grid["rows"] * grid["columns"] == len(grid["firstFrostDayOfYear"])
    assert any(day is not None for day in grid["lastFrostDayOfYear"])
    assert any(day is not None for day in grid["firstFrostDayOfYear"])


def test_every_locked_download_is_credited_by_a_source(sources, lock):
    credited = {name for source in sources.values() for name in source["inputs"]}
    assert set(lock) == credited


def test_the_checksum_manifest_covers_both_assets():
    manifest = TOOL / "checksums.sha256"
    assert verify(manifest, ROOT) == []
    assert sorted(line.split()[1].lstrip("*") for line in manifest.read_text().splitlines() if line.strip()) == [
        "app/src/main/assets/frost-grid-qc.json",
        "app/src/main/assets/frost-stations.json",
        "app/src/main/assets/places-qc.json",
    ]


NOTICE_BULLETS = {
    "Frost statistics": "eccc-normals",
    "AAFC frost grid": "aafc-frost-grid",
    "Place names": "ctq-toponymes",
    "Municipalities": "mamh-municipalites",
}


def _notice_bullets(notice: str) -> dict[str, str]:
    bullets = {}
    for chunk in notice.split("\n- **")[1:]:
        title, _, body = chunk.partition(":**")
        if title in NOTICE_BULLETS:
            bullets[NOTICE_BULLETS[title]] = body
    return bullets


def test_the_notice_credits_each_source_with_its_dates(sources):
    notice = (ROOT / "NOTICE.md").read_text(encoding="utf-8")
    assert "Contains information licensed under the Open Government Licence – Canada" in notice
    assert "https://open.canada.ca/en/open-government-licence-canada" in notice
    assert "CC BY 4.0" in notice
    bullets = _notice_bullets(notice)
    assert set(bullets) == set(sources)
    for source_id, source in sources.items():
        bullet = bullets[source_id]
        consulted = [f"accessed {source['consulted']}", f"consulté le {source['consulted']}"]
        assert any(phrase in bullet for phrase in consulted), source_id
        if source["updated"]:
            assert f"mis à jour le {source['updated']}" in bullet, source_id
