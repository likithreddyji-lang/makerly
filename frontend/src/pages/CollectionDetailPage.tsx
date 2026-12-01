import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { BadgeCheck, Sparkles } from 'lucide-react';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { CollectionDto } from '../types/api';
import { optimizeImageUrl } from '../utils/media';

export function CollectionDetailPage() {
  const { slug } = useParams<{ slug: string }>();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['collection', slug],
    queryFn: async () => (await api.get<CollectionDto>(`/api/collections/${slug}`)).data,
    enabled: !!slug,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !data) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <div className="space-y-6">
      <div className="rounded-2xl bg-linear-to-r from-[#C2593F] to-[#9E3F29] text-white p-6 space-y-2">
        <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-white/20 text-xs font-semibold">
          <Sparkles className="h-3.5 w-3.5" />
          Festival Collection
        </span>
        <h1 className="text-2xl sm:text-3xl font-bold" style={{ fontFamily: 'var(--font-display)' }}>
          {data.name}
        </h1>
        {data.description && <p className="text-sm text-white/90">{data.description}</p>}
      </div>

      {data.products.length === 0 ? (
        <EmptyState title="No live crafts in this collection yet." />
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
          {data.products.map((p) => (
            <Link
              key={p.id}
              to={`/products/${p.id}`}
              className="rounded-2xl bg-white border border-[#E7DDD1] overflow-hidden hover:shadow-sm transition-shadow"
            >
              <div className="aspect-4/3 bg-[#F1EAE0]">
                <img src={optimizeImageUrl(p.media?.[0]?.url)} alt={p.title} className="w-full h-full object-cover" />
              </div>
              <div className="p-4 space-y-1">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="font-semibold text-base text-[#1F1A17] line-clamp-1">{p.title}</h2>
                  <span className="font-bold text-base text-[#1F1A17]">{formatRupees(p.pricePaise)}</span>
                </div>
                <div className="flex items-center gap-1 text-xs text-[#6B5E54]">
                  <span>{p.sellerName}</span>
                  {p.sellerVerified && <BadgeCheck className="h-3.5 w-3.5 text-[#2F5D50]" />}
                </div>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
