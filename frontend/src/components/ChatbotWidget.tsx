import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import axios from 'axios';
import { MessageCircle, Send, Sparkles, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import type { ChatResponse } from '../types/api';
import { SafeChatMarkdown } from './SafeChatMarkdown';

interface ChatMessage {
  id: string;
  sender: 'user' | 'bot';
  text: string;
}

export function ChatbotWidget() {
  const { t } = useTranslation();
  const [open, setOpen] = useState(false);
  const [input, setInput] = useState('');
  const [sending, setSending] = useState(false);
  const [sessionId] = useState(() =>
    typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function'
      ? crypto.randomUUID()
      : `mkl-${Date.now()}`,
  );
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const listEndRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (open && typeof listEndRef.current?.scrollIntoView === 'function') {
      listEndRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages, open]);

  async function handleSend(e: FormEvent) {
    e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || sending) return;

    const userMsg: ChatMessage = { id: `u-${Date.now()}`, sender: 'user', text: trimmed };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setSending(true);

    try {
      const res = await api.post<ChatResponse>('/api/chat', {
        question: trimmed,
        sessionId,
      });
      setMessages((prev) => [
        ...prev,
        { id: `b-${Date.now()}`, sender: 'bot', text: res.data.answer },
      ]);
    } catch (err) {
      let botText = getApiErrorMessage(err);
      if (axios.isAxiosError(err)) {
        if (err.response?.status === 429) {
          botText = t('chatbot.rateLimited');
        } else if (err.response?.status === 503) {
          botText = t('chatbot.configMissing');
        }
      }
      setMessages((prev) => [...prev, { id: `e-${Date.now()}`, sender: 'bot', text: botText }]);
    } finally {
      setSending(false);
    }
  }

  return (
    <div className="fixed bottom-20 right-4 md:bottom-6 md:right-6 z-40">
      {open && (
        <section
          aria-label={t('chatbot.title')}
          className="mb-3 w-[calc(100vw-2rem)] sm:w-96 max-h-[70vh] rounded-2xl border border-[#DFD2C3] bg-white shadow-xl flex flex-col overflow-hidden"
        >
          <header className="bg-[#C2593F] text-white px-4 py-3 flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <Sparkles className="h-4 w-4 shrink-0" />
              <div className="min-w-0">
                <h2 className="font-semibold text-sm truncate">{t('chatbot.title')}</h2>
                <p className="text-[11px] text-white/85 truncate">{t('chatbot.subtitle')}</p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setOpen(false)}
              aria-label={t('common.close')}
              className="tap-sm p-1.5 rounded-lg hover:bg-white/15 cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          </header>

          <div className="flex-1 overflow-y-auto p-4 space-y-3 bg-[#FAF7F2]">
            <div className="rounded-2xl rounded-tl-xs bg-white border border-[#E7DDD1] px-3.5 py-2.5 text-xs text-[#3F3630] max-w-[85%]">
              {t('chatbot.greeting')}
            </div>

            {messages.map((m) => (
              <div key={m.id} className={`flex ${m.sender === 'user' ? 'justify-end' : 'justify-start'}`}>
                <div
                  className={`rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed max-w-[85%] ${
                    m.sender === 'user'
                      ? 'bg-[#C2593F] text-white rounded-tr-xs whitespace-pre-line'
                      : 'bg-white border border-[#E7DDD1] text-[#1F1A17] rounded-tl-xs'
                  }`}
                >
                  {m.sender === 'bot' ? <SafeChatMarkdown text={m.text} /> : m.text}
                </div>
              </div>
            ))}

            {sending && (
              <div className="rounded-2xl rounded-tl-xs bg-white border border-[#E7DDD1] px-3.5 py-2 text-xs text-[#6B5E54] w-fit">
                {t('common.loading')}
              </div>
            )}
            <div ref={listEndRef} />
          </div>

          <form onSubmit={handleSend} className="p-2.5 border-t border-[#E7DDD1] bg-white flex gap-2">
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder={t('chatbot.placeholder')}
              aria-label={t('chatbot.placeholder')}
              maxLength={1000}
              className="flex-1 rounded-xl border border-[#DFD2C3] px-3 py-2 text-xs focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
            <button
              type="submit"
              disabled={!input.trim() || sending}
              aria-label={t('chatbot.send')}
              className="inline-flex items-center justify-center px-3.5 py-2 rounded-xl bg-[#C2593F] text-white hover:bg-[#A1442D] disabled:opacity-50 cursor-pointer"
            >
              <Send className="h-4 w-4" />
            </button>
          </form>
        </section>
      )}

      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        aria-label={t('chatbot.title')}
        aria-expanded={open}
        className="ml-auto flex items-center gap-2 px-4 py-3 rounded-full bg-[#2F5D50] text-white shadow-lg hover:bg-[#24493F] cursor-pointer"
      >
        <MessageCircle className="h-5 w-5" />
        <span className="text-xs font-semibold hidden sm:inline">{t('chatbot.title')}</span>
      </button>
    </div>
  );
}
