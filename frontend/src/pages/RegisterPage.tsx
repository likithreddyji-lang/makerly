import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/useAuth';

export function RegisterPage() {
  const { t } = useTranslation();
  const { register } = useAuth();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [phone, setPhone] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await register({
        fullName: fullName.trim(),
        email: email.trim(),
        password,
        phone: phone.trim() || undefined,
      });
      navigate('/', { replace: true });
    } catch (err) {
      setError(getApiErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="max-w-md mx-auto py-6">
      <div className="rounded-2xl bg-white border border-[#E7DDD1] p-6 shadow-xs space-y-5">
        <div>
          <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('auth.registerTitle')}
          </h1>
          <p className="text-sm text-[#6B5E54] mt-1">{t('auth.registerSubtitle')}</p>
        </div>

        {error && (
          <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800" role="alert">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <label className="block space-y-1.5">
            <span className="text-sm font-medium text-[#1F1A17]">{t('auth.fullName')}</span>
            <input
              type="text"
              required
              minLength={2}
              value={fullName}
              onChange={(e) => setFullName(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
          </label>

          <label className="block space-y-1.5">
            <span className="text-sm font-medium text-[#1F1A17]">{t('auth.email')}</span>
            <input
              type="email"
              required
              autoComplete="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
          </label>

          <label className="block space-y-1.5">
            <span className="text-sm font-medium text-[#1F1A17]">{t('auth.password')}</span>
            <input
              type="password"
              required
              minLength={8}
              autoComplete="new-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
            <span className="text-xs text-[#6B5E54]">{t('auth.passwordHint')}</span>
          </label>

          <label className="block space-y-1.5">
            <span className="text-sm font-medium text-[#1F1A17]">{t('auth.phone')}</span>
            <input
              type="tel"
              value={phone}
              onChange={(e) => setPhone(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
          </label>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-xl bg-[#C2593F] text-white font-semibold py-3 hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
          >
            {submitting ? t('common.loading') : t('auth.createAccount')}
          </button>
        </form>

        <p className="text-sm text-center text-[#6B5E54]">
          {t('auth.hasAccount')}{' '}
          <Link to="/login" className="text-[#C2593F] font-semibold hover:underline">
            {t('auth.signIn')}
          </Link>
        </p>
      </div>
    </div>
  );
}
