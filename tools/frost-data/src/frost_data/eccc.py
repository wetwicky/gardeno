"""ECCC Canadian Climate Normals 1991–2020: frost figures, station inventory and period of record (ADR 0002).

Everything this module produces is ECCC-derived (Open Government Licence – Canada, credited in NOTICE.md and in the app).
"""

import csv
import html
import io
import re
from datetime import datetime

LF_MEAN = "Average Date of Last Spring Frost"
FF_MEAN = "Average Date of First Fall Frost"
LF_MEDIAN = "Probability of last temperature in spring <= 0°C, on or after indicated date (50%)"
FF_MEDIAN = "Probability of first temperature in fall <= 0°C, on or before indicated date (50%)"


def parse_month_day(text: str) -> str:
    """'Apr 29' -> '04-29'. Raises ValueError for anything else."""
    return datetime.strptime(f"2000 {text.strip()}", "%Y %b %d").strftime("%m-%d")


def read_frost_figures(data_csv: str) -> dict[str, dict]:
    """Per composite station: lf_mean/ff_mean as (MM-dd, quality code), lf_median/ff_median as MM-dd."""
    figures: dict[str, dict] = {}
    for row in csv.DictReader(io.StringIO(data_csv.lstrip("\ufeff"))):
        value = row["Year"].strip()
        if row["ELEMENT_GROUP"] != "Frost-Free" or not value:
            continue
        element = row["NORMALS_ELEMENT"]
        station = figures.setdefault(row["LOCATION_NAME"], {})
        if element == LF_MEAN:
            station["lf_mean"] = (parse_month_day(value), row["Code"].strip() or None)
        elif element == FF_MEAN:
            station["ff_mean"] = (parse_month_day(value), row["Code"].strip() or None)
        elif element == LF_MEDIAN:
            station["lf_median"] = parse_month_day(value)
        elif element == FF_MEDIAN:
            station["ff_median"] = parse_month_day(value)
    return {name: figs for name, figs in figures.items() if figs}


def read_inventory(inventory_csv: str) -> dict[str, dict]:
    """Composite station name -> climate ids of its threads, and the coordinates of its last inventory row.

    The inventory has no dates, so its last row is taken as the latest record (ADR 0002, "latest-record
    coordinates"; Fouine's analysis used t[-1]). Threads of one station can sit several km apart.
    """
    inventory: dict[str, dict] = {}
    for row in csv.DictReader(io.StringIO(inventory_csv.lstrip("\ufeff"))):
        station = inventory.setdefault(row["COMPOSITE_STATION_NAME"], {"ids": []})
        station["ids"].append(row["CLIMATE_ID"])
        station["lat"], station["lon"] = float(row["LATITUDE"]), float(row["LONGITUDE"])
    return inventory


def parse_analytics(page_html: str) -> dict[str, tuple[int, int]]:
    """Period of record of the 50 % LF and FF probabilities, from a station page's Element Analytics table.

    The bulk CSV does not carry these years, so the ETL reads them from the station page.
    """
    text = re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", " ", page_html)))
    periods = {}
    for key, heading in (("lf_median", "Probability of last temperature in spring"), ("ff_median", "Probability of first temperature in fall")):
        for match in re.finditer(re.escape(heading), text):
            segment = text[match.end():].split("Probability of", 1)[0]
            years = re.search(r"\b50 %\s+(\d{4})\s+(\d{4})\b", segment)
            if years:
                periods[key] = (int(years.group(1)), int(years.group(2)))
                break
    return periods


def _has_lf(figs: dict) -> bool:
    return "lf_median" in figs or "lf_mean" in figs


def _has_ff(figs: dict) -> bool:
    return "ff_mean" in figs or "ff_median" in figs


def build_stations(figures_by_province: dict[str, dict], inventory: dict[str, dict], analytics: dict[str, dict], border_names: list[str]) -> list[dict]:
    """Québec stations with both an LF and an FF, plus the listed border stations, in the app's JSON schema."""
    selected = [(name, figs) for name, figs in figures_by_province.get("QC", {}).items() if _has_lf(figs) and _has_ff(figs)]
    others = {name: figs for province, by_name in figures_by_province.items() if province != "QC" for name, figs in by_name.items()}
    for name in border_names:
        figs = others.get(name)
        if not figs or not (_has_lf(figs) and _has_ff(figs)):
            raise ValueError(f"border station {name}: no LF and FF in the ECCC data")
        selected.append((name, figs))

    stations = []
    for name, figs in selected:
        if name not in inventory:
            raise ValueError(f"{name}: not in the station inventory (the join is on the name)")
        periods = analytics.get(name, {})

        def median(key: str) -> dict | None:
            if key not in figs:
                return None
            if key not in periods:
                raise ValueError(f"{name}: no period of record for {key}")
            first, last = periods[key]
            return {"date": figs[key], "firstYear": first, "lastYear": last}

        def mean(key: str) -> dict | None:
            if key not in figs:
                return None
            date, code = figs[key]
            return {"date": date, "qualityCode": code}

        def figures(median_key: str, mean_key: str) -> dict:
            return {k: v for k, v in (("median", median(median_key)), ("mean", mean(mean_key))) if v}

        stations.append({
            "id": inventory[name]["ids"][0],
            "name": name,
            "lat": inventory[name]["lat"],
            "lon": inventory[name]["lon"],
            "lastFrost": figures("lf_median", "lf_mean"),
            "firstFrost": figures("ff_median", "ff_mean"),
        })
    return stations


def resolved(station: dict) -> tuple[str, str]:
    """ADR 0002 rule: LF = median else mean; FF = mean else median."""
    lf, ff = station["lastFrost"], station["firstFrost"]
    return (lf.get("median") or lf["mean"])["date"], (ff.get("mean") or ff["median"])["date"]


def check_expected(stations: list[dict], expected: dict) -> list[str]:
    """Compares the generated dataset with the expected station count and resolved dates."""
    problems = []
    if len(stations) != expected["count"]:
        problems.append(f"expected {expected['count']} stations, got {len(stations)}")
    by_name = {s["name"]: s for s in stations}
    for name, dates in expected["stations"].items():
        if name not in by_name:
            problems.append(f"{name}: missing")
            continue
        lf, ff = resolved(by_name[name])
        if lf != dates["lastFrost"]:
            problems.append(f"{name}: lastFrost is {lf}, expected {dates['lastFrost']}")
        if ff != dates["firstFrost"]:
            problems.append(f"{name}: firstFrost is {ff}, expected {dates['firstFrost']}")
    return problems
