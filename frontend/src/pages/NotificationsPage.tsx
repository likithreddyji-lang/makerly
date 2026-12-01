import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BellCheck } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { NotificationListResponse } from '../types/api';

export function NotificationsPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => (await api.get<NotificationListResponse>('/api/notifications')).data,
  });

  const markOne = useMutation({
    mutationFn: (id: number) => api.patch(`/api/notifications/${id}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  const markAll = useMutation({
    mutationFn: () => api.post('/api/notifications/read-all'),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  const items = data?.items ?? [];

  return (
    <div className="max-w-2xl mx-auto space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-2xl font-bold" style={{ fontFamily: 'var(--font-display)' }}>
          {t('nav.notifications')}
        </h1>
        {data && data.unreadCount > 0 && (
          <button
            type="button"
            onClick={() => markAll.mutate()}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-[#DFD2C3] bg-white text-xs font-semibold hover:bg-[#F1EAE0] cursor-pointer"
          >
            <BellCheck className="h-4 w-4 text-[#2F5D50]" />
            Mark all read
          </button>
        )}
      </div>

      {items.length === 0 ? (
        <EmptyState title={t('common.empty')} />
      ) : (
        <div className="space-y-3">
          {items.map((n) => (
            <div
              key={n.id}
              className={`rounded-2xl border p-4 transition-colors ${
                n.read ? 'bg-white border-[#E7DDD1]' : 'bg-[#FFF7F3] border-[#E7B5A6]'
              }`}
            >
              <div className="flex items-start justify-between gap-3">
                <div>
                  <h2 className="font-semibold text-sm text-[#1F1A17]">{n.title}</h2>
                  <p className="text-sm text-[#5A4E45] mt-1">{n.message}</p>
                  <p className="text-xs text-[#8D7F73] mt-2">{new Date(n.createdAt).toLocaleString()}</p>
                </div>
                {!n.read && (
                  <button
                    type="button"
                    onClick={() => markOne.mutate(n.id)}
                    className="tap-sm px-3 py-1.5 rounded-lg bg-[#C2593F] text-white text-xs font-semibold cursor-pointer"
                  >
                    Read
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
