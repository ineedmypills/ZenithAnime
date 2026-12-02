#!/usr/bin/env python3
"""
Zenith Control Protocol CLI Client.

Allows AI coding agents and developers to drive and inspect running Zenith.App instances
via local IPC/TCP channel.
"""

import argparse
import json
import socket
import sys
from typing import Any, Dict, Optional


def send_control_request(
    host: str,
    port: int,
    method: str,
    params: Optional[Dict[str, Any]] = None,
    req_id: int = 1,
    timeout: float = 10.0,
) -> Dict[str, Any]:
    if params is None:
        params = {}

    payload = {
        "id": req_id,
        "method": method,
        "params": params,
    }
    encoded_request = (json.dumps(payload) + "\n").encode("utf-8")

    sock = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    sock.settimeout(timeout)
    try:
        sock.connect((host, port))
        sock.sendall(encoded_request)

        response_bytes = bytearray()
        while True:
            chunk = sock.recv(4096)
            if not chunk:
                break
            response_bytes.extend(chunk)
            if b"\n" in chunk:
                break

        if not response_bytes:
            raise ConnectionError("Server closed connection without responding")

        response_str = response_bytes.decode("utf-8").strip()
        return json.loads(response_str)
    finally:
        sock.close()


def run_interactive(host: str, port: int, timeout: float = 10.0) -> None:
    print(f"Connected to Zenith Control Protocol at {host}:{port}")
    print("Type method name (and optional JSON params), or 'exit'/'quit' to leave.")
    print("Example: app.ping")
    print("Example: ui.screenshot {\"path\": \"/tmp/zenith.png\"}")
    req_id = 1
    while True:
        try:
            line = input("zenith> ").strip()
            if not line:
                continue
            if line.lower() in ("exit", "quit"):
                break

            parts = line.split(maxsplit=1)
            method = parts[0]
            params = {}
            if len(parts) > 1:
                try:
                    params = json.loads(parts[1])
                except json.JSONDecodeError as err:
                    print(f"Error parsing params JSON: {err}", file=sys.stderr)
                    continue

            resp = send_control_request(host, port, method, params, req_id, timeout)
            req_id += 1
            print(json.dumps(resp, indent=2, ensure_ascii=False))
        except (KeyboardInterrupt, EOFError):
            print("\nExiting.")
            break
        except Exception as e:
            print(f"Error: {e}", file=sys.stderr)


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Drive and inspect running Zenith.App via TCP Control Protocol."
    )
    parser.add_argument("--host", default="127.0.0.1", help="Target host (default: 127.0.0.1)")
    parser.add_argument("--port", type=int, default=7979, help="Target TCP port (default: 7979)")
    parser.add_argument("--method", help="RPC method to execute (e.g. app.ping, app.status, ui.dump_tree)")
    parser.add_argument("--params", default="{}", help="JSON parameters for the method")
    parser.add_argument("--id", type=int, default=1, help="Request ID (default: 1)")
    parser.add_argument("--timeout", type=float, default=10.0, help="Socket timeout in seconds (default: 10.0)")
    parser.add_argument("--interactive", action="store_true", help="Start interactive REPL session")

    args = parser.parse_args()

    if args.interactive:
        run_interactive(args.host, args.port, args.timeout)
        return 0

    if not args.method:
        parser.error("--method is required unless --interactive is set")

    try:
        params_dict = json.loads(args.params)
    except json.JSONDecodeError as e:
        print(f"Invalid JSON passed to --params: {e}", file=sys.stderr)
        return 1

    try:
        response = send_control_request(
            host=args.host,
            port=args.port,
            method=args.method,
            params=params_dict,
            req_id=args.id,
            timeout=args.timeout,
        )
        print(json.dumps(response, indent=2, ensure_ascii=False))

        if response.get("error"):
            return 1
        return 0
    except Exception as e:
        print(f"Control client error: {e}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    sys.exit(main())
