import { useQuery } from '@tanstack/react-query';
import { Eye, Heart, IndianRupee, ShoppingBag, Star } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../../api/client';
import { EmptyState, ErrorState, LoadingState } from '../../components/StateViews';
import type { SellerDashboardDto } from '../../types/api';

export function SellerDashboardTab() {
  const { t } = useTranslation();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['seller-dashboard'],
    queryFn: async () => (await api.get<SellerDashboardDto>('/api/seller/dashboard')).data,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !data) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  const stats = [
    { label: t('seller.views'), value: String(data.totalViews), icon: Eye },
    { label: t('seller.likes'), value: String(data.totalLikes), icon: Heart },
    { label: t('seller.orders'), value: String(data.totalOrders), icon: ShoppingBag },
    { label: t('seller.revenue'), value: formatRupees(data.totalRevenuePaise), icon: IndianRupee },
  ];

  return (
    <div className="space-y-6">
      <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
        {stats.map((s) => {
          const Icon = s.icon;
          return (
            <div key={s.label} className="rounded-2xl border border-[#E7DDD1] bg-white p-4 space-y-1">
              <div className="flex items-center justify-between text-xs font-medium text-[#6B5E54]">
                <span>{s.label}</span>
                <Icon className="h-4 w-4 text-[#C2593F]" />
              </div>
              <p className="text-xl font-bold text-[#1F1A17]">{s.value}</p>
            </div>
          );
        })}
      </div>

      {data.products.length === 0 ? (
        <EmptyState title={t('seller.noProducts')} />
      ) : (
        <div className="space-y-3">
          {data.products.map((p) => (
            <div
              key={p.productId}
              className="rounded-2xl border border-[#E7DDD1] bg-white p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
            >
              <div>
                <h3 className="font-semibold text-sm text-[#1F1A17]">{p.title}</h3>
                <div className="flex flex-wrap items-center gap-2 text-xs text-[#6B5E54] mt-1">
                  <span className="px-2 py-0.5 rounded-full bg-[#F1EAE0] font-semibold">{p.status}</span>
                  <span>Stock: {p.stock}</span>
                  <span className="inline-flex items-center gap-0.5">
                    <Star className="h-3 w-3 fill-amber-500 text-amber-500" />
                    {p.averageRating.toFixed(1)}
                  </span>
                </div>
              </div>

              <div className="grid grid-cols-4 gap-3 text-center text-xs">
                <div>
                  <p className="text-[#6B5E54]">{t('seller.views')}</p>
                  <p className="font-bold text-[#1F1A17]">{p.views}</p>
                </div>
                <div>
                  <p className="text-[#6B5E54]">{t('seller.likes')}</p>
                  <p className="font-bold text-[#1F1A17]">{p.likes}</p>
                </div>
                <div>
                  <p className="text-[#6B5E54]">{t('seller.orders')}</p>
                  <p className="font-bold text-[#1F1A17]">{p.orders}</p>
                </div>
                <div>
                  <p className="text-[#6B5E54]">{t('seller.revenue')}</p>
                  <p className="font-bold text-[#2F5D50]">{formatRupees(p.revenuePaise)}</p>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
