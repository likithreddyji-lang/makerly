import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Trash2, ShoppingBag } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { ProductDto } from '../types/api';
import { optimizeImageUrl } from '../utils/media';

export function WishlistPage() {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['wishlist'],
    queryFn: async () => (await api.get<ProductDto[]>('/api/wishlist')).data,
  });

  const removeMutation = useMutation({
    mutationFn: (productId: number) => api.delete(`/api/products/${productId}/wishlist`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['wishlist'] }),
  });

  const addCart = useMutation({
    mutationFn: (productId: number) => api.post('/api/cart/items', { productId, quantity: 1 }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['cart'] }),
  });

  if (isLoading) return <LoadingState />;
  if (isError) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  const items = data ?? [];

  return (
    <div className="space-y-5">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('discovery.wishlistTitle')}
      </h1>

      {items.length === 0 ? (
        <EmptyState
          title={t('discovery.wishlistEmpty')}
          action={
            <Link
              to="/explore"
              className="inline-flex items-center px-4 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold"
            >
              {t('nav.search')}
            </Link>
          }
        />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
          {items.map((p) => (
            <div key={p.id} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 flex gap-4">
              <Link to={`/products/${p.id}`} className="h-24 w-24 rounded-xl overflow-hidden bg-[#F1EAE0] shrink-0">
                <img src={optimizeImageUrl(p.media?.[0]?.url, 300)} alt={p.title} className="w-full h-full object-cover" />
              </Link>
              <div className="flex-1 min-w-0 flex flex-col justify-between">
                <div>
                  <Link to={`/products/${p.id}`} className="font-semibold text-sm text-[#1F1A17] hover:text-[#C2593F] line-clamp-1">
                    {p.title}
                  </Link>
                  <p className="text-sm font-bold text-[#1F1A17] mt-0.5">{formatRupees(p.pricePaise)}</p>
                </div>
                <div className="flex items-center gap-2 pt-2">
                  <button
                    type="button"
                    onClick={() => addCart.mutate(p.id)}
                    disabled={p.stock <= 0}
                    className="flex-1 inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-xl bg-[#C2593F] text-white text-xs font-semibold cursor-pointer disabled:opacity-50"
                  >
                    <ShoppingBag className="h-3.5 w-3.5" />
                    {t('feed.addToCart')}
                  </button>
                  <button
                    type="button"
                    onClick={() => removeMutation.mutate(p.id)}
                    aria-label="Remove from wishlist"
                    className="inline-flex items-center justify-center px-3 py-2 rounded-xl border border-[#DFD2C3] text-[#6B5E54] hover:text-red-700 cursor-pointer"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
