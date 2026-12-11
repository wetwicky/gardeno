"""CTQ Toponymes officiels filtered to municipalities and localities, region joined from MAMH MUN.csv (ADR 0003).

Both sources are CC BY 4.0. The output holds no ECCC data: the nearest station is computed in the app.
"""

import csv
import io
import re

MUNICIPAL_TYPES = {
    "Ville", "Municipalité", "Municipalité de canton", "Municipalité de cantons unis", "Municipalité de paroisse",
    "Municipalité de village", "Municipalité de village cri", "Municipalité de village naskapi",
    "Municipalité de village nordique", "Réserve indienne", "Établissement amérindien", "Village cri", "Village naskapi",
}
LOCALITY_TYPES = {
    "Village", "Hameau", "Lieu-dit", "Localité", "Quartier", "Arrondissement", "Secteur", "Secteur résidentiel",
    "Secteur de villégiature", "Village forestier",
}


def read_regions(mun_csv: str) -> dict[str, str]:
    """MAMH municipal code -> administrative region, without its number ('Estrie (05)' -> 'Estrie')."""
    return {
        row["mcode"]: re.sub(r"\s*\(\d+\)$", "", row["regadm"]).strip()
        for row in csv.DictReader(io.StringIO(mun_csv.lstrip("\ufeff")))
    }


def build_places(toponymes_csv: str, regions: dict[str, str], max_unmatched: float = 0.01) -> tuple[list[dict], int]:
    places = []
    for row in csv.DictReader(io.StringIO(toponymes_csv.lstrip("\ufeff"))):
        if row["Type_entite"] not in MUNICIPAL_TYPES | LOCALITY_TYPES:
            continue
        places.append({
            "id": row["Identifiant"],
            "name": row["Toponyme"],
            "type": row["Type_entite"],
            "municipality": row["Municipalite"],
            "region": regions.get(row["Code_geographique"]),
            "lat": round(float(row["Latitude"]), 4),
            "lon": round(float(row["Longitude"]), 4),
        })
    unmatched = sum(1 for p in places if p["region"] is None)
    if places and unmatched / len(places) > max_unmatched:
        raise ValueError(f"{unmatched} of {len(places)} places have no MAMH region (limit {max_unmatched:.0%})")
    return places, unmatched
