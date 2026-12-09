import { useState, type FormEvent } from 'react';
import { Lock, User as UserIcon } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/useAuth';
import { usePageTitle } from '../utils/usePageTitle';

export function AccountPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  usePageTitle(t('account.title'));

  const [currentPassword, setCurrentPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSuccess(null);

    if (newPassword.length < 8) {
      setError(t('account.passwordTooShort'));
      return;
    }
    if (newPassword !== confirmPassword) {
      setError(t('account.passwordMismatch'));
      return;
    }

    setSubmitting(true);
    try {
      await api.post('/api/auth/change-password', {
        currentPassword,
        newPassword,
      });
      setSuccess(t('account.passwordChanged'));
      setCurrentPassword('');
      setNewPassword('');
      setConfirmPassword('');
    } catch (err) {
      setError(getApiErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="max-w-lg mx-auto py-4 space-y-5">
      <div>
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('account.title')}
        </h1>
        <p className="text-sm text-[#6B5E54] mt-1">{t('account.subtitle')}</p>
      </div>

      {user && (
        <div className="rounded-2xl border border-[#E7DDD1] bg-white p-5 flex items-center gap-3">
          <div className="h-11 w-11 rounded-full bg-[#F1EAE0] text-[#C2593F] flex items-center justify-center shrink-0">
            <UserIcon className="h-5 w-5" />
          </div>
          <div className="min-w-0">
            <p className="text-sm font-semibold text-[#1F1A17] truncate">{user.fullName}</p>
            <p className="text-xs text-[#6B5E54] truncate">{user.email}</p>
            <span className="inline-block mt-1 px-2 py-0.5 rounded-full bg-[#F5EFE6] text-[11px] font-medium text-[#5A4E45]">
              {t('account.roleLabel')}: {user.role}
            </span>
          </div>
        </div>
      )}

      <form onSubmit={handleSubmit} className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-4">
        <div className="flex items-center gap-2">
          <Lock className="h-4 w-4 text-[#C2593F]" />
          <h2 className="text-base font-semibold text-[#1F1A17]">{t('account.changePasswordTitle')}</h2>
        </div>

        {error && (
          <div role="alert" className="rounded-xl bg-[#FDF2F2] border border-[#F5C2C0] px-4 py-3 text-sm text-[#B42318]">
            {error}
          </div>
        )}
        {success && (
          <div role="status" className="rounded-xl bg-[#EEF6F2] border border-[#B9DEC8] px-4 py-3 text-sm text-[#2F5D50]">
            {success}
          </div>
        )}

        <div>
          <label htmlFor="current-password" className="block text-sm font-medium text-[#3F3630] mb-1.5">
            {t('account.currentPassword')}
          </label>
          <input
            id="current-password"
            type="password"
            required
            autoComplete="current-password"
            value={currentPassword}
            onChange={(e) => setCurrentPassword(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
          />
        </div>

        <div>
          <label htmlFor="new-password" className="block text-sm font-medium text-[#3F3630] mb-1.5">
            {t('account.newPassword')}
          </label>
          <input
            id="new-password"
            type="password"
            required
            minLength={8}
            autoComplete="new-password"
            value={newPassword}
            onChange={(e) => setNewPassword(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
          />
          <p className="mt-1 text-xs text-[#6B5E54]">{t('auth.passwordHint')}</p>
        </div>

        <div>
          <label htmlFor="confirm-password" className="block text-sm font-medium text-[#3F3630] mb-1.5">
            {t('account.confirmPassword')}
          </label>
          <input
            id="confirm-password"
            type="password"
            required
            minLength={8}
            autoComplete="new-password"
            value={confirmPassword}
            onChange={(e) => setConfirmPassword(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3.5 py-2.5 text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
          />
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="w-full py-3 rounded-xl bg-[#C2593F] text-white font-semibold text-sm hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
        >
          {submitting ? t('common.loading') : t('account.updatePassword')}
        </button>
      </form>
    </div>
  );
}
