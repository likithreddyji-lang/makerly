import { AlertTriangle, Inbox, Loader2 } from 'lucide-react';
import { useTranslation } from 'react-i18next';

export function LoadingState({ label }: { label?: string }) {
  const { t } = useTranslation();
  return (
    <div className="flex flex-col items-center justify-center py-12 px-4 text-center" role="status">
      <Loader2 className="h-8 w-8 animate-spin text-[#C2593F] mb-3" />
      <p className="text-sm text-[#6B5E54]">{label ?? t('common.loading')}</p>
    </div>
  );
}

export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description?: string;
  action?: React.ReactNode;
}) {
  return (
    <div className="rounded-2xl border border-[#E7DDD1] bg-white p-8 text-center space-y-3">
      <Inbox className="h-10 w-10 mx-auto text-[#B09F91]" />
      <h2 className="text-lg font-semibold text-[#1F1A17]">{title}</h2>
      {description && <p className="text-sm text-[#6B5E54] max-w-md mx-auto">{description}</p>}
      {action && <div className="pt-2">{action}</div>}
    </div>
  );
}

export function ErrorState({
  message,
  onRetry,
}: {
  message?: string;
  onRetry?: () => void;
}) {
  const { t } = useTranslation();
  return (
    <div className="rounded-2xl border border-red-200 bg-red-50 p-6 text-center space-y-3" role="alert">
      <AlertTriangle className="h-8 w-8 mx-auto text-red-600" />
      <p className="text-sm font-medium text-red-900">{message ?? t('common.errorGeneric')}</p>
      {onRetry && (
        <button
          type="button"
          onClick={onRetry}
          className="inline-flex items-center justify-center px-4 py-2 rounded-xl bg-red-600 text-white text-sm font-semibold hover:bg-red-700 cursor-pointer"
        >
          {t('common.retry')}
        </button>
      )}
    </div>
  );
}
