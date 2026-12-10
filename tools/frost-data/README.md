# frost-data

Build-time Python tooling for the reference data bundled in the app (ADR 0001, 0002, 0003).

## Option 1: ECCC-derived data stays out of git and CI (ADR 0002, revision 2026-12-09)

The repository is public, so committing or uploading a file derived from the ECCC normals would publish it.
Until the licence is confirmed (US-APP-11):

- the repository holds only this ETL, its tests, fake test fixtures (`tests/fixtures/`) and the app's test fixture
  (`core/src/testFixtures/`, story examples and invented stations);
- the real assets are generated on your own computer into `local/assets/`, which is git-ignored;
  the app build picks them up from there (`app/build.gradle.kts`), so only a local build carries them;
- CI and a fresh clone have no `local/` folder: their APK has no frost-station or place file, and the
  « Dates de gel » screen then offers typed dates only;
- raw downloads go to `local/cache/` (git-ignored); `sources.lock.json` pins the SHA-256 of each downloaded CSV;
- `checksums.sha256` stays empty.

## Generate the assets locally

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
- the CTQ « Toponymes officiels » CSV and the MAMH `MUN.csv` (both CC BY 4.0).

It writes `local/assets/frost-stations.json` (71 stations: the 61 Québec stations with a last and a first frost,
plus the 10 border stations in `border_stations.csv`; Kemptville is left out because it falls beyond 50 km with
its latest coordinates [Fouine-MARGIN §1]) and `local/assets/places-qc.json` (6,207 places).
Each run checks the US-APP-03 story examples on the generated file (Trudeau LF 04-29 / FF 10-14, Jean Lesage
LF 05-11 / FF 10-05) and the station count, and fails otherwise. This is the local stand-in for the CI fixture
check in ADR 0002, which option 1 rules out.

If ECCC, the CTQ or the MAMH publishes a new file, the run stops on the lock. Review the change, then run
`python -m frost_data.build --update-lock` and commit `sources.lock.json`.

## Tests and the checksum manifest

```sh
pytest
python -m frost_data.checksums checksums.sha256 ../..   # paths in the manifest are relative to the repo root
```
