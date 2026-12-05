"""Loopback by default; explicit private IPv4 LAN binding for development."""
import argparse
import http.client
import ipaddress
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import urlsplit


def lan_host(value):
    if not value:
        return "127.0.0.1"
    ip = ipaddress.IPv4Address(value)
    if not any(ip in ipaddress.IPv4Network(net) for net in ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16")):
        raise ValueError("not RFC1918")
    return str(ip)


class Handler(SimpleHTTPRequestHandler):
    gateway_port = 8080

    @property
    def expected_host(self):
        return f"{self.server.server_address[0]}:{self.server.server_port}"

    def log_message(self, _format, *args):
        # Do not log paths, contents or credentials.
        pass

    def end_headers(self):
        self.send_header("X-Content-Type-Options", "nosniff")
        self.send_header("Cache-Control", "no-store")
        super().end_headers()

    def do_GET(self):
        if self.headers.get("Host") != self.expected_host:
            self.send_error(403)
            return
        path = urlsplit(self.path).path
        if path == "/v1/templates":
            self.proxy("GET", path)
        elif path.startswith("/v1/"):
            self.send_error(404)
        else:
            # Restrict served files to the application, not development scripts.
            target = Path(self.translate_path(self.path)).resolve()
            root = Path(self.directory).resolve()
            if not target.is_relative_to(root) or target.relative_to(root).parts[:1] not in ((), ("index.html",), ("css",), ("js",), ("assets",)):
                self.send_error(404)
                return
            super().do_GET()

    def do_POST(self):
        if self.headers.get("Host") != self.expected_host:
            self.send_error(403)
            return
        if self.path not in ("/v1/qr/generate", "/v1/qr/preview"):
            self.send_error(404)
            return
        if self.headers.get("Content-Type") != "application/json":
            self.send_error(415)
            return
        try:
            size = int(self.headers.get("Content-Length", "-1"))
        except ValueError:
            size = -1
        if not 0 <= size <= 1024 * 1024:
            self.send_error(413)
            return
        if self.headers.get("Origin") not in (None, f"http://{self.expected_host}"):
            self.send_error(403)
            return
        self.proxy("POST", self.path, self.rfile.read(size))

    def proxy(self, method, path, body=None):
        conn = http.client.HTTPConnection("127.0.0.1", self.gateway_port, timeout=18)
        try:
            conn.request(method, path, body=body, headers={"Content-Type": "application/json"} if body is not None else {})
            response = conn.getresponse()
            payload = response.read(32 * 1024 * 1024 + 1)
            if len(payload) > 32 * 1024 * 1024:
                self.send_error(502)
                return
            self.send_response(response.status)
            for header in ("Content-Type", "Retry-After", "X-Request-ID"):
                if response.getheader(header):
                    self.send_header(header, response.getheader(header))
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)
        except (OSError, http.client.HTTPException):
            self.send_error(503)
        finally:
            conn.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=9000)
    parser.add_argument("--gateway-port", type=int, default=8080)
    parser.add_argument("--lan-ip", help="Explicit private IPv4 of this computer (development only)")
    args = parser.parse_args()
    try:
        host = lan_host(args.lan_ip)
    except ValueError:
        parser.error("--lan-ip requires a private IPv4 address of this computer")
    Handler.gateway_port = args.gateway_port
    directory = Path(__file__).resolve().parents[1]
    print(f"Gen QR: http://{host}:{args.port}")
    ThreadingHTTPServer((host, args.port), partial(Handler, directory=str(directory))).serve_forever()
