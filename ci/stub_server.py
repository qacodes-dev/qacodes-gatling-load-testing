#!/usr/bin/env python3
"""
Lightweight demo-shop stub used as the SUT for CI.

The real target of this suite is a demo shop / e-commerce REST API addressed via
BASE_URL. A live public endpoint is not guaranteed stable for CI, so the
workflow starts this tiny stub and points BASE_URL at it. It implements exactly
the response contract the simulations expect — nothing more — using only the
Python standard library (no dependencies to install).

Endpoints:
  POST /auth/login          -> 200 {"token": "...", "userId": "..."}
  GET  /products            -> 200 [ ... ]
  GET  /products/{id}       -> 200 {"productId": "..."}
  POST /cart                -> 201 {"cartId": "..."}
  POST /orders              -> 201 {"orderId": "...", "status": "confirmed"}

Run: python3 ci/stub_server.py [port]   (default port 8080)
"""

import json
import sys
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PRODUCTS = [
    {"productId": f"SKU-100{i}", "productName": f"Demo Item {i}", "price": 9.99 + i}
    for i in range(1, 11)
]


class Handler(BaseHTTPRequestHandler):
    protocol_version = "HTTP/1.1"

    def _send(self, code, payload):
        body = json.dumps(payload).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _drain_body(self):
        length = int(self.headers.get("Content-Length", 0) or 0)
        if length:
            self.rfile.read(length)

    def do_GET(self):
        path = self.path.split("?", 1)[0]
        if path == "/products":
            self._send(200, PRODUCTS)
        elif path.startswith("/products/"):
            pid = path.rsplit("/", 1)[-1]
            self._send(200, {"productId": pid, "productName": "Demo Item", "price": 19.99})
        elif path in ("/", "/health"):
            self._send(200, {"status": "ok"})
        else:
            self._send(404, {"error": "not found"})

    def do_POST(self):
        self._drain_body()
        path = self.path.split("?", 1)[0]
        if path == "/auth/login":
            self._send(200, {"token": "stub-jwt-token", "userId": "u-1001"})
        elif path == "/cart":
            self._send(201, {"cartId": "cart-9001"})
        elif path == "/orders":
            self._send(201, {"orderId": "ord-42", "status": "confirmed"})
        else:
            self._send(404, {"error": "not found"})

    # Silence per-request logging so CI output stays readable.
    def log_message(self, *args):
        pass


def main():
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 8080
    server = ThreadingHTTPServer(("0.0.0.0", port), Handler)
    print(f"demo-shop stub listening on http://0.0.0.0:{port}")
    server.serve_forever()


if __name__ == "__main__":
    main()
