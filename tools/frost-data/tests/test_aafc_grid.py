import io

import pytest
from PIL import Image, TiffImagePlugin

from frost_data.grid import build_aafc_grid_asset


def _geotiff(values: list[float], origin_lon: float = -72.0) -> bytes:
    image = Image.new("F", (4, 4))
    image.putdata(values)
    tags = TiffImagePlugin.ImageFileDirectory_v2()
    tags[33550] = (0.25, 0.25, 0.0)
    tags[33922] = (0.0, 0.0, 0.0, origin_lon, 47.0, 0.0)
    tags[34735] = (1, 1, 0, 3, 1024, 0, 1, 2, 1025, 0, 1, 1, 2048, 0, 1, 4269)
    tags[42113] = "-3.4e+038"
    tags.tagtype[42113] = 2
    output = io.BytesIO()
    image.save(output, format="TIFF", tiffinfo=tags)
    return output.getvalue()


def test_aafc_grid_asset_clips_to_places_and_preserves_missing_cells():
    missing = -3.4e38
    last_frost = [120.6, 121.0, missing, 123.0] * 4
    first_frost = [280.2, 281.0, 282.0, 283.0] * 4

    asset = build_aafc_grid_asset(
        _geotiff(last_frost),
        _geotiff(first_frost),
        [(46.875, -71.875), (46.375, -71.375)],
    )

    assert asset["originLat"] == 47.0
    assert asset["originLon"] == -72.0
    assert asset["cellHeightDegrees"] == 0.25
    assert asset["cellWidthDegrees"] == 0.25
    assert asset["firstRow"] == 0
    assert asset["firstColumn"] == 0
    assert asset["rows"] == 4
    assert asset["columns"] == 4
    assert asset["resolutionKm"] == 10.0
    assert asset["lastFrostDayOfYear"][0] == pytest.approx(120.6)
    assert asset["lastFrostDayOfYear"][1:4] == [121.0, None, 123.0]
    assert asset["firstFrostDayOfYear"][:4] == pytest.approx([280.2, 281.0, 282.0, 283.0])


def test_aafc_grid_asset_rejects_misaligned_rasters():
    with_error = _geotiff([120.0] * 16)
    misaligned = _geotiff([280.0] * 16, origin_lon=-73.0)

    try:
        build_aafc_grid_asset(with_error, misaligned, [(46.875, -71.875)])
    except ValueError as error:
        assert "same grid" in str(error)
    else:
        raise AssertionError("misaligned frost grids must be rejected")
