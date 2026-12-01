import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/useAuth';

export function LoginPage() {
  const { t } = useTranslation();
  const { login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = (location.state as { from?: string } | null)?.from || '/';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(email.trim(), password);
      navigate(from, { replace: true });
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
            {t('auth.loginTitle')}
          </h1>
          <p className="text-sm text-[#6B5E54] mt-1">{t('auth.loginSubtitle')}</p>
        </div>

        {error && (
          <div className="rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-800" role="alert">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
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
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
            />
          </label>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-xl bg-[#C2593F] text-white font-semibold py-3 hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
          >
            {submitting ? t('common.loading') : t('auth.signIn')}
          </button>
        </form>

        <p className="text-sm text-center text-[#6B5E54]">
          {t('auth.noAccount')}{' '}
          <Link to="/register" className="text-[#C2593F] font-semibold hover:underline">
            {t('auth.createAccount')}
          </Link>
        </p>
      </div>
    </div>
  );
}
