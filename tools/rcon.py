"""Minimal RCON client used to drive a local dev server while testing this mod.

The password is deliberately not hard-coded: pass it with --password, the
RCON_PASSWORD environment variable, or put it in your own dev server.properties
(which is git-ignored along with the rest of run/).

Examples:
    python rcon.py "list"
    python rcon.py --password secret "/piglintweak"
    RCON_PASSWORD=secret python rcon.py "list"
"""
import argparse
import os
import socket
import struct
import sys
import time


class Rcon:
    def __init__(self, host="127.0.0.1", port=25575, password="", timeout=10):
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(timeout)
        self._req_id = 0
        self._send(3, password)
        rid, kind, _ = self._recv()
        if rid == -1:
            raise RuntimeError("rcon auth failed")

    def _send(self, kind, body):
        self._req_id += 1
        payload = struct.pack("<ii", self._req_id, kind) + body.encode("utf8") + b"\x00\x00"
        self.sock.sendall(struct.pack("<i", len(payload)) + payload)
        return self._req_id

    def _recv_exact(self, n):
        buf = b""
        while len(buf) < n:
            chunk = self.sock.recv(n - len(buf))
            if not chunk:
                raise RuntimeError("rcon connection closed")
            buf += chunk
        return buf

    def _recv(self):
        (length,) = struct.unpack("<i", self._recv_exact(4))
        data = self._recv_exact(length)
        rid, kind = struct.unpack("<ii", data[:8])
        return rid, kind, data[8:-2].decode("utf8", "replace")

    def cmd(self, command):
        self._send(2, command)
        _, _, body = self._recv()
        return body

    def close(self):
        self.sock.close()


def main():
    parser = argparse.ArgumentParser(description="Send commands to a Minecraft server over RCON.")
    parser.add_argument("commands", nargs="*", help="commands to run, one per argument")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=25575)
    parser.add_argument("--password", default=os.environ.get("RCON_PASSWORD", ""),
                        help="RCON password (default: $RCON_PASSWORD)")
    args = parser.parse_args()

    if not args.password:
        parser.error("no RCON password given: use --password or set $RCON_PASSWORD")

    r = Rcon(args.host, args.port, args.password)
    for line in args.commands:
        print(f"> {line}")
        print(r.cmd(line))
        time.sleep(0.05)
    r.close()


if __name__ == "__main__":
    sys.exit(main())
