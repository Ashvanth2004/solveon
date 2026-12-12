import React, { useEffect, useRef, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Radio, Send, Users, Wifi, WifiOff } from 'lucide-react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import { discussionApi, problemApi } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import { ChatMessageDto, PresenceEventDto, ProblemDto, UserSummary } from '@/types';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Avatar } from '@/components/ui/Avatar';
import { StatusBadge } from '@/components/ui/Badge';
import { ErrorState, LoadingSpinner } from '@/components/ui/States';

export function LiveDiscussionPage() {
  const { id } = useParams<{ id: string }>();
  const { user, token } = useAuth();
  const toast = useToast();

  const [problem, setProblem] = useState<ProblemDto | null>(null);
  const [messages, setMessages] = useState<ChatMessageDto[]>([]);
  const [onlineUsers, setOnlineUsers] = useState<UserSummary[]>([]);
  const [typingUsers, setTypingUsers] = useState<string[]>([]);
  const [connected, setConnected] = useState(false);
  const [draft, setDraft] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const clientRef = useRef<Client | null>(null);
  const bottomRef = useRef<HTMLDivElement | null>(null);
  const typingTimeoutRef = useRef<number | null>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  useEffect(() => {
    if (!id) return;
    setLoading(true);
    Promise.all([
      problemApi.getById(id, false),
      discussionApi.getMessages(id),
      discussionApi.getPresence(id).catch(() => []),
    ])
      .then(([p, history, initialOnline]) => {
        setProblem(p);
        setMessages(history);
        if (initialOnline.length > 0) {
          setOnlineUsers(initialOnline);
        }
      })
      .catch((err) => setError(getErrorMessage(err, 'Failed to load discussion room')))
      .finally(() => setLoading(false));
  }, [id]);

  useEffect(() => {
    if (!id || !token) return;
    let active = true;
    const wsUrl = import.meta.env.VITE_WS_URL || '/ws';

    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 4000,
      onConnect: () => {
        if (!active) return;
        setConnected(true);

        client.subscribe(`/topic/problems/${id}`, (frame) => {
          try {
            const incoming = JSON.parse(frame.body) as ChatMessageDto;
            setMessages((prev) => {
              if (incoming.id && prev.some((m) => m.id === incoming.id)) return prev;
              return [...prev, incoming];
            });
          } catch {
            // ignore malformed frame
          }
        });

        client.subscribe(`/topic/problems/${id}/presence`, (frame) => {
          try {
            const evt = JSON.parse(frame.body) as PresenceEventDto;
            setOnlineUsers(evt.onlineUsers || []);
          } catch {
            // ignore
          }
        });

        client.subscribe(`/topic/problems/${id}/typing`, (frame) => {
          try {
            const evt = JSON.parse(frame.body) as { username: string; typing: boolean };
            if (evt.username === user?.username) return;
            setTypingUsers((prev) =>
              evt.typing
                ? prev.includes(evt.username)
                  ? prev
                  : [...prev, evt.username]
                : prev.filter((u) => u !== evt.username)
            );
          } catch {
            // ignore
          }
        });

        client.subscribe(`/topic/problems/${id}/updates`, (frame) => {
          try {
            const evt = JSON.parse(frame.body) as { type?: string; payload?: { status?: string } };
            if (evt.type === 'PROBLEM_SOLVED' && evt.payload?.status) {
              setProblem((prev) => (prev ? { ...prev, status: 'SOLVED' } : prev));
              toast.success('A solution was accepted! Problem marked SOLVED.');
            }
          } catch {
            // ignore
          }
        });

        client.publish({ destination: `/app/problems/${id}/join`, body: '{}' });
      },
      onDisconnect: () => setConnected(false),
      onStompError: () => {
        setConnected(false);
        toast.error('WebSocket connection error');
      },
    });

    client.activate();
    clientRef.current = client;

    return () => {
      active = false;
      if (client.connected) {
        client.publish({ destination: `/app/problems/${id}/leave`, body: '{}' });
      }
      client.deactivate();
      clientRef.current = null;
    };
  }, [id, token, user?.username]);

  const sendTyping = (isTyping: boolean) => {
    if (!clientRef.current?.connected || !id) return;
    clientRef.current.publish({
      destination: `/app/problems/${id}/typing`,
      body: JSON.stringify({ typing: isTyping }),
    });
  };

  const handleDraftChange = (val: string) => {
    setDraft(val);
    sendTyping(true);
    if (typingTimeoutRef.current) window.clearTimeout(typingTimeoutRef.current);
    typingTimeoutRef.current = window.setTimeout(() => sendTyping(false), 1800);
  };

  const handleSend = (e: React.FormEvent) => {
    e.preventDefault();
    const content = draft.trim();
    if (!content || !id) return;
    if (!clientRef.current?.connected) {
      toast.warning('Reconnecting to live room...');
      return;
    }
    clientRef.current.publish({
      destination: `/app/problems/${id}/chat`,
      body: JSON.stringify({ content }),
    });
    sendTyping(false);
    setDraft('');
  };

  if (loading) return <LoadingSpinner label="Connecting to discussion room..." />;
  if (error || !problem) return <ErrorState message={error || 'Room not found'} />;

  return (
    <div className="max-w-6xl mx-auto space-y-4 animate-fade-in">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3 min-w-0">
          <Link to={`/problems/${problem.id}`}>
            <Button variant="outline" size="sm" icon={<ArrowLeft className="h-4 w-4" />}>
              Problem
            </Button>
          </Link>
          <div className="min-w-0">
            <div className="flex items-center gap-2">
              <Radio className={`h-4 w-4 ${connected ? 'text-emerald-400 animate-pulse' : 'text-amber-400'}`} />
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Live Discussion Room
              </span>
              <StatusBadge status={problem.status} />
            </div>
            <h1 className="text-lg sm:text-xl font-bold truncate">{problem.title}</h1>
          </div>
        </div>

        <div className="inline-flex items-center gap-2 rounded-full border border-slate-200 dark:border-indigo-500/20 px-3 py-1.5 text-xs font-medium">
          {connected ? (
            <>
              <Wifi className="h-3.5 w-3.5 text-emerald-400" />
              <span className="text-emerald-500 dark:text-emerald-300">Connected (STOMP)</span>
            </>
          ) : (
            <>
              <WifiOff className="h-3.5 w-3.5 text-amber-400" />
              <span className="text-amber-500">Connecting...</span>
            </>
          )}
        </div>
      </div>

      <div className="grid lg:grid-cols-12 gap-5">
        {/* Chat Column */}
        <Card padding="none" className="lg:col-span-9 flex flex-col h-[68vh]">
          <div className="flex-1 overflow-y-auto p-4 sm:p-5 space-y-3">
            {messages.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center text-sm text-slate-500 dark:text-slate-400">
                <p>No messages yet. Start the live technical discussion below!</p>
              </div>
            ) : (
              messages.map((m, idx) => {
                if (m.messageType === 'JOIN' || m.messageType === 'LEAVE' || m.messageType === 'SYSTEM') {
                  return (
                    <div key={`${m.createdAt}-${idx}`} className="text-center">
                      <span className="inline-block rounded-full bg-slate-100 dark:bg-navy-900 px-3 py-1 text-[11px] text-slate-500 dark:text-slate-400">
                        {m.content}
                      </span>
                    </div>
                  );
                }

                const isSelf = m.senderId === user?.id;
                return (
                  <div
                    key={m.id || `${m.createdAt}-${idx}`}
                    className={`flex items-start gap-2.5 ${isSelf ? 'flex-row-reverse' : ''}`}
                  >
                    <Avatar username={m.senderUsername} avatarUrl={m.senderAvatarUrl} size="sm" />
                    <div className={`max-w-[78%] space-y-1 ${isSelf ? 'items-end text-right' : ''}`}>
                      <div className="flex items-center gap-2 text-[11px] text-slate-400">
                        <span className="font-semibold text-slate-700 dark:text-slate-200">
                          {m.senderUsername}
                        </span>
                        <span>{new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' })}</span>
                      </div>
                      <div
                        className={`rounded-2xl px-4 py-2.5 text-sm leading-relaxed whitespace-pre-wrap text-left ${
                          isSelf
                            ? 'bg-gradient-to-r from-blue-600 to-indigo-600 text-white'
                            : 'bg-slate-100 dark:bg-navy-900 text-slate-800 dark:text-slate-100 border border-slate-200/70 dark:border-slate-700/50'
                        }`}
                      >
                        {m.content}
                      </div>
                    </div>
                  </div>
                );
              })
            )}
            <div ref={bottomRef} />
          </div>

          {/* Typing Indicator */}
          {typingUsers.length > 0 && (
            <div className="px-5 py-1.5 text-xs text-indigo-400 italic border-t border-slate-200/50 dark:border-slate-800/70">
              {typingUsers.join(', ')} {typingUsers.length === 1 ? 'is' : 'are'} typing...
            </div>
          )}

          {/* Message Composer */}
          <form
            onSubmit={handleSend}
            className="border-t border-slate-200/80 dark:border-indigo-500/20 p-3 sm:p-4 flex gap-2.5"
          >
            <input
              type="text"
              value={draft}
              onChange={(e) => handleDraftChange(e.target.value)}
              placeholder="Write a real-time message to this room..."
              className="flex-1 rounded-xl border border-slate-300 dark:border-slate-700/80 bg-white dark:bg-navy-900/80 px-4 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
            />
            <Button type="submit" disabled={!draft.trim()} icon={<Send className="h-4 w-4" />}>
              Send
            </Button>
          </form>
        </Card>

        {/* Online Participants */}
        <Card className="lg:col-span-3 space-y-4 h-fit">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold flex items-center gap-2">
              <Users className="h-4 w-4 text-emerald-400" />
              Online ({onlineUsers.length})
            </h2>
          </div>
          {onlineUsers.length === 0 ? (
            <p className="text-xs text-slate-500 dark:text-slate-400">
              Connecting presence list...
            </p>
          ) : (
            <div className="space-y-2.5">
              {onlineUsers.map((u) => (
                <Link
                  key={u.id}
                  to={`/profile/${u.username}`}
                  className="flex items-center gap-2.5 rounded-xl p-2 hover:bg-slate-100 dark:hover:bg-white/5 transition-colors"
                >
                  <Avatar username={u.username} avatarUrl={u.avatarUrl} size="sm" online />
                  <div className="min-w-0">
                    <p className="text-xs font-semibold truncate">{u.username}</p>
                    <p className="text-[11px] text-slate-400">{u.reputationPoints} rep</p>
                  </div>
                </Link>
              ))}
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
