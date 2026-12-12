import React, { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowLeftRight,
  Bot,
  ExternalLink,
  Globe,
  Maximize2,
  MessageSquare,
  Radio,
  Send,
  Sparkles,
  Users,
  Wifi,
  WifiOff,
} from 'lucide-react';
import { Client } from '@stomp/stompjs';
import SockJS from 'sockjs-client';
import axios from 'axios';
import { aiApi, discussionApi, WebSourceDto } from '@/api/services';
import { getErrorMessage } from '@/api/client';
import {
  ApiResponse,
  AuthResponse,
  ChatMessageDto,
  PresenceEventDto,
  ProblemDto,
  UserSummary,
} from '@/types';
import { useAuth } from '@/contexts/AuthContext';
import { useToast } from '@/contexts/ToastContext';
import { Avatar } from '@/components/ui/Avatar';
import { Button } from '@/components/ui/Button';
import { Card } from '@/components/ui/Card';

interface LiveChatPanelProps {
  problemId?: number;
  problems?: ProblemDto[];
  domainSlug?: string;
  compact?: boolean;
  hero?: boolean;
  fullRoomLink?: boolean;
  defaultMode?: 'ai' | 'room';
}

interface DirectAiMessage {
  id: string;
  sender: 'user' | 'ai';
  text: string;
  domain?: string;
  modelUsed?: string;
  webAnalyzedCount?: number;
  sources?: WebSourceDto[];
  timestamp: string;
}

export function LiveChatPanel({
  problemId: fixedProblemId,
  problems = [],
  domainSlug = 'all',
  compact = false,
  hero = false,
  fullRoomLink = true,
  defaultMode,
}: LiveChatPanelProps) {
  const { user, token, isAuthenticated } = useAuth();
  const toast = useToast();

  const [chatMode, setChatMode] = useState<'ai' | 'room'>(
    defaultMode ?? (fixedProblemId ? 'room' : 'ai')
  );
  const [searchWeb, setSearchWeb] = useState(true);

  const [aiMessages, setAiMessages] = useState<DirectAiMessage[]>([
    {
      id: 'welcome-ai',
      sender: 'ai',
      text: "Ask me anything! I combine **Solveon's domain knowledge** with **live internet analysis** (Web, Wikipedia, StackOverflow & DuckDuckGo) to give you actionable solutions with sources.",
      domain: 'multi-domain',
      modelUsed: 'solveon-knowledge + live-web',
      timestamp: new Date().toISOString(),
    },
  ]);
  const [aiInput, setAiInput] = useState('');
  const [aiSending, setAiSending] = useState(false);

  const [selectedProblemId, setSelectedProblemId] = useState<number | undefined>(
    fixedProblemId ?? problems[0]?.id
  );
  const activeProblemId = fixedProblemId ?? selectedProblemId;

  useEffect(() => {
    if (fixedProblemId) {
      setSelectedProblemId(fixedProblemId);
    } else if (!selectedProblemId && problems.length > 0) {
      setSelectedProblemId(problems[0].id);
    }
  }, [fixedProblemId, problems, selectedProblemId]);

  const [messages, setMessages] = useState<ChatMessageDto[]>([]);
  const [onlineUsers, setOnlineUsers] = useState<UserSummary[]>([]);
  const [typingUsers, setTypingUsers] = useState<string[]>([]);
  const [connected, setConnected] = useState(false);
  const [draft, setDraft] = useState('');

  const [dualMode, setDualMode] = useState(false);
  const [peerUser, setPeerUser] = useState<{ username: string; token: string } | null>(null);
  const [peerConnected, setPeerConnected] = useState(false);
  const [peerDraft, setPeerDraft] = useState('');
  const [connectingPeer, setConnectingPeer] = useState(false);

  const clientRef = useRef<Client | null>(null);
  const peerClientRef = useRef<Client | null>(null);
  const listRef = useRef<HTMLDivElement | null>(null);
  const aiListRef = useRef<HTMLDivElement | null>(null);
  const typingTimeoutRef = useRef<number | null>(null);

  useEffect(() => {
    if (listRef.current) listRef.current.scrollTop = listRef.current.scrollHeight;
  }, [messages]);

  useEffect(() => {
    if (aiListRef.current) aiListRef.current.scrollTop = aiListRef.current.scrollHeight;
  }, [aiMessages, aiSending]);

  useEffect(() => {
    if (chatMode !== 'room' || !activeProblemId || !isAuthenticated) return;
    let cancelled = false;
    discussionApi
      .getMessages(activeProblemId)
      .then((history) => {
        if (!cancelled) setMessages(history);
      })
      .catch(() => {});
    return () => {
      cancelled = true;
    };
  }, [chatMode, activeProblemId, isAuthenticated]);

  useEffect(() => {
    if (chatMode !== 'room' || !activeProblemId || !token) {
      setConnected(false);
      return;
    }

    let active = true;
    const wsUrl = import.meta.env.VITE_WS_URL || '/ws';
    const client = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 4000,
      onConnect: () => {
        if (!active) return;
        setConnected(true);
        client.subscribe(`/topic/problems/${activeProblemId}`, (frame) => {
          try {
            const incoming = JSON.parse(frame.body) as ChatMessageDto;
            setMessages((prev) =>
              incoming.id && prev.some((m) => m.id === incoming.id) ? prev : [...prev, incoming]
            );
          } catch {}
        });
        client.subscribe(`/topic/problems/${activeProblemId}/presence`, (frame) => {
          try {
            const evt = JSON.parse(frame.body) as PresenceEventDto;
            setOnlineUsers(evt.onlineUsers || []);
          } catch {}
        });
        client.subscribe(`/topic/problems/${activeProblemId}/typing`, (frame) => {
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
          } catch {}
        });
        client.publish({ destination: `/app/problems/${activeProblemId}/join`, body: '{}' });
      },
      onDisconnect: () => setConnected(false),
    });

    client.activate();
    clientRef.current = client;

    return () => {
      active = false;
      if (client.connected) {
        client.publish({ destination: `/app/problems/${activeProblemId}/leave`, body: '{}' });
      }
      client.deactivate();
      clientRef.current = null;
      setConnected(false);
    };
  }, [chatMode, activeProblemId, token, user?.username]);

  useEffect(() => {
    if (chatMode !== 'room' || !dualMode || !activeProblemId || !peerUser?.token) {
      setPeerConnected(false);
      return;
    }
    let active = true;
    const wsUrl = import.meta.env.VITE_WS_URL || '/ws';
    const pClient = new Client({
      webSocketFactory: () => new SockJS(wsUrl),
      connectHeaders: { Authorization: `Bearer ${peerUser.token}` },
      reconnectDelay: 4000,
      onConnect: () => {
        if (!active) return;
        setPeerConnected(true);
        pClient.publish({ destination: `/app/problems/${activeProblemId}/join`, body: '{}' });
      },
      onDisconnect: () => setPeerConnected(false),
    });
    pClient.activate();
    peerClientRef.current = pClient;
    return () => {
      active = false;
      if (pClient.connected) {
        pClient.publish({ destination: `/app/problems/${activeProblemId}/leave`, body: '{}' });
      }
      pClient.deactivate();
      peerClientRef.current = null;
      setPeerConnected(false);
    };
  }, [chatMode, dualMode, activeProblemId, peerUser?.token]);

  const sendDirectAiMessage = async (textOverride?: string) => {
    const prompt = (textOverride ?? aiInput).trim();
    if (!prompt || aiSending) return;

    setAiMessages((prev) => [
      ...prev,
      { id: `u-${Date.now()}`, sender: 'user', text: prompt, timestamp: new Date().toISOString() },
    ]);
    if (!textOverride) setAiInput('');
    setAiSending(true);

    try {
      const res = await aiApi.chat(prompt, domainSlug, searchWeb);
      setAiMessages((prev) => [
        ...prev,
        {
          id: `ai-${Date.now()}`,
          sender: 'ai',
          text: res.reply,
          domain: res.domainSlug,
          modelUsed: res.modelUsed,
          webAnalyzedCount: res.webAnalyzedCount,
          sources: res.sources || [],
          timestamp: res.timestamp || new Date().toISOString(),
        },
      ]);
    } catch (err) {
      toast.error(getErrorMessage(err, 'AI chatbot request failed'));
    } finally {
      setAiSending(false);
    }
  };

  const toggleDualMode = async () => {
    if (dualMode) {
      setDualMode(false);
      return;
    }
    if (peerUser) {
      setDualMode(true);
      return;
    }
    setConnectingPeer(true);
    try {
      const targetUsername = user?.username === 'priya_sys' ? 'alex_dev' : 'priya_sys';
      const apiBase = import.meta.env.VITE_API_URL || '/api';
      const res = await axios.post<ApiResponse<AuthResponse>>(`${apiBase}/auth/login`, {
        identifier: targetUsername,
        password: 'Solveon123!',
      });
      setPeerUser({ username: res.data.data.user.username, token: res.data.data.token });
      setDualMode(true);
      toast.success(`Peer session ready (${res.data.data.user.username}) in same tab!`);
    } catch (err) {
      toast.error(getErrorMessage(err, 'Could not start peer session'));
    } finally {
      setConnectingPeer(false);
    }
  };

  const sendTyping = (isTyping: boolean) => {
    if (!clientRef.current?.connected || !activeProblemId) return;
    clientRef.current.publish({
      destination: `/app/problems/${activeProblemId}/typing`,
      body: JSON.stringify({ typing: isTyping }),
    });
  };

  const handleDraftChange = (val: string) => {
    setDraft(val);
    sendTyping(true);
    if (typingTimeoutRef.current) window.clearTimeout(typingTimeoutRef.current);
    typingTimeoutRef.current = window.setTimeout(() => sendTyping(false), 1600);
  };

  const handleSendPrimary = (e: React.FormEvent) => {
    e.preventDefault();
    const content = draft.trim();
    if (!content || !activeProblemId) return;
    if (!clientRef.current?.connected) {
      toast.warning('Connecting to live room...');
      return;
    }
    clientRef.current.publish({
      destination: `/app/problems/${activeProblemId}/chat`,
      body: JSON.stringify({ content }),
    });
    sendTyping(false);
    setDraft('');
  };

  const handleSendPeer = (e: React.FormEvent) => {
    e.preventDefault();
    const content = peerDraft.trim();
    if (!content || !activeProblemId) return;
    if (!peerClientRef.current?.connected) {
      toast.warning('Connecting peer socket...');
      return;
    }
    peerClientRef.current.publish({
      destination: `/app/problems/${activeProblemId}/chat`,
      body: JSON.stringify({ content }),
    });
    setPeerDraft('');
  };

  return (
    <Card padding="none" className="flex flex-col overflow-hidden">
      {/* Antigravity-style Top Header */}
      <div className="border-b border-slate-200/80 dark:border-white/[0.08] px-4 py-3 space-y-2.5 bg-slate-50/70 dark:bg-white/[0.02]">
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2 min-w-0">
            {chatMode === 'ai' ? (
              <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-gradient-to-br from-purple-500/20 to-cyan-500/20 border border-purple-500/30">
                <Bot className="h-4 w-4 text-purple-400" />
              </div>
            ) : (
              <Radio
                className={`h-4 w-4 shrink-0 ${
                  connected ? 'text-emerald-400 animate-pulse' : 'text-amber-400'
                }`}
              />
            )}
            <div className="min-w-0">
              <h3 className="font-semibold text-sm text-slate-900 dark:text-white truncate">
                {chatMode === 'ai' ? 'Solveon AI Research Assistant' : 'Live Collaboration Room'}
              </h3>
            </div>
          </div>

          <div className="flex items-center gap-2">
            {chatMode === 'ai' && (
              <button
                type="button"
                onClick={() => setSearchWeb((v) => !v)}
                className={`inline-flex items-center gap-1 rounded-lg border px-2 py-1 text-[11px] font-medium transition-colors ${
                  searchWeb
                    ? 'border-cyan-500/40 bg-cyan-500/10 text-cyan-600 dark:text-cyan-300'
                    : 'border-slate-300 dark:border-white/10 text-slate-400'
                }`}
                title="Analyze live internet data alongside Solveon knowledge"
              >
                <Globe className="h-3 w-3" />
                {searchWeb ? 'Live Web ON' : 'Offline'}
              </button>
            )}

            <div className="inline-flex rounded-lg border border-slate-300 dark:border-white/10 p-0.5 bg-white/70 dark:bg-black/30">
              <button
                type="button"
                onClick={() => setChatMode('ai')}
                className={`inline-flex items-center gap-1 rounded-md px-2.5 py-1 text-[11px] font-semibold transition-colors ${
                  chatMode === 'ai'
                    ? 'bg-gradient-to-r from-indigo-600 to-purple-600 text-white'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                <Sparkles className="h-3 w-3" />
                AI Chat
              </button>
              <button
                type="button"
                onClick={() => setChatMode('room')}
                className={`inline-flex items-center gap-1 rounded-md px-2.5 py-1 text-[11px] font-semibold transition-colors ${
                  chatMode === 'room'
                    ? 'bg-gradient-to-r from-blue-600 to-indigo-600 text-white'
                    : 'text-slate-600 dark:text-slate-400'
                }`}
              >
                <MessageSquare className="h-3 w-3" />
                Live Room
              </button>
            </div>
          </div>
        </div>

        {chatMode === 'room' && (
          <>
            <div className="flex items-center justify-between gap-2">
              {!fixedProblemId && problems.length > 0 ? (
                <select
                  value={activeProblemId ?? ''}
                  onChange={(e) => setSelectedProblemId(Number(e.target.value))}
                  className="flex-1 min-w-0 rounded-lg border border-slate-300 dark:border-white/10 bg-white dark:bg-black/40 px-2.5 py-1.5 text-xs font-medium truncate"
                >
                  {problems.map((p) => (
                    <option key={p.id} value={p.id}>
                      Room #{p.id}: {p.title}
                    </option>
                  ))}
                </select>
              ) : (
                <span className="text-xs text-slate-400">Real-time STOMP room</span>
              )}

              <div className="flex items-center gap-1 shrink-0">
                {activeProblemId && (
                  <button
                    type="button"
                    onClick={toggleDualMode}
                    disabled={connectingPeer}
                    className={`inline-flex items-center gap-1 rounded-lg border px-2 py-1 text-[11px] font-medium transition-colors ${
                      dualMode
                        ? 'border-purple-500/50 bg-purple-500/15 text-purple-600 dark:text-purple-300'
                        : 'border-slate-300 dark:border-white/10 text-slate-600 dark:text-slate-300 hover:border-indigo-400'
                    }`}
                  >
                    <ArrowLeftRight className="h-3 w-3" />
                    {connectingPeer ? '...' : dualMode ? 'Dual On' : '2-User'}
                  </button>
                )}
                {fullRoomLink && activeProblemId && (
                  <Link
                    to={`/problems/${activeProblemId}/discuss`}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-white/10 hover:text-indigo-400"
                  >
                    <Maximize2 className="h-3.5 w-3.5" />
                  </Link>
                )}
              </div>
            </div>

            <div className="flex items-center justify-between text-xs">
              <div className="flex items-center gap-1.5 overflow-hidden">
                {onlineUsers.slice(0, 5).map((u) => (
                  <Link key={u.id} to={`/profile/${u.username}`} title={u.username}>
                    <Avatar username={u.username} avatarUrl={u.avatarUrl} size="xs" online />
                  </Link>
                ))}
                {onlineUsers.length === 0 && (
                  <span className="inline-flex items-center gap-1 text-slate-400">
                    <Users className="h-3.5 w-3.5" /> Room ready
                  </span>
                )}
              </div>
              <span className="inline-flex items-center gap-1 font-medium shrink-0">
                {connected ? (
                  <>
                    <Wifi className="h-3 w-3 text-emerald-400" />
                    <span className="text-emerald-400">{Math.max(onlineUsers.length, 1)} Online</span>
                  </>
                ) : (
                  <>
                    <WifiOff className="h-3 w-3 text-amber-400" />
                    <span className="text-amber-400">Connecting</span>
                  </>
                )}
              </span>
            </div>
          </>
        )}
      </div>

      {/* Mode 1: Internet-Connected AI Chatbot */}
      {chatMode === 'ai' ? (
        <>
          <div
            ref={aiListRef}
            className={`overflow-y-auto p-4 space-y-4 ${
              hero ? 'h-[360px] sm:h-[400px]' : compact ? 'h-80' : 'h-[430px]'
            }`}
          >
            {aiMessages.map((m) => (
              <div
                key={m.id}
                className={`flex items-start gap-3 ${m.sender === 'user' ? 'flex-row-reverse' : ''}`}
              >
                {m.sender === 'ai' ? (
                  <div className="h-7 w-7 rounded-full bg-gradient-to-br from-purple-500 to-cyan-500 flex items-center justify-center text-white shrink-0 mt-0.5">
                    <Bot className="h-4 w-4" />
                  </div>
                ) : (
                  <Avatar username={user?.username || 'you'} avatarUrl={user?.avatarUrl} size="xs" />
                )}

                <div className={`max-w-[88%] space-y-2 ${m.sender === 'user' ? 'text-right' : ''}`}>
                  <div className="flex flex-wrap items-center gap-2 text-[11px] text-slate-400">
                    <span className="font-semibold text-slate-700 dark:text-slate-200">
                      {m.sender === 'ai' ? 'Solveon AI' : user?.fullName || user?.username || 'You'}
                    </span>
                    {m.webAnalyzedCount !== undefined && m.webAnalyzedCount > 0 && (
                      <span className="inline-flex items-center gap-1 rounded-full bg-cyan-500/10 border border-cyan-500/25 px-2 py-0.5 text-[10px] text-cyan-400">
                        <Globe className="h-2.5 w-2.5" />
                        Analyzed {m.webAnalyzedCount} internet sources
                      </span>
                    )}
                  </div>

                  <div
                    className={`rounded-2xl px-4 py-3 text-xs sm:text-sm leading-relaxed text-left whitespace-pre-wrap ${
                      m.sender === 'user'
                        ? 'bg-gradient-to-r from-blue-600 to-indigo-600 text-white'
                        : 'bg-slate-100/90 dark:bg-white/[0.04] border border-slate-200 dark:border-white/[0.08] text-slate-800 dark:text-slate-100'
                    }`}
                  >
                    {m.text}
                  </div>

                  {/* Live Internet Source Citations */}
                  {m.sources && m.sources.length > 0 && (
                    <div className="grid sm:grid-cols-2 gap-2 pt-1 text-left">
                      {m.sources.slice(0, 4).map((src, idx) => (
                        <a
                          key={`${src.url}-${idx}`}
                          href={src.url}
                          target="_blank"
                          rel="noreferrer"
                          className="group rounded-xl border border-slate-200 dark:border-white/[0.08] bg-white/70 dark:bg-black/30 p-2.5 hover:border-cyan-500/40 transition-colors"
                        >
                          <div className="flex items-center justify-between gap-1 text-[10px] font-mono text-cyan-500 dark:text-cyan-400">
                            <span>{src.provider}</span>
                            <ExternalLink className="h-2.5 w-2.5 opacity-60 group-hover:opacity-100" />
                          </div>
                          <p className="mt-0.5 text-xs font-medium text-slate-800 dark:text-slate-200 line-clamp-1">
                            {src.title}
                          </p>
                        </a>
                      ))}
                    </div>
                  )}
                </div>
              </div>
            ))}

            {aiSending && (
              <div className="flex items-center gap-2.5 text-xs text-cyan-400">
                <Globe className="h-4 w-4 animate-spin" />
                <span>Searching the internet &amp; synthesizing solution...</span>
              </div>
            )}
          </div>

          <form
            onSubmit={(e) => {
              e.preventDefault();
              sendDirectAiMessage();
            }}
            className="border-t border-slate-200/80 dark:border-white/[0.08] p-3 sm:p-4 space-y-2.5 bg-slate-50/40 dark:bg-white/[0.02]"
          >
            <div className="flex flex-wrap gap-1.5">
              {[
                'How does Spring Boot WebClient timeout work?',
                'What is SaaS LTV to CAC ratio formula?',
                'Explain PostgreSQL pgvector HNSW index',
              ].map((suggestion) => (
                <button
                  key={suggestion}
                  type="button"
                  onClick={() => sendDirectAiMessage(suggestion)}
                  className="rounded-full border border-slate-300 dark:border-white/10 bg-white/60 dark:bg-white/[0.04] px-2.5 py-1 text-[11px] font-medium text-slate-600 dark:text-slate-300 hover:border-indigo-400 hover:text-indigo-400 transition-colors"
                >
                  {suggestion}
                </button>
              ))}
            </div>
            <div className="flex items-center gap-2">
              <input
                type="text"
                value={aiInput}
                onChange={(e) => setAiInput(e.target.value)}
                placeholder="Ask any question — Solveon AI analyzes the web & solves it..."
                className="flex-1 rounded-xl border border-slate-300 dark:border-white/10 bg-white dark:bg-black/40 px-4 py-2.5 text-sm focus:border-indigo-500 focus:outline-none"
              />
              <Button type="submit" disabled={!aiInput.trim() || aiSending} icon={<Send className="h-4 w-4" />}>
                Ask AI
              </Button>
            </div>
          </form>
        </>
      ) : !activeProblemId ? (
        <div className="p-6 text-center text-xs text-slate-400">
          Select or publish a problem to open a live discussion room.
        </div>
      ) : (
        <>
          <div
            ref={listRef}
            className={`overflow-y-auto p-3.5 space-y-2.5 ${compact ? 'h-72 sm:h-80' : 'h-[420px]'}`}
          >
            {messages.length === 0 ? (
              <div className="h-full flex items-center justify-center text-center text-xs text-slate-400 px-4">
                No messages yet. Send a message or click an @solveon chip below!
              </div>
            ) : (
              messages.map((m, idx) => {
                if (m.messageType === 'JOIN' || m.messageType === 'LEAVE' || m.messageType === 'SYSTEM') {
                  return (
                    <div key={`${m.createdAt}-${idx}`} className="text-center">
                      <span className="inline-block rounded-full bg-white/[0.05] px-2.5 py-0.5 text-[10px] text-slate-400">
                        {m.content}
                      </span>
                    </div>
                  );
                }

                if (m.messageType === 'AI_RESPONSE') {
                  return (
                    <div key={m.id || `${m.createdAt}-${idx}`} className="flex items-start gap-2">
                      <div className="h-6 w-6 rounded-full bg-gradient-to-br from-purple-500 to-cyan-500 flex items-center justify-center text-white shrink-0">
                        <Bot className="h-3.5 w-3.5" />
                      </div>
                      <div className="max-w-[85%] space-y-0.5">
                        <div className="flex items-center gap-1.5 text-[10px] text-purple-400 font-semibold">
                          <span>@solveon AI Co-Pilot</span>
                        </div>
                        <div className="rounded-xl px-3 py-2 text-xs leading-relaxed bg-purple-500/10 border border-purple-500/30 text-slate-800 dark:text-purple-100 whitespace-pre-wrap">
                          {m.content}
                        </div>
                      </div>
                    </div>
                  );
                }

                const isSelf = m.senderId === user?.id;
                return (
                  <div
                    key={m.id || `${m.createdAt}-${idx}`}
                    className={`flex items-start gap-2 ${isSelf ? 'flex-row-reverse' : ''}`}
                  >
                    <Avatar username={m.senderUsername} avatarUrl={m.senderAvatarUrl} size="xs" />
                    <div className={`max-w-[82%] space-y-0.5 ${isSelf ? 'text-right' : ''}`}>
                      <div className="flex items-center gap-1.5 text-[10px] text-slate-400">
                        <span className="font-semibold text-slate-700 dark:text-slate-200">
                          {m.senderUsername}
                        </span>
                        <span>
                          {new Date(m.createdAt).toLocaleTimeString([], {
                            hour: '2-digit',
                            minute: '2-digit',
                          })}
                        </span>
                      </div>
                      <div
                        className={`rounded-xl px-3 py-2 text-xs leading-relaxed text-left whitespace-pre-wrap ${
                          isSelf
                            ? 'bg-gradient-to-r from-blue-600 to-indigo-600 text-white'
                            : 'bg-slate-100 dark:bg-white/[0.05] text-slate-800 dark:text-slate-100 border border-slate-200/70 dark:border-white/[0.08]'
                        }`}
                      >
                        {m.content}
                      </div>
                    </div>
                  </div>
                );
              })
            )}
          </div>

          {typingUsers.length > 0 && (
            <div className="px-4 py-1 text-[11px] text-indigo-400 italic border-t border-white/[0.06]">
              {typingUsers.join(', ')} typing...
            </div>
          )}

          <form
            onSubmit={handleSendPrimary}
            className="border-t border-slate-200/80 dark:border-white/[0.08] p-3 space-y-2 bg-slate-50/40 dark:bg-white/[0.02]"
          >
            <div className="flex flex-wrap items-center gap-1.5">
              {[
                { label: '@solveon summarize', text: '@solveon summarize the discussion' },
                { label: '@solveon action plan', text: '@solveon suggest an action plan' },
                { label: '@solveon fact-check', text: '@solveon fact-check the proposed approach' },
              ].map((chip) => (
                <button
                  key={chip.label}
                  type="button"
                  onClick={() => {
                    if (clientRef.current?.connected && activeProblemId) {
                      clientRef.current.publish({
                        destination: `/app/problems/${activeProblemId}/chat`,
                        body: JSON.stringify({ content: chip.text }),
                      });
                    }
                  }}
                  className="inline-flex items-center gap-1 rounded-full border border-purple-500/30 bg-purple-500/10 px-2.5 py-0.5 text-[10px] font-semibold text-purple-600 dark:text-purple-300 hover:bg-purple-500/20"
                >
                  <Bot className="h-3 w-3" />
                  {chip.label}
                </button>
              ))}
            </div>
            <div className="flex items-center gap-2">
              <input
                type="text"
                value={draft}
                onChange={(e) => handleDraftChange(e.target.value)}
                placeholder={`Message as ${user?.username || 'solver'}...`}
                className="flex-1 rounded-xl border border-slate-300 dark:border-white/10 bg-white dark:bg-black/40 px-3 py-2 text-xs sm:text-sm focus:border-indigo-500 focus:outline-none"
              />
              <Button type="submit" size="sm" disabled={!draft.trim()} aria-label="Send message">
                <Send className="h-3.5 w-3.5" />
              </Button>
            </div>
          </form>

          {dualMode && peerUser && (
            <form
              onSubmit={handleSendPeer}
              className="border-t border-purple-500/25 p-3 bg-purple-500/5 space-y-1.5"
            >
              <div className="flex items-center justify-between text-[11px]">
                <span className="font-semibold text-purple-400">
                  Reply as @{peerUser.username} (Same-Tab Peer)
                </span>
                <span className={peerConnected ? 'text-emerald-400' : 'text-amber-400'}>
                  {peerConnected ? 'Connected' : 'Connecting...'}
                </span>
              </div>
              <div className="flex items-center gap-2">
                <input
                  type="text"
                  value={peerDraft}
                  onChange={(e) => setPeerDraft(e.target.value)}
                  placeholder={`Send reply as ${peerUser.username}...`}
                  className="flex-1 rounded-xl border border-purple-500/30 bg-white dark:bg-black/40 px-3 py-2 text-xs sm:text-sm focus:border-purple-500 focus:outline-none"
                />
                <Button
                  type="submit"
                  size="sm"
                  variant="secondary"
                  disabled={!peerDraft.trim()}
                  aria-label="Send peer message"
                >
                  <Send className="h-3.5 w-3.5" />
                </Button>
              </div>
            </form>
          )}
        </>
      )}
    </Card>
  );
}
