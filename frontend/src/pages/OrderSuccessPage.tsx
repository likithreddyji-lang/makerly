import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { CheckCircle2, FileText, Gift } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { ErrorState, LoadingState } from '../components/StateViews';
import type { OrderDto, PackingSlipDto } from '../types/api';

export function OrderSuccessPage() {
  const { id } = useParams<{ id: string }>();
  const orderId = Number(id);
  const { t } = useTranslation();

  const { data: order, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['order', orderId],
    queryFn: async () => (await api.get<OrderDto>(`/api/orders/${orderId}`)).data,
    enabled: Number.isFinite(orderId) && orderId > 0,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !order) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <div className="max-w-xl mx-auto py-6">
      <div className="rounded-2xl border border-[#E7DDD1] bg-white p-6 text-center space-y-4">
        <CheckCircle2 className="h-12 w-12 text-[#2F5D50] mx-auto" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('buying.orderSuccessTitle')}
        </h1>
        <p className="text-sm text-[#6B5E54]">{t('buying.orderSuccessBody')}</p>

        <div className="rounded-xl bg-[#FAF7F2] border border-[#E7DDD1] p-4 text-sm space-y-1">
          <p>
            <span className="text-[#6B5E54]">{t('buying.orderNumber')}: </span>
            <span className="font-bold text-[#1F1A17]">{order.orderNumber}</span>
          </p>
          <p>
            <span className="text-[#6B5E54]">{t('buying.total')}: </span>
            <span className="font-bold text-[#1F1A17]">{formatRupees(order.totalPaise)}</span>
          </p>
          {order.isGift && (
            <p className="inline-flex items-center gap-1 text-xs font-semibold text-[#C2593F] pt-1">
              <Gift className="h-3.5 w-3.5" />
              {t('buying.giftPackingNote')}
            </p>
          )}
        </div>

        <div className="flex flex-wrap justify-center gap-3 pt-2">
          <Link
            to={`/orders/${order.id}/packing-slip`}
            className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl border border-[#DFD2C3] text-sm font-semibold hover:bg-[#F1EAE0]"
          >
            <FileText className="h-4 w-4" />
            {t('buying.viewPackingSlip')}
          </Link>
          <Link
            to="/orders"
            className="inline-flex items-center px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D]"
          >
            {t('buying.myOrdersTitle')}
          </Link>
        </div>
      </div>
    </div>
  );
}

export function PackingSlipPage() {
  const { id } = useParams<{ id: string }>();
  const orderId = Number(id);
  const { t } = useTranslation();

  const { data: slip, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['packing-slip', orderId],
    queryFn: async () => (await api.get<PackingSlipDto>(`/api/orders/${orderId}/packing-slip`)).data,
    enabled: Number.isFinite(orderId) && orderId > 0,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !slip) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <div className="max-w-lg mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4">
      <div className="flex items-center justify-between border-b border-[#E7DDD1] pb-3">
        <div>
          <h1 className="text-xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('buying.packingSlipTitle')}
          </h1>
          <p className="text-xs text-[#6B5E54]">{slip.orderNumber}</p>
        </div>
        {slip.isGift && (
          <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#FFF2ED] text-[#C2593F] text-xs font-semibold">
            <Gift className="h-3.5 w-3.5" />
            Gift
          </span>
        )}
      </div>

      <div className="text-sm text-[#3F3630]">
        <p className="font-semibold">{slip.shippingName}</p>
        <p>{slip.shippingAddressLine1}</p>
        {slip.shippingAddressLine2 && <p>{slip.shippingAddressLine2}</p>}
        <p>
          {slip.shippingCity}, {slip.shippingState} — {slip.shippingPincode}
        </p>
      </div>

      {slip.isGift && (
        <div className="rounded-xl bg-[#FFF7F3] border border-[#E7B5A6] p-3 text-sm space-y-1">
          <p className="font-semibold text-[#C2593F]">{t('buying.giftPackingNote')}</p>
          {slip.giftMessage && <p className="italic text-[#3F3630]">“{slip.giftMessage}”</p>}
        </div>
      )}

      <div className="divide-y divide-[#F1EAE0] text-sm">
        {slip.items.map((item, i) => (
          <div key={i} className="py-2 flex justify-between">
            <div>
              <p className="font-medium">{item.productTitle}</p>
              <p className="text-xs text-[#6B5E54]">
                {item.sellerName} × {item.quantity}
              </p>
            </div>
            {item.lineTotalPaise !== null && <span className="font-semibold">{formatRupees(item.lineTotalPaise)}</span>}
          </div>
        ))}
      </div>

      {slip.totalPaise !== null && (
        <div className="border-t border-[#E7DDD1] pt-3 flex justify-between font-bold text-base">
          <span>{t('buying.total')}</span>
          <span>{formatRupees(slip.totalPaise)}</span>
        </div>
      )}
    </div>
  );
}
