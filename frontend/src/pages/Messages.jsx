import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { ExternalLink, MessageSquare, Send, Wifi, WifiOff } from 'lucide-react'
import { messageService } from '../services/messageService'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import { formatDateTime } from '../utils/formatters'
import StatusBadge from '../components/StatusBadge'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'

export default function Messages() {
  const [searchParams, setSearchParams] = useSearchParams()
  const activeIdParam = searchParams.get('conversationId')

  const { user, wsConnected, subscribeWs, refreshUnreadCount } = useAuth()
  const { showToast } = useToast()

  const [conversations, setConversations] = useState([])
  const [activeConv, setActiveConv] = useState(null)
  const [messages, setMessages] = useState([])
  const [draft, setDraft] = useState('')
  const [loadingList, setLoadingList] = useState(true)
  const [loadingThread, setLoadingThread] = useState(false)
  const [sending, setSending] = useState(false)
  const [error, setError] = useState('')

  const bottomRef = useRef(null)
  const activeConvIdRef = useRef(null)

  const scrollToBottom = useCallback(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [])

  const loadConversations = useCallback(async () => {
    try {
      const list = await messageService.listConversations()
      setConversations(list)
      return list
    } catch (err) {
      setError(err.message || 'Unable to load conversations.')
      return []
    } finally {
      setLoadingList(false)
    }
  }, [])

  const openThread = useCallback(
    async (convId) => {
      if (!convId) return
      setLoadingThread(true)
      activeConvIdRef.current = Number(convId)
      try {
        const detail = await messageService.getConversationMessages(convId)
        setActiveConv(detail.conversation)
        setMessages(detail.messages || [])
        setConversations((prev) =>
          prev.map((c) => (c.id === detail.conversation.id ? { ...c, unreadCount: 0 } : c))
        )
        await refreshUnreadCount()
      } catch (err) {
        showToast(err.message || 'Unable to load messages.', 'error')
      } finally {
        setLoadingThread(false)
      }
    },
    [refreshUnreadCount, showToast]
  )

  useEffect(() => {
    const timer = setTimeout(() => {
      loadConversations().then((list) => {
        if (activeIdParam) {
          openThread(activeIdParam)
        } else if (list.length > 0) {
          setSearchParams({ conversationId: String(list[0].id) }, { replace: true })
          openThread(list[0].id)
        }
      })
    }, 0)
    return () => clearTimeout(timer)
  }, []) // eslint-disable-line react-hooks/exhaustive-deps

  useEffect(() => {
    scrollToBottom()
  }, [messages, scrollToBottom])

  useEffect(() => {
    return subscribeWs((event) => {
      if (event.type === 'message') {
        const msg = event.payload
        if (activeConvIdRef.current === msg.conversationId) {
          setMessages((prev) => (prev.some((m) => m.id === msg.id) ? prev : [...prev, msg]))
          if (msg.senderId !== user?.id) {
            messageService.getConversationMessages(msg.conversationId).then(() => {
              refreshUnreadCount()
            })
          }
        }
        loadConversations()
      } else if (event.type === 'read') {
        const evt = event.payload
        if (activeConvIdRef.current === evt.conversationId) {
          setMessages((prev) =>
            prev.map((m) => (m.senderId === user?.id ? { ...m, read: true } : m))
          )
        }
      }
    })
  }, [subscribeWs, user?.id, loadConversations, refreshUnreadCount])

  async function handleSend(e) {
    e.preventDefault()
    const text = draft.trim()
    if (!text || !activeConv) return
    setSending(true)
    try {
      const created = await messageService.sendMessage(activeConv.id, text)
      setMessages((prev) => (prev.some((m) => m.id === created.id) ? prev : [...prev, created]))
      setDraft('')
      loadConversations()
    } catch (err) {
      showToast(err.message || 'Failed to send message.', 'error')
    } finally {
      setSending(false)
    }
  }

  function handleSelectThread(id) {
    setSearchParams({ conversationId: String(id) })
    openThread(id)
  }

  if (loadingList) {
    return (
      <div className="container page-section">
        <LoadingSpinner label="Loading conversations..." />
      </div>
    )
  }

  return (
    <div className="container page-section" style={{ paddingTop: 24, paddingBottom: 24 }}>
      <div className="page-header" style={{ marginBottom: 18 }}>
        <div>
          <h1 className="page-title">Private Messages</h1>
          <p className="page-subtitle">
            Communicate securely with finders and owners without exposing personal contact details.
          </p>
        </div>
        <span
          className={`badge ${wsConnected ? 'badge-success' : 'badge-neutral'}`}
          title="Real-time messaging connection status"
        >
          {wsConnected ? <Wifi size={13} /> : <WifiOff size={13} />}
          {wsConnected ? 'Live Connected' : 'Standard Sync'}
        </span>
      </div>

      {error && <div className="alert alert-error" style={{ marginBottom: 16 }}>{error}</div>}

      {conversations.length === 0 ? (
        <EmptyState
          icon={MessageSquare}
          title="No conversations yet"
          description="Browse lost and found listings and click Contact Finder or Contact Owner to start a private conversation."
          action={
            <Link to="/browse" className="btn btn-primary btn-sm">
              Browse Items
            </Link>
          }
        />
      ) : (
        <div className="chat-layout">
          <aside className="chat-sidebar">
            <div className="chat-sidebar-header">Conversations ({conversations.length})</div>
            <div className="chat-thread-list">
              {conversations.map((conv) => (
                <button
                  key={conv.id}
                  type="button"
                  onClick={() => handleSelectThread(conv.id)}
                  className={`chat-thread-item ${activeConv?.id === conv.id ? 'active' : ''}`}
                >
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
                    <strong style={{ fontSize: '0.92rem', color: 'var(--bg-navy)' }}>
                      {conv.otherUserName}
                    </strong>
                    {conv.unreadCount > 0 && <span className="nav-badge">{conv.unreadCount}</span>}
                  </div>
                  <div style={{ fontSize: '0.82rem', color: 'var(--accent)', fontWeight: 500 }}>
                    {conv.itemTitle} ({conv.itemPublicCode})
                  </div>
                  <div
                    style={{
                      fontSize: '0.8rem',
                      color: 'var(--text-muted)',
                      whiteSpace: 'nowrap',
                      overflow: 'hidden',
                      textOverflow: 'ellipsis',
                    }}
                  >
                    {conv.lastMessagePreview || 'No messages yet'}
                  </div>
                </button>
              ))}
            </div>
          </aside>

          <section className="chat-main">
            {!activeConv ? (
              <div style={{ margin: 'auto', color: 'var(--text-muted)', padding: 32 }}>
                Select a conversation to view messages.
              </div>
            ) : (
              <>
                <div className="chat-main-header">
                  <div>
                    <div style={{ fontWeight: 600, color: 'var(--bg-navy)' }}>
                      {activeConv.otherUserName}
                    </div>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 3, flexWrap: 'wrap' }}>
                      <span style={{ fontSize: '0.84rem', color: 'var(--text-muted)' }}>
                        Item: {activeConv.itemTitle} ({activeConv.itemPublicCode})
                      </span>
                      <StatusBadge value={activeConv.itemType} />
                      <StatusBadge value={activeConv.itemStatus} />
                    </div>
                  </div>
                  <Link to={`/items/${activeConv.itemId}`} className="btn btn-secondary btn-sm">
                    View Item <ExternalLink size={14} />
                  </Link>
                </div>

                <div className="chat-messages">
                  {loadingThread ? (
                    <LoadingSpinner label="Loading message history..." />
                  ) : messages.length === 0 ? (
                    <div style={{ margin: 'auto', textAlign: 'center', color: 'var(--text-muted)', fontSize: '0.9rem' }}>
                      No messages yet. Introduce yourself and describe the item details below.
                    </div>
                  ) : (
                    messages.map((msg) => {
                      const isMine = msg.senderId === user?.id
                      return (
                        <div
                          key={msg.id}
                          className={`chat-bubble-row ${isMine ? 'mine' : 'theirs'}`}
                        >
                          <div className="chat-bubble">{msg.content}</div>
                          <div className="chat-meta">
                            {isMine ? 'You' : msg.senderName} · {formatDateTime(msg.createdAt)}
                            {isMine && msg.read ? ' · Read' : ''}
                          </div>
                        </div>
                      )
                    })
                  )}
                  <div ref={bottomRef} />
                </div>

                {activeConv.canSendMessage ? (
                  <form className="chat-composer" onSubmit={handleSend}>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="Write a private message..."
                      value={draft}
                      onChange={(e) => setDraft(e.target.value)}
                      maxLength={2000}
                    />
                    <button
                      type="submit"
                      className="btn btn-primary"
                      disabled={sending || !draft.trim()}
                    >
                      <Send size={15} /> {sending ? 'Sending...' : 'Send'}
                    </button>
                  </form>
                ) : (
                  <div
                    className="alert alert-warning"
                    style={{ margin: 12, borderRadius: 'var(--radius-sm)' }}
                  >
                    Messaging is closed because this listing is {activeConv.itemStatus}.
                  </div>
                )}
              </>
            )}
          </section>
        </div>
      )}
    </div>
  )
}
