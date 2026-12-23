# frost-data

Build-time Python tooling for the reference data bundled in the app (ADR 0001, 0002, 0003).

## The generated files are committed (ADR 0002, revision 2026-12-13)

The ECCC normals and AAFC frost grid are under the Open Government Licence – Canada (US-APP-11, US-APP-13), and the place
list is CC BY 4.0 (US-APP-27), so the three generated files are committed and shipped:

- `app/src/main/assets/frost-stations.json`, `app/src/main/assets/frost-grid-qc.json` and
  `app/src/main/assets/places-qc.json`; the app build and release read them there;
- each file has a `provenance` block: source, URL, licence, the date it was consulted, the date the source says it was updated
  (CTQ and MAMH), and the SHA-256 of each input from `sources.lock.json`. The credits in the app (« À propos ») read their dates
  from it, and `NOTICE.md` at the repository root repeats them in English;
- `sources.json` holds the hand-written part of that block (names, links, licences, dates). Update `consulted` and `updated` there
  whenever you regenerate; `tests/test_committed_data.py` fails if a download is not credited or `NOTICE.md` lacks a date;
- `checksums.sha256` lists the three files and CI verifies it. This tool is run by hand, never by CI or a release build: a
  regeneration is a pull request whose JSON diff is reviewed;
- raw downloads go to `local/cache/` (git-ignored) and are never committed; `sources.lock.json` pins the SHA-256 of each one;
- the place file keeps only `id`, `name`, `type`, `municipality`, `region`, `lat` and `lon`; the other MAMH columns (including the
  elected officials) are never read.

## Regenerate the assets

```sh
python -m venv .venv && . .venv/bin/activate
pip install -e '.[test]'
python -m frost_data.build      # about 20 minutes the first time (one station page per station), then cached
```

It downloads:

- the ECCC Canadian Climate Normals 1991–2020 bulk CSV and station inventory for QC, ON, NB and NL. A station
  with several threads (several inventory rows) is placed at its **last** row, the latest record (ADR 0002);
  the inventory has no dates, and the threads of one station can be several km apart;
- one ECCC station page per station, for the period of record of each median (the bulk CSV has no years);
- the AAFC 1991–2020 average last-spring-frost and first-fall-frost GeoTIFFs, clipped to Québec place coverage;
- the CTQ « Toponymes officiels » CSV and the MAMH `MUN.csv` (both CC BY 4.0).

It writes `app/src/main/assets/frost-stations.json` (71 stations: the 61 Québec stations with a last and a first frost,
plus the 10 border stations in `border_stations.csv`; Kemptville is left out because it falls beyond 50 km with
its latest coordinates [Fouine-MARGIN §1]), `app/src/main/assets/frost-grid-qc.json`, and
`app/src/main/assets/places-qc.json` (6,207 places).
Each run checks the US-APP-03 story examples on the generated file (Trudeau LF 04-29 / FF 10-14, Jean Lesage
LF 05-11 / FF 10-05) and the station count, and fails otherwise; `pytest` runs the same check on the committed file.

If ECCC, the CTQ or the MAMH publishes a new file, the run stops on the lock. Review the change, then run
`python -m frost_data.build --update-lock` and commit `sources.lock.json`.

## Tests and the checksum manifest

```sh
pytest
python -m frost_data.checksums checksums.sha256 ../..   # paths in the manifest are relative to the repo root
(cd ../.. && sha256sum app/src/main/assets/*.json > tools/frost-data/checksums.sha256)   # after a regeneration
```

The checksum verifier hashes LF-normalized contents so Windows checkout line endings do not change the manifest.
