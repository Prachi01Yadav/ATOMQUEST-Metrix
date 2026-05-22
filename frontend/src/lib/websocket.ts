import { useEffect, useRef } from "react";
import { buildWebSocketUrl } from "./env";

export type WsEvent = {
  type: string;
  [key: string]: unknown;
};

type Handler = (event: WsEvent) => void;

const handlers = new Set<Handler>();
let socket: WebSocket | null = null;

export function connectWebSocket(token: string) {
  disconnectWebSocket();
  socket = new WebSocket(buildWebSocketUrl(token));
  socket.onmessage = (msg) => {
    try {
      const data = JSON.parse(msg.data) as WsEvent;
      handlers.forEach((h) => h(data));
    } catch {
      /* ignore */
    }
  };
  socket.onclose = () => {
    socket = null;
  };
}

export function disconnectWebSocket() {
  socket?.close();
  socket = null;
}

export function subscribeWs(handler: Handler): () => void {
  handlers.add(handler);
  return () => {
    handlers.delete(handler);
  };
}

export function useWebSocket(onEvent: Handler) {
  const ref = useRef(onEvent);
  ref.current = onEvent;
  useEffect(() => {
    const unsub = subscribeWs((e) => ref.current(e));
    return unsub;
  }, []);
}
