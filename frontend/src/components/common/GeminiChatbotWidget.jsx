import React, { useState, useEffect, useRef } from 'react';
import {
  MessageSquare,
  X,
  Send,
  Trash2,
  Bot,
  User,
  Sparkles,
  AlertCircle,
  ShieldCheck,
} from 'lucide-react';
import axiosClient from '../../api/axiosClient';
import { useAuth } from '../../context/AuthContext';

const STARTER_PROMPTS = [
  'What equipment is available in my lab?',
  'What is my pending booking status?',
  'Where are my department laboratories located?',
  'Are there any scheduled maintenance tasks?',
];

const buildWelcomeMessage = (userName) => ({
  id: 'welcome',
  role: 'model',
  text: `Hello ${userName || 'there'}! I am the SmartLab AI Assistant powered by Google Gemini 1.5 Flash with live database context. Ask me about equipment availability, lab locations, booking status, or maintenance schedules.`,
  source: 'SmartLab RAG Assistant',
  inScope: true,
  timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
});

export default function GeminiChatbotWidget() {
  const { user, isAuthenticated } = useAuth();
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(null);
  const [lastFailedPrompt, setLastFailedPrompt] = useState(null);

  const storageKey = user?.userId ? `smartlab_chat_${user.userId}` : 'smartlab_chat_guest';
  const [messages, setMessages] = useState(() => {
    try {
      const saved = sessionStorage.getItem(storageKey);
      if (saved) {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed) && parsed.length > 0) return parsed;
      }
    } catch {
      // Fallback to welcome message
    }
    return [buildWelcomeMessage(user?.name)];
  });

  const endOfMessagesRef = useRef(null);

  useEffect(() => {
    try {
      sessionStorage.setItem(storageKey, JSON.stringify(messages));
    } catch {
      // Ignore storage quota errors
    }
    if (open) {
      endOfMessagesRef.current?.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, open, storageKey]);

  if (!isAuthenticated) {
    return null;
  }

  const sendMessage = async (textOverride) => {
    const query = (textOverride ?? input).trim();
    if (!query || loading) return;

    setError(null);
    setLastFailedPrompt(null);
    if (!textOverride) setInput('');

    const userMsg = {
      id: `u-${Date.now()}`,
      role: 'user',
      text: query,
      timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
    };

    const historyPayload = messages
      .filter((m) => m.id !== 'welcome')
      .slice(-8)
      .map((m) => ({ role: m.role, text: m.text }));

    setMessages((prev) => [...prev, userMsg]);
    setLoading(true);

    try {
      const { data } = await axiosClient.post('/api/business/ai/chat', {
        message: query,
        model: 'gemini-1.5-flash',
        history: historyPayload,
      });

      const aiMsg = {
        id: `a-${Date.now()}`,
        role: 'model',
        text: data.response,
        source: data.source || 'Google Gemini AI (SmartLab RAG)',
        model: data.model || 'gemini-1.5-flash',
        inScope: data.inScope !== false,
        timestamp: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      };
      setMessages((prev) => [...prev, aiMsg]);
    } catch (err) {
      const msg =
        err?.response?.data?.message ||
        'Unable to reach SmartLab AI service. Please verify the API Gateway is running.';
      setError(msg);
      setLastFailedPrompt(query);
    } finally {
      setLoading(false);
    }
  };

  const handleClear = () => {
    const reset = [buildWelcomeMessage(user?.name)];
    setMessages(reset);
    setError(null);
    setLastFailedPrompt(null);
    sessionStorage.removeItem(storageKey);
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    sendMessage();
  };

  return (
    <div className="fixed bottom-5 right-5 z-50 flex flex-col items-end">
      {open && (
        <div
          role="dialog"
          aria-label="SmartLab AI Assistant"
          className="mb-3 flex h-[540px] max-h-[80vh] w-[calc(100vw-2rem)] flex-col overflow-hidden rounded-2xl border border-slate-700/80 bg-slate-900/95 shadow-2xl backdrop-blur-xl sm:w-[400px]"
        >
          {/* Header */}
          <div className="flex items-center justify-between border-b border-slate-800 bg-gradient-to-r from-slate-900 via-slate-900 to-orange-950/40 px-4 py-3">
            <div className="flex items-center gap-2.5">
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-orange-500/20 text-orange-400 ring-1 ring-orange-500/40">
                <Sparkles className="h-5 w-5" />
              </div>
              <div>
                <h3 className="text-sm font-semibold text-white">SmartLab AI Assistant</h3>
                <p className="flex items-center gap-1 text-[11px] text-slate-400">
                  <ShieldCheck className="h-3 w-3 text-emerald-400" />
                  Gemini 1.5 Flash • {user?.departmentCode || 'GLOBAL'} Scope
                </p>
              </div>
            </div>
            <div className="flex items-center gap-1">
              <button
                type="button"
                onClick={handleClear}
                title="Clear conversation"
                className="rounded-lg p-1.5 text-slate-400 transition hover:bg-slate-800 hover:text-slate-100"
              >
                <Trash2 className="h-4 w-4" />
              </button>
              <button
                type="button"
                onClick={() => setOpen(false)}
                title="Close chat"
                className="rounded-lg p-1.5 text-slate-400 transition hover:bg-slate-800 hover:text-slate-100"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </div>

          {/* Messages */}
          <div className="flex-1 space-y-3 overflow-y-auto px-4 py-3">
            {messages.map((msg) => {
              const isUser = msg.role === 'user';
              return (
                <div key={msg.id} className={`flex gap-2.5 ${isUser ? 'justify-end' : 'justify-start'}`}>
                  {!isUser && (
                    <div className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-slate-800 text-orange-400">
                      <Bot className="h-4 w-4" />
                    </div>
                  )}
                  <div
                    className={`max-w-[82%] rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed ${
                      isUser
                        ? 'rounded-br-sm bg-orange-500 text-white'
                        : msg.inScope === false
                        ? 'rounded-bl-sm border border-amber-500/30 bg-amber-950/30 text-amber-100'
                        : 'rounded-bl-sm border border-slate-800 bg-slate-800/80 text-slate-100'
                    }`}
                  >
                    <p className="whitespace-pre-wrap">{msg.text}</p>
                    <div className="mt-1.5 flex items-center justify-between gap-2 text-[10px] opacity-70">
                      <span>{!isUser ? msg.source : 'You'}</span>
                      <span>{msg.timestamp}</span>
                    </div>
                  </div>
                  {isUser && (
                    <div className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-orange-500/20 text-orange-300">
                      <User className="h-4 w-4" />
                    </div>
                  )}
                </div>
              );
            })}

            {loading && (
              <div className="flex items-center gap-2.5">
                <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-slate-800 text-orange-400">
                  <Bot className="h-4 w-4" />
                </div>
                <div className="flex items-center gap-1.5 rounded-2xl rounded-bl-sm border border-slate-800 bg-slate-800/80 px-4 py-3">
                  <span className="h-2 w-2 animate-bounce rounded-full bg-orange-400 [animation-delay:-0.3s]" />
                  <span className="h-2 w-2 animate-bounce rounded-full bg-orange-400 [animation-delay:-0.15s]" />
                  <span className="h-2 w-2 animate-bounce rounded-full bg-orange-400" />
                </div>
              </div>
            )}

            {error && (
              <div className="flex items-start justify-between gap-2 rounded-xl border border-rose-500/40 bg-rose-950/40 p-2.5 text-xs text-rose-200">
                <div className="flex items-start gap-2">
                  <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
                  <span>{error}</span>
                </div>
                {lastFailedPrompt && (
                  <button
                    type="button"
                    onClick={() => sendMessage(lastFailedPrompt)}
                    className="shrink-0 rounded bg-rose-500/20 px-2 py-0.5 text-[11px] font-medium hover:bg-rose-500/30"
                  >
                    Retry
                  </button>
                )}
              </div>
            )}

            <div ref={endOfMessagesRef} />
          </div>

          {/* Quick prompts when conversation is fresh */}
          {messages.length <= 1 && !loading && (
            <div className="flex flex-wrap gap-1.5 border-t border-slate-800/70 px-3 py-2">
              {STARTER_PROMPTS.map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => sendMessage(q)}
                  className="rounded-full border border-slate-700 bg-slate-800/70 px-2.5 py-1 text-[11px] text-slate-300 transition hover:border-orange-500/50 hover:text-orange-300"
                >
                  {q}
                </button>
              ))}
            </div>
          )}

          {/* Input */}
          <form onSubmit={handleSubmit} className="flex items-center gap-2 border-t border-slate-800 bg-slate-900 px-3 py-2.5">
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about lab equipment, bookings, faults..."
              maxLength={1000}
              disabled={loading}
              className="flex-1 rounded-xl border border-slate-700 bg-slate-800/90 px-3 py-2 text-xs text-slate-100 placeholder-slate-400 focus:border-orange-500 focus:outline-none disabled:opacity-60"
            />
            <button
              type="submit"
              disabled={loading || !input.trim()}
              className="flex h-9 w-9 items-center justify-center rounded-xl bg-orange-500 text-white transition hover:bg-orange-600 disabled:cursor-not-allowed disabled:opacity-50"
              aria-label="Send message"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </div>
      )}

      {/* Floating Toggle Button */}
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-label="Toggle SmartLab AI Assistant"
        className="flex h-14 w-14 items-center justify-center rounded-full bg-gradient-to-br from-orange-500 to-amber-600 text-white shadow-lg shadow-orange-500/30 transition hover:scale-105 focus:outline-none focus:ring-2 focus:ring-orange-400"
      >
        {open ? <X className="h-6 w-6" /> : <MessageSquare className="h-6 w-6" />}
      </button>
    </div>
  );
}
