import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Minus, Plus, RotateCcw, Trash2 } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { CartDto } from '../types/api';
import { optimizeImageUrl } from '../utils/media';

export function CartPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const { data: cart, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['cart'],
    queryFn: async () => (await api.get<CartDto>('/api/cart')).data,
  });

  const updateQty = useMutation({
    mutationFn: ({ productId, quantity }: { productId: number; quantity: number }) =>
      api.put<CartDto>(`/api/cart/items/${productId}`, null, { params: { quantity } }),
    onSuccess: (res) => queryClient.setQueryData(['cart'], res.data),
  });

  const removeItem = useMutation({
    mutationFn: (productId: number) => api.delete<CartDto>(`/api/cart/items/${productId}`),
    onSuccess: (res) => queryClient.setQueryData(['cart'], res.data),
  });

  if (isLoading) return <LoadingState />;
  if (isError || !cart) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <div className="max-w-3xl mx-auto space-y-6">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('buying.cartTitle')}
      </h1>

      {cart.items.length === 0 ? (
        <EmptyState
          title={t('buying.cartEmpty')}
          action={
            <Link
              to="/"
              className="inline-flex items-center px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold"
            >
              {t('nav.feed')}
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="md:col-span-2 space-y-3">
            {updateQty.isError && (
              <div className="rounded-xl bg-red-50 border border-red-200 p-3 text-xs text-red-800">
                {getApiErrorMessage(updateQty.error)}
              </div>
            )}
            {cart.items.map((item) => (
              <div key={item.productId} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 flex gap-4">
                <Link to={`/products/${item.productId}`} className="h-24 w-24 rounded-xl overflow-hidden bg-[#F1EAE0] shrink-0">
                  <img src={optimizeImageUrl(item.imageUrl, 300)} alt={item.title} className="w-full h-full object-cover" />
                </Link>
                <div className="flex-1 min-w-0 space-y-1.5">
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <Link to={`/products/${item.productId}`} className="font-semibold text-sm text-[#1F1A17] hover:text-[#C2593F]">
                        {item.title}
                      </Link>
                      <p className="text-xs text-[#6B5E54]">{item.sellerName}</p>
                    </div>
                    <p className="font-bold text-sm text-[#1F1A17]">{formatRupees(item.lineTotalPaise)}</p>
                  </div>

                  <p className="inline-flex items-center gap-1 text-[11px] text-[#2F5D50]">
                    <RotateCcw className="h-3 w-3" />
                    {item.returnable
                      ? t('discovery.returnableYes', { days: item.returnWindowDays })
                      : t('discovery.returnableNo')}
                  </p>

                  <div className="flex items-center justify-between pt-1">
                    <div className="inline-flex items-center rounded-xl border border-[#DFD2C3] bg-[#FAF7F2]">
                      <button
                        type="button"
                        onClick={() => updateQty.mutate({ productId: item.productId, quantity: item.quantity - 1 })}
                        aria-label="Decrease quantity"
                        className="tap-sm px-2.5 py-1 text-[#1F1A17] cursor-pointer"
                      >
                        <Minus className="h-3.5 w-3.5" />
                      </button>
                      <span className="px-3 text-sm font-semibold">{item.quantity}</span>
                      <button
                        type="button"
                        onClick={() => updateQty.mutate({ productId: item.productId, quantity: item.quantity + 1 })}
                        disabled={item.quantity >= item.availableStock}
                        aria-label="Increase quantity"
                        className="tap-sm px-2.5 py-1 text-[#1F1A17] disabled:opacity-40 cursor-pointer"
                      >
                        <Plus className="h-3.5 w-3.5" />
                      </button>
                    </div>

                    <button
                      type="button"
                      onClick={() => removeItem.mutate(item.productId)}
                      aria-label="Remove item"
                      className="tap-sm p-2 text-[#6B5E54] hover:text-red-700 cursor-pointer"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>

          <aside className="rounded-2xl border border-[#E7DDD1] bg-white p-5 h-fit space-y-4">
            <div className="space-y-2 text-sm">
              <div className="flex justify-between text-[#5A4E45]">
                <span>{t('buying.subtotal')}</span>
                <span>{formatRupees(cart.subtotalPaise)}</span>
              </div>
              <div className="flex justify-between text-[#5A4E45]">
                <span>{t('buying.shipping')}</span>
                <span>{cart.shippingPaise === 0 ? t('buying.free') : formatRupees(cart.shippingPaise)}</span>
              </div>
              <p className="text-[11px] text-[#2F5D50]">{t('common.freeShippingNote')}</p>
              <div className="border-t border-[#E7DDD1] pt-2 flex justify-between font-bold text-base text-[#1F1A17]">
                <span>{t('buying.total')}</span>
                <span>{formatRupees(cart.totalPaise)}</span>
              </div>
            </div>

            <Link
              to="/checkout"
              className="w-full inline-flex items-center justify-center px-5 py-3 rounded-xl bg-[#C2593F] text-white font-semibold text-sm hover:bg-[#A1442D]"
            >
              {t('buying.proceedCheckout')}
            </Link>
          </aside>
        </div>
      )}
    </div>
  );
}
