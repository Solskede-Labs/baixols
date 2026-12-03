"""Small helper invoked by file path for Windows PowerShell 5.1 compatibility."""
import socket
import sys
from pathlib import Path

if sys.argv[1] == "ip":
    with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as connection:
        connection.connect(("8.8.8.8", 80))
        print(connection.getsockname()[0])
elif sys.argv[1] == "check-qr":
    sys.path.insert(0, str(Path(__file__).resolve().parent.parent / ".tools" / "qr"))
    try:
        import qrcode
        from PIL import Image
    except ImportError:
        sys.exit(1)
else:
    sys.exit(2)
