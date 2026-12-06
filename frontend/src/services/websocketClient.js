import { Client } from '@stomp/stompjs'
import { getStoredToken } from './apiClient'

function resolveWsUrl() {
  const configured = (import.meta.env.VITE_API_BASE_URL || '').replace(/\/$/, '')
  if (configured) {
    return `${configured.replace(/^http/, 'ws')}/ws`
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}/ws`
}

export function createStompClient({ onMessage, onReadReceipt, onConnectChange }) {
  const token = getStoredToken()
  if (!token) return null

  const client = new Client({
    brokerURL: resolveWsUrl(),
    connectHeaders: {
      Authorization: `Bearer ${token}`,
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    onConnect: () => {
      onConnectChange?.(true)
      client.subscribe('/user/queue/messages', (frame) => {
        try {
          const payload = JSON.parse(frame.body)
          onMessage?.(payload)
        } catch {
          // ignore malformed frame
        }
      })
      client.subscribe('/user/queue/read-receipts', (frame) => {
        try {
          const payload = JSON.parse(frame.body)
          onReadReceipt?.(payload)
        } catch {
          // ignore
        }
      })
    },
    onDisconnect: () => onConnectChange?.(false),
    onWebSocketClose: () => onConnectChange?.(false),
    onStompError: () => onConnectChange?.(false),
  })

  client.activate()
  return client
}
