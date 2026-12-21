import json, sys, threading
from collections import deque
from http.server import BaseHTTPRequestHandler, HTTPServer

EVENTS = deque(maxlen=200)
LOCK = threading.Lock()
SEQ = 0

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path.startswith("/events"):
            with LOCK:
                payload = json.dumps(list(EVENTS)).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(payload)
        else:
            self.send_response(404)
            self.end_headers()
    def log_message(self, format, *args): return

def main():
    if len(sys.argv) < 2:
        print("Usage: python tiktok_bridge.py <tiktok_username> [port]")
        sys.exit(1)
    username = sys.argv[1].lstrip("@")
    port = int(sys.argv[2]) if len(sys.argv) > 2 else 8765
    threading.Thread(target=lambda: HTTPServer(("127.0.0.1", port), Handler).serve_forever(), daemon=True).start()
    from TikTokLive import TikTokLiveClient
    from TikTokLive.events import CommentEvent
    client = TikTokLiveClient(unique_id=f"@{username}")
    @client.on(CommentEvent)
    async def on_comment(event):
        global SEQ
        with LOCK:
            SEQ += 1
            EVENTS.append({"id": SEQ, "user": getattr(event.user, "unique_id", "viewer"), "text": getattr(event, "comment", "")})
    print(f"[TikTok Bridge] Running on http://127.0.0.1:{port}/events for @{username}")
    client.run()

if __name__ == "__main__":
    main()
