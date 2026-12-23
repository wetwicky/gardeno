"""Generate the frost-station and place assets that the app bundles (ADR 0002 revision 2026-12-13, ADR 0003).

    python -m frost_data.build                 # downloads into local/cache, writes app/src/main/assets
    python -m frost_data.build --offline       # reuses local/cache only
    python -m frost_data.build --update-lock   # accept changed upstream files deliberately

A manual tool: CI and release builds never run it. The generated files are committed, each with a provenance block
built from sources.json (credit dates) and sources.lock.json (input hashes). Every download is compared with the
SHA-256 pinned in sources.lock.json.
"""

import argparse
import csv
import hashlib
import io
import json
import sys
import time
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

from frost_data.eccc import build_stations, check_expected, parse_analytics, read_frost_figures, read_inventory
from frost_data.grid import build_aafc_grid_asset
from frost_data.places import build_places, read_regions
from frost_data.provenance import load_sources, provenance_block

HERE = Path(__file__).resolve().parents[2]
LOCK = HERE / "sources.lock.json"
SOURCES = HERE / "sources.json"
USER_AGENT = "gardeno-frost-data/0.1 (personal project; build-time ETL; https://github.com/wetwicky/gardeno)"

ECCC_BULK = "https://climate.weather.gc.ca/climate_normals/download/1991_e.html?area=province&{provinces}&product%5B%5D=data&product%5B%5D=station_inventory"
ECCC_PAGE = "https://climate.weather.gc.ca/climate_normals/results_1991_2020_e.html?climate_id={climate_id}&dispBack=0&lstProvince=&searchType=stnProv&stnID=123000000&txtCentralLatMin=0&txtCentralLatSec=0&txtCentralLongMin=0&txtCentralLongSec=0&wbdisable=true"
CTQ = "https://www.donneesquebec.ca/recherche/dataset/0d7c1c75-4a46-4a65-bf60-5f7847121055/resource/50ed47a8-51dd-4756-81b6-c8b67a0420f1/download/toponymes_officiels.csv"
MAMH = "https://donneesouvertes.affmunqc.net/repertoire/MUN.csv"

ECCC_SOURCE = "ECCC, Normales climatiques canadiennes 1991–2020 (fichier en bloc et pages des stations)"
PLACES_SOURCE = "Commission de toponymie, Toponymes officiels; MAMH, Répertoire des municipalités (Données Québec, CC BY 4.0)"
AAFC_SOURCE = "AAFC, moyenne du dernier gel printanier et du premier gel automnal, normales 1991–2020"
AAFC_RASTERS = {
    "lt_lsf0_gs_1991_2020.tif": "https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_lsf0/lt_lsf0_gs_1991_2020.tif",
    "lt_fff0_gs_1991_2020.tif": "https://agriculture.canada.ca/atlas/data_donnees/climateNormals/data_donnees/tif/annual/lt_fff0/lt_fff0_gs_1991_2020.tif",
}

# The US-APP-03 story examples (backlog, Fouine §4) and the station count of ADR 0002 rev. (c): checked on every run.
EXPECTED = {
    "count": 71,
    "stations": {
        "MONTREAL TRUDEAU (AIRPORT)": {"lastFrost": "04-29", "firstFrost": "10-14"},
        "QUEBEC JEAN LESAGE (AIRPORT)": {"lastFrost": "05-11", "firstFrost": "10-05"},
    },
}


def zip_members(data: bytes) -> dict[str, bytes]:
    with zipfile.ZipFile(io.BytesIO(data)) as archive:
        return {name: archive.read(name) for name in archive.namelist()}


def check_lock(downloads: dict[str, bytes], lock: dict[str, str]) -> list[str]:
    problems = []
    for name, data in sorted(downloads.items()):
        if name not in lock:
            problems.append(f"{name}: not in sources.lock.json")
        elif hashlib.sha256(data).hexdigest() != lock[name]:
            problems.append(f"{name}: SHA-256 differs from sources.lock.json")
    return problems


def _fetch(url: str, cache: Path, offline: bool) -> bytes:
    if cache.is_file():
        return cache.read_bytes()
    if offline:
        raise SystemExit(f"{cache} is not cached; run without --offline")
    request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
    with urllib.request.urlopen(request, timeout=120) as response:
        data = response.read()
    cache.parent.mkdir(parents=True, exist_ok=True)
    cache.write_bytes(data)
    time.sleep(1)  # one request at a time, politely
    return data


def _eccc_downloads(cache: Path, offline: bool) -> dict[str, bytes]:
    members = {}
    for group in (("QC", "ON"), ("NB", "NL")):
        provinces = "&".join(f"province%5B%5D={p}" for p in group)
        members |= zip_members(_fetch(ECCC_BULK.format(provinces=provinces), cache / f"eccc-{'-'.join(group)}.zip", offline))
    return members


def _aafc_downloads(cache: Path, offline: bool) -> dict[str, bytes]:
    return {
        name: _fetch(url, cache / name, offline)
        for name, url in AAFC_RASTERS.items()
    }


def _analytics(names: list[str], inventory: dict, cache: Path, offline: bool) -> dict[str, dict]:
    analytics = {}
    for name in names:
        for climate_id in inventory[name]["ids"]:
            page = _fetch(ECCC_PAGE.format(climate_id=urllib.parse.quote(climate_id)), cache / "pages" / f"{climate_id}.html", offline)
            periods = parse_analytics(page.decode("utf-8", errors="replace"))
            if periods:
                analytics[name] = periods
                break
    return analytics


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--cache", type=Path, default=HERE / "local" / "cache")
    parser.add_argument("--out", type=Path, default=HERE.parents[1] / "app" / "src" / "main" / "assets")
    parser.add_argument("--offline", action="store_true")
    parser.add_argument("--update-lock", action="store_true")
    args = parser.parse_args(argv)

    downloads = _eccc_downloads(args.cache, args.offline)
    downloads["toponymes_officiels.csv"] = _fetch(CTQ, args.cache / "toponymes_officiels.csv", args.offline)
    downloads["MUN.csv"] = _fetch(MAMH, args.cache / "MUN.csv", args.offline)
    downloads |= _aafc_downloads(args.cache, args.offline)

    lock = {name: hashlib.sha256(data).hexdigest() for name, data in sorted(downloads.items())}
    if args.update_lock:
        LOCK.write_text(json.dumps(lock, indent=2) + "\n")
        print(f"updated {LOCK}")
    else:
        problems = check_lock(downloads, json.loads(LOCK.read_text()))
        if problems:
            print("\n".join(problems + ["upstream changed: review it, then rerun with --update-lock"]), file=sys.stderr)
            return 1

    text = {name: data.decode("utf-8-sig") for name, data in downloads.items() if name.endswith(".csv")}
    figures = {name.split("_")[-2]: read_frost_figures(t) for name, t in text.items() if name.endswith("_Data.csv")}
    inventory = {}
    for name, t in text.items():
        if name.endswith("_station_inventory.csv"):
            inventory |= read_inventory(t)
    border = [row["name"] for row in csv.DictReader(io.StringIO((HERE / "border_stations.csv").read_text(encoding="utf-8")))]
    others = {n: f for province, by_name in figures.items() if province != "QC" for n, f in by_name.items()}
    candidates = figures["QC"] | {n: others[n] for n in border if n in others}
    needs_page = [n for n, f in candidates.items() if n in inventory and ("lf_median" in f or "ff_median" in f)]
    stations = build_stations(figures, inventory, _analytics(needs_page, inventory, args.cache, args.offline), border)

    problems = check_expected(stations, EXPECTED)
    if problems:
        print("\n".join(problems), file=sys.stderr)
        return 1

    version = "eccc-1991-2020-" + hashlib.sha256("".join(v for k, v in lock.items() if "Normals" in k).encode()).hexdigest()[:8]
    places, unmatched = build_places(text["toponymes_officiels.csv"], read_regions(text["MUN.csv"]))

    sources = load_sources(SOURCES)
    args.out.mkdir(parents=True, exist_ok=True)
    grid_data = build_aafc_grid_asset(
        downloads["lt_lsf0_gs_1991_2020.tif"],
        downloads["lt_fff0_gs_1991_2020.tif"],
        ((place["lat"], place["lon"]) for place in places),
    )
    grid = {
        "source": AAFC_SOURCE,
        "datasetVersion": "aafc-1991-2020",
        "period": {"firstYear": 1991, "lastYear": 2020, "isNormal19912020": True},
        "provenance": provenance_block(["aafc-frost-grid"], sources, lock),
        **grid_data,
    }
    (args.out / "frost-stations.json").write_text(
        json.dumps(
            {"source": ECCC_SOURCE, "datasetVersion": version, "provenance": provenance_block(["eccc-normals"], sources, lock), "stations": stations},
            ensure_ascii=False, indent=1,
        ) + "\n",
        encoding="utf-8",
        newline="\n",
    )
    (args.out / "frost-grid-qc.json").write_text(
        json.dumps(grid, ensure_ascii=False, indent=1) + "\n",
        encoding="utf-8",
        newline="\n",
    )
    (args.out / "places-qc.json").write_text(
        json.dumps(
            {"source": PLACES_SOURCE, "provenance": provenance_block(["ctq-toponymes", "mamh-municipalites"], sources, lock), "places": places},
            ensure_ascii=False, separators=(",", ":"),
        ) + "\n",
        encoding="utf-8",
        newline="\n",
    )
    print(
        f"{len(stations)} stations ({version}), {grid['rows']}×{grid['columns']} AAFC grid cells, "
        f"{len(places)} places ({unmatched} without a region) -> {args.out}"
    )
    for name, dates in EXPECTED["stations"].items():
        print(f"  {name}: LF {dates['lastFrost']}, FF {dates['firstFrost']} (checked)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
