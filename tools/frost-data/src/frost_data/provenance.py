"""The provenance block of each generated file: where the data comes from, when, under which licence (ADR 0002).

The credits shown in the app read the dates from this block, so they describe the data actually bundled.
"""

import datetime
import json
from pathlib import Path


def _check_date(source_id: str, field: str, value: str | None, *, required: bool) -> None:
    if value is None and not required:
        return
    try:
        datetime.date.fromisoformat(value or "")
    except ValueError:
        raise ValueError(f"{source_id}: {field} must be an ISO date (YYYY-MM-DD), got {value!r}") from None


def load_sources(path: Path) -> dict[str, dict]:
    sources = json.loads(path.read_text(encoding="utf-8"))
    for source_id, source in sources.items():
        _check_date(source_id, "consulted", source["consulted"], required=True)
        _check_date(source_id, "updated", source["updated"], required=False)
    return sources


def provenance_block(source_ids: list[str], sources: dict[str, dict], lock: dict[str, str]) -> dict:
    block = []
    for source_id in source_ids:
        if source_id not in sources:
            raise ValueError(f"{source_id}: not in sources.json")
        source = sources[source_id]
        missing = [name for name in source["inputs"] if name not in lock]
        if missing:
            raise ValueError(f"{source_id}: inputs not in sources.lock.json: {', '.join(missing)}")
        block.append({"id": source_id, **source, "inputs": {name: lock[name] for name in source["inputs"]}})
    return {"sources": block}
