"""Local fixed-route proxy checks using a synthetic upstream, no Firebase."""
import http.client
import importlib.util
import threading
import unittest
from functools import partial
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

WEB = Path(__file__).resolve().parents[1]
spec = importlib.util.spec_from_file_location("serve", WEB / "scripts" / "serve.py")
serve = importlib.util.module_from_spec(spec)
spec.loader.exec_module(serve)


class Upstream(BaseHTTPRequestHandler):
    def do_GET(self):
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.end_headers()
        self.wfile.write(b"[]")

    def do_POST(self):
        self.rfile.read(int(self.headers["Content-Length"]))
        self.send_response(429)
        self.send_header("Content-Type", "application/problem+json")
        self.send_header("Retry-After", "3")
        self.end_headers()
        self.wfile.write(b"{}")

    def log_message(self, *args):
        pass


class ProxyTest(unittest.TestCase):
    def test_lan_binding_configuration(self):
        self.assertEqual(serve.lan_host(None), "127.0.0.1")
        self.assertEqual(serve.lan_host("192.168.1.20"), "192.168.1.20")
        self.assertEqual(serve.lan_host("10.0.0.5"), "10.0.0.5")

    @classmethod
    def setUpClass(cls):
        cls.upstream = ThreadingHTTPServer(("127.0.0.1", 0), Upstream)
        serve.Handler.gateway_port = cls.upstream.server_port
        cls.web = ThreadingHTTPServer(("127.0.0.1", 0), partial(serve.Handler, directory=str(WEB)))
        for server in (cls.upstream, cls.web):
            threading.Thread(target=server.serve_forever, daemon=True).start()

    @classmethod
    def tearDownClass(cls):
        for server in (cls.web, cls.upstream):
            server.shutdown()
            server.server_close()

    def request(self, method, url, body=None, headers=None):
        conn = http.client.HTTPConnection("127.0.0.1", self.web.server_port, timeout=5)
        try:
            conn.request(method, url, body=body, headers=headers or {})
            res = conn.getresponse()
            return res.status, dict(res.getheaders()), res.read()
        finally:
            conn.close()

    def test_static_and_templates(self):
        self.assertEqual(self.request("GET", "/")[0], 200)
        self.assertEqual(self.request("GET", "/v1/templates")[2], b"[]")
        self.assertEqual(self.request("GET", "/assets/brand/genqr-symbol.png")[0], 200)

    def test_only_public_routes(self):
        self.assertEqual(self.request("GET", "/v1/projects")[0], 404)
        self.assertEqual(self.request("GET", "/scripts/serve.py")[0], 404)

    def test_retry_header(self):
        status, headers, _ = self.request("POST", "/v1/qr/preview", b"{}", {"Content-Type": "application/json"})
        self.assertEqual(status, 429)
        self.assertEqual(headers["Retry-After"], "3")


if __name__ == "__main__":
    unittest.main()
