"""Serve only the validation APK on a local Wi-Fi address, for at most 30 minutes."""
import argparse
import io
import http.server
import ipaddress
import time
from pathlib import Path
import sys
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / ".tools" / "qr"))
from urllib.parse import urlsplit

parser = argparse.ArgumentParser()
parser.add_argument("--bind", required=True)
parser.add_argument("--port", type=int, default=8765)
parser.add_argument("--apk", default="dist/BaiXols-1.0.0-debug.apk")
parser.add_argument("--minutes", type=int, default=60)
parser.add_argument("--qr", action="store_true")
parser.add_argument("--qr-file")
args = parser.parse_args()
if not 1 <= args.minutes <= 120:
    parser.error("Use 1 to 120 minutes")
address = ipaddress.ip_address(args.bind)
if not address.is_private or address.is_unspecified or address.is_multicast or address.is_loopback:
    parser.error("Use a specific private LAN address")
repo = Path(__file__).resolve().parent.parent
apk = Path(args.apk).resolve()
if apk.parent != (repo / "dist").resolve() or apk.suffix.lower() != ".apk":
    parser.error("Only APK files inside dist may be shared")
if not apk.is_file():
    parser.error("Build and package the APK first")

class Handler(http.server.BaseHTTPRequestHandler):
    def setup(self):
        super().setup()
        self.connection.settimeout(30)

    def do_HEAD(self):
        self.serve_apk(False)

    def do_GET(self):
        self.serve_apk(True)

    def serve_apk(self, body):
        if urlsplit(self.path).path != "/" + apk.name:
            self.send_error(404)
            return
        self.send_response(200)
        self.send_header("Content-Type", "application/vnd.android.package-archive")
        self.send_header("Content-Length", str(apk.stat().st_size))
        self.send_header("Content-Disposition", 'attachment; filename="' + apk.name + '"')
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        if body:
            try:
                with apk.open("rb") as source:
                    while chunk := source.read(1024 * 1024):
                        self.wfile.write(chunk)
            except (BrokenPipeError, ConnectionResetError):
                pass

server = http.server.ThreadingHTTPServer((args.bind, args.port), Handler)
server.timeout = 1
server.socket.settimeout(30)
url = f"http://{args.bind}:{args.port}/{apk.name}"
if args.qr:
    import qrcode
    qr_file = Path(args.qr_file) if args.qr_file else repo / "dist" / "BaiXols-download-QR.png"
    try:
        encoded = io.BytesIO()
        qrcode.make(url, box_size=12, border=4).save(encoded, format="PNG")
        qr_file.write_bytes(encoded.getvalue())
        print(f"QR: {qr_file}", flush=True)
    except OSError as error:
        print(f"QR indisponivel: {error}. Download continua pelo link.", file=sys.stderr, flush=True)
print(f"APK: {url}", flush=True)
print(f"Disponivel na mesma rede Wi-Fi durante {args.minutes} minutos.", flush=True)
end = time.monotonic() + args.minutes * 60
try:
    while time.monotonic() < end:
        server.handle_request()
except KeyboardInterrupt:
    pass
finally:
    server.server_close()
