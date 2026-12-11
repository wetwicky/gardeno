from pathlib import Path

import pytest

from frost_data.places import build_places, read_regions

FIXTURES = Path(__file__).parent / "fixtures"


def _text(name: str) -> str:
    return (FIXTURES / name).read_text(encoding="utf-8")


def test_regions_drop_the_region_number():
    assert read_regions(_text("fake_MUN.csv")) == {"99001": "Région Fictive", "99002": "Autre Région Fictive"}


def test_places_keep_municipal_and_locality_types_with_their_region():
    places, unmatched = build_places(_text("fake_toponymes.csv"), read_regions(_text("fake_MUN.csv")), max_unmatched=0.5)
    assert [p["name"] for p in places] == ["Villefictive", "Hameau-Fictif", "Secteur Fictif", "Lieu Sans Code"]
    assert places[0] == {
        "id": "1",
        "name": "Villefictive",
        "type": "Ville",
        "municipality": "Villefictive",
        "region": "Région Fictive",
        "lat": 46.1,
        "lon": -72.1,
    }
    assert places[3]["region"] is None
    assert unmatched == 1


def test_too_many_places_without_a_region_fail_the_run():
    with pytest.raises(ValueError, match="1 of 4"):
        build_places(_text("fake_toponymes.csv"), read_regions(_text("fake_MUN.csv")), max_unmatched=0.01)
