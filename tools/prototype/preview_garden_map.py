"""THROWAWAY: serve the debug-only Garden Map visual prototype on localhost."""

import argparse
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--port", type=int, default=8765)
args = parser.parse_args()
directory = Path(__file__).resolve().parents[2] / "app" / "src" / "debug" / "assets" / "prototype"
handler = partial(SimpleHTTPRequestHandler, directory=str(directory))
server = ThreadingHTTPServer(("127.0.0.1", args.port), handler)
print(f"Selected prototype B: http://127.0.0.1:{args.port}/garden-map-workspace-prototype.html?variant=B", flush=True)
print("Variants: A (rail discret), B (eventail), C (bulles). Ctrl+C stops the preview.", flush=True)
server.serve_forever()
