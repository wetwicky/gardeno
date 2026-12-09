# frost-data

Build-time Python tooling for the reference data bundled in the app (ADR 0001, 0002, 0003).

For now it only holds the checksum verifier. The asset generators (ECCC frost normals, CTQ + MAMH places) come with their stories.

**No ECCC-derived data (for example `frost-stations.json`) is committed until the licence is confirmed (US-APP-11).** `checksums.sha256` is empty until then.

```sh
python -m venv .venv && . .venv/bin/activate
pip install -e '.[test]'
pytest
python -m frost_data.checksums checksums.sha256 ../..   # paths in the manifest are relative to the repo root
```
