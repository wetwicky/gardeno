from pathlib import Path

import pytest

from frost_data.eccc import (
    build_stations,
    check_expected,
    parse_analytics,
    parse_month_day,
    read_frost_figures,
    read_inventory,
)

FIXTURES = Path(__file__).parent / "fixtures"


def _text(name: str) -> str:
    return (FIXTURES / name).read_text(encoding="utf-8")


def test_month_day_reads_eccc_dates():
    assert parse_month_day("Apr 29") == "04-29"
    assert parse_month_day("May 3") == "05-03"
    with pytest.raises(ValueError):
        parse_month_day("167 Days")


def test_frost_figures_keep_the_median_and_the_mean_with_its_code():
    figures = read_frost_figures(_text("fake_QC_Data.csv"))
    assert figures["STATION FICTIVE A"] == {
        "lf_mean": ("05-03", "D"),
        "ff_mean": ("10-02", "D"),
        "lf_median": "05-05",
        "ff_median": "09-30",
    }
    assert figures["STATION FICTIVE C"] == {"lf_median": "05-25"}
    assert "STATION FICTIVE D" not in figures


def test_inventory_groups_threads_under_their_composite_station():
    inventory = read_inventory(_text("fake_inventory.csv"))
    assert inventory["STATION FICTIVE A"] == {"ids": ["9990001", "999A002"], "lat": 46.01, "lon": -72.01}


def test_inventory_takes_the_coordinates_of_the_last_thread_even_when_threads_are_km_apart():
    # ADR 0002, latest-record coordinates: the inventory has no dates, so its last row (t[-1]) is treated as the latest.
    station = read_inventory(_text("fake_inventory_far_threads.csv"))["STATION FICTIVE ETIREE"]
    assert station == {"ids": ["9990101", "999E102", "999E103"], "lat": 46.05, "lon": -71.95}


def test_station_page_gives_the_period_of_record_of_each_median():
    assert parse_analytics(_text("fake_station_page.html")) == {"lf_median": (1950, 2015), "ff_median": (1951, 2014)}


def _build(border=("STATION FICTIVE FRONTIERE",)):
    figures = {"QC": read_frost_figures(_text("fake_QC_Data.csv")), "ON": read_frost_figures(_text("fake_ON_Data.csv"))}
    inventory = read_inventory(_text("fake_inventory.csv"))
    analytics = {
        "STATION FICTIVE A": {"lf_median": (1950, 2015), "ff_median": (1951, 2014)},
        "STATION FICTIVE B": {"lf_median": (1970, 2000), "ff_median": (1970, 2001)},
    }
    return build_stations(figures, inventory, analytics, list(border))


def test_stations_are_quebec_stations_with_both_frosts_plus_the_listed_border_stations():
    stations = _build()
    assert [s["name"] for s in stations] == ["STATION FICTIVE A", "STATION FICTIVE B", "STATION FICTIVE FRONTIERE"]


def test_a_station_carries_median_years_and_mean_codes_in_the_app_schema():
    station = _build()[0]
    assert station == {
        "id": "9990001",
        "name": "STATION FICTIVE A",
        "lat": 46.01,
        "lon": -72.01,
        "lastFrost": {"median": {"date": "05-05", "firstYear": 1950, "lastYear": 2015}, "mean": {"date": "05-03", "qualityCode": "D"}},
        "firstFrost": {"median": {"date": "09-30", "firstYear": 1951, "lastYear": 2014}, "mean": {"date": "10-02", "qualityCode": "D"}},
    }


def test_a_border_station_with_means_only_needs_no_station_page():
    border = _build()[2]
    assert border["lastFrost"] == {"mean": {"date": "04-30", "qualityCode": "C"}}


def test_a_listed_border_station_missing_from_the_data_fails_loudly():
    with pytest.raises(ValueError, match="STATION FICTIVE ABSENTE"):
        _build(border=("STATION FICTIVE ABSENTE",))


def test_a_station_missing_from_the_inventory_fails_loudly():
    figures = {"QC": {"STATION SANS FICHE": {"lf_mean": ("05-01", "C"), "ff_mean": ("10-01", "C")}}}
    with pytest.raises(ValueError, match="STATION SANS FICHE"):
        build_stations(figures, {}, {}, [])


def test_a_median_without_its_period_of_record_fails_loudly():
    figures = {"QC": read_frost_figures(_text("fake_QC_Data.csv"))}
    with pytest.raises(ValueError, match="STATION FICTIVE A"):
        build_stations(figures, read_inventory(_text("fake_inventory.csv")), {}, [])


def test_expected_values_are_checked_on_the_generated_dataset():
    stations = _build()
    expected = {"count": 3, "stations": {"STATION FICTIVE A": {"lastFrost": "05-05", "firstFrost": "10-02"}}}
    assert check_expected(stations, expected) == []
    expected["stations"]["STATION FICTIVE A"]["firstFrost"] = "09-30"
    expected["count"] = 71
    assert check_expected(stations, expected) == [
        "expected 71 stations, got 3",
        "STATION FICTIVE A: firstFrost is 10-02, expected 09-30",
    ]
