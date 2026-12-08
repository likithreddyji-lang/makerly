import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { FileText, Gift } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { OrderDto } from '../types/api';

export function MyOrdersPage() {
  const { t } = useTranslation();

  const { data: orders, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['orders'],
    queryFn: async () => (await api.get<OrderDto[]>('/api/orders')).data,
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <div className="max-w-3xl mx-auto space-y-5">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('buying.myOrdersTitle')}
      </h1>

      {!orders || orders.length === 0 ? (
        <EmptyState
          title={t('buying.noOrders')}
          action={
            <Link to="/" className="inline-flex items-center px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold">
              {t('nav.feed')}
            </Link>
          }
        />
      ) : (
        <div className="space-y-4">
          {orders.map((order) => (
            <div key={order.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-[#F1EAE0] pb-3">
                <div>
                  <span className="font-bold text-sm text-[#1F1A17]">{order.orderNumber}</span>
                  <p className="text-xs text-[#6B5E54]">{new Date(order.createdAt).toLocaleString()}</p>
                </div>
                <div className="flex items-center gap-2">
                  {order.isGift && (
                    <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-[#FFF2ED] text-[#C2593F] text-xs font-semibold">
                      <Gift className="h-3 w-3" /> Gift
                    </span>
                  )}
                  <span className="px-2.5 py-1 rounded-full bg-[#E9F3EF] text-[#2F5D50] text-xs font-bold">
                    {order.status}
                  </span>
                </div>
              </div>

              <div className="space-y-1.5 text-sm">
                {order.items.map((oi) => (
                  <div key={oi.id} className="flex justify-between">
                    <Link to={`/products/${oi.productId}`} className="hover:text-[#C2593F]">
                      {oi.productTitle} × {oi.quantity}
                    </Link>
                    <span className="font-medium">{formatRupees(oi.lineTotalPaise)}</span>
                  </div>
                ))}
              </div>

              <div className="flex items-center justify-between border-t border-[#F1EAE0] pt-3">
                <span className="font-bold text-sm">
                  {t('buying.total')}: {formatRupees(order.totalPaise)}
                </span>
                <Link
                  to={`/orders/${order.id}/packing-slip`}
                  className="tap-sm inline-flex items-center gap-1 text-xs font-semibold text-[#C2593F] hover:underline"
                >
                  <FileText className="h-3.5 w-3.5" />
                  {t('buying.viewPackingSlip')}
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
