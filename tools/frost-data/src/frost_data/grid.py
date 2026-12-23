"""Clip AAFC's float GeoTIFF frost grids to the bundled Québec place coordinates."""

import io
import math
from collections.abc import Iterable

from PIL import Image

PIXEL_SCALE_TAG = 33550
TIEPOINT_TAG = 33922
GEO_KEY_DIRECTORY_TAG = 34735
NO_DATA_TAG = 42113
EPSG_GEOGRAPHIC_TYPE_KEY = 2048
AAFC_RESOLUTION_KM = 10.0


def _metadata(image: Image.Image) -> tuple[float, float, float, float, float]:
    if image.mode != "F":
        raise ValueError("AAFC frost rasters must contain float values")

    scale = image.tag_v2.get(PIXEL_SCALE_TAG)
    tiepoint = image.tag_v2.get(TIEPOINT_TAG)
    geokeys = image.tag_v2.get(GEO_KEY_DIRECTORY_TAG)
    no_data = image.tag_v2.get(NO_DATA_TAG)
    if not scale or len(scale) < 2 or not tiepoint or len(tiepoint) < 6 or not geokeys or no_data is None:
        raise ValueError("AAFC frost raster is missing GeoTIFF metadata")

    geographic_type = None
    key_count = int(geokeys[3])
    for index in range(key_count):
        offset = 4 + index * 4
        key_id, location, count, value_offset = (int(value) for value in geokeys[offset : offset + 4])
        if key_id == EPSG_GEOGRAPHIC_TYPE_KEY and location == 0 and count == 1:
            geographic_type = value_offset
            break
    if geographic_type != 4269:
        raise ValueError("AAFC frost rasters must use NAD83 / EPSG:4269")

    pixel_width, pixel_height = float(scale[0]), float(scale[1])
    raster_x, raster_y, _, model_x, model_y, _ = (float(value) for value in tiepoint[:6])
    if not all(math.isfinite(value) for value in (pixel_width, pixel_height, raster_x, raster_y, model_x, model_y)):
        raise ValueError("AAFC frost raster transform must be finite")
    if pixel_width <= 0 or pixel_height <= 0:
        raise ValueError("AAFC frost raster pixel dimensions must be positive")

    origin_lon = model_x - raster_x * pixel_width
    origin_lat = model_y + raster_y * pixel_height
    raw_no_data = no_data.decode("ascii") if isinstance(no_data, bytes) else str(no_data)
    return origin_lat, origin_lon, pixel_height, pixel_width, float(raw_no_data)


def _matches_transform(left: tuple[float, ...], right: tuple[float, ...]) -> bool:
    return all(math.isclose(a, b, rel_tol=0.0, abs_tol=1e-10) for a, b in zip(left, right, strict=True))


def _days(image: Image.Image, extent: tuple[int, int, int, int], no_data: float) -> list[float | None]:
    pixels = image.crop(extent).getdata()
    days = []
    for value in pixels:
        day = float(value)
        if not math.isfinite(day) or math.isclose(day, no_data, rel_tol=1e-6, abs_tol=0.0):
            days.append(None)
        elif not 1.0 <= day <= 366.0:
            raise ValueError(f"AAFC frost day outside 1–366: {day}")
        else:
            days.append(day)
    return days


def build_aafc_grid_asset(
    last_frost_data: bytes,
    first_frost_data: bytes,
    coordinates: Iterable[tuple[float, float]],
) -> dict:
    """Return row-major arrays and a geographic transform for cells covering the coordinates."""
    points = tuple(coordinates)
    if not points:
        raise ValueError("at least one Québec place coordinate is required")
    if any(
        not math.isfinite(lat) or not math.isfinite(lon) or not -90 <= lat <= 90 or not -180 <= lon <= 180
        for lat, lon in points
    ):
        raise ValueError("place coordinates must be finite latitude/longitude values")

    with Image.open(io.BytesIO(last_frost_data)) as last_image, Image.open(io.BytesIO(first_frost_data)) as first_image:
        last_image.load()
        first_image.load()
        last_transform = _metadata(last_image)
        first_transform = _metadata(first_image)
        if last_image.size != first_image.size or not _matches_transform(last_transform, first_transform):
            raise ValueError("AAFC last- and first-frost rasters must use the same grid")

        origin_lat, origin_lon, cell_height, cell_width, last_no_data = last_transform
        _, _, _, _, first_no_data = first_transform
        pixel_rows = [math.floor((origin_lat - lat) / cell_height) for lat, _ in points]
        pixel_columns = [math.floor((lon - origin_lon) / cell_width) for _, lon in points]
        if any(row < 0 or row >= last_image.height for row in pixel_rows) or any(
            column < 0 or column >= last_image.width for column in pixel_columns
        ):
            raise ValueError("a Québec place coordinate falls outside the AAFC raster")

        top = max(0, min(pixel_rows) - 1)
        left = max(0, min(pixel_columns) - 1)
        bottom = min(last_image.height, max(pixel_rows) + 2)
        right = min(last_image.width, max(pixel_columns) + 2)
        extent = (left, top, right, bottom)

        return {
            "originLat": origin_lat,
            "originLon": origin_lon,
            "cellHeightDegrees": cell_height,
            "cellWidthDegrees": cell_width,
            "firstRow": top,
            "firstColumn": left,
            "rows": bottom - top,
            "columns": right - left,
            "resolutionKm": AAFC_RESOLUTION_KM,
            "lastFrostDayOfYear": _days(last_image, extent, last_no_data),
            "firstFrostDayOfYear": _days(first_image, extent, first_no_data),
        }
