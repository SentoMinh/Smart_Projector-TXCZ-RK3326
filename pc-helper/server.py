"""Tiny local HTTP server for the Smart_Projector ADB helper page.

Run on your PC (same LAN as the projector), then open in the projector/TV Chrome:
    http://<PC-IP>:8080

Usage:
    python server.py [port]        (default port: 8080)
"""
import http.server
import os
import socket
import sys
import time
from functools import partial

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "site")
PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 8080


def lan_ip():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("8.8.8.8", 80))
        return s.getsockname()[0]
    except Exception:
        return "127.0.0.1"
    finally:
        s.close()


class Handler(http.server.SimpleHTTPRequestHandler):
    def log_message(self, fmt, *args):
        print("%s  %s  %s" % (time.strftime("%H:%M:%S"), self.client_address[0], fmt % args))

    def end_headers(self):
        self.send_header("Cache-Control", "no-store")
        super().end_headers()


class Server(http.server.ThreadingHTTPServer):
    allow_reuse_address = True


if __name__ == "__main__":
    os.chdir(ROOT)
    ip = lan_ip()
    print("=" * 62)
    print(" Smart_Projector ADB helper page is running")
    print(" Open this URL in the projector / Android TV Chrome:")
    print("     http://%s:%d" % (ip, PORT))
    print(" (Ctrl+C to stop)")
    print("=" * 62)
    with Server(("0.0.0.0", PORT), partial(Handler, directory=ROOT)) as httpd:
        httpd.serve_forever()
