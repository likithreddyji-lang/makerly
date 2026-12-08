import { Link, useParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { BadgeCheck, MapPin, Sparkles, Store } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import type { MakerStoryDto } from '../types/api';
import { optimizeImageUrl } from '../utils/media';
import { usePageTitle } from '../utils/usePageTitle';

export function MakerStoryPage() {
  const { sellerId } = useParams<{ sellerId: string }>();
  const id = Number(sellerId);
  const { t } = useTranslation();

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['maker-story', id],
    queryFn: async () => (await api.get<MakerStoryDto>(`/api/sellers/${id}/story`)).data,
    enabled: Number.isFinite(id) && id > 0,
  });

  usePageTitle(data ? data.businessName : 'Maker Story', data?.story ?? undefined);

  if (isLoading) return <LoadingState />;
  if (isError || !data) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;

  return (
    <article className="max-w-3xl mx-auto space-y-6">
      <div className="rounded-2xl border border-[#E7DDD1] bg-white overflow-hidden">
        {data.photoUrl && (
          <div className="aspect-16/9 bg-[#F1EAE0]">
            <img src={optimizeImageUrl(data.photoUrl, 1000)} alt={data.businessName} className="w-full h-full object-cover" />
          </div>
        )}
        <div className="p-6 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <div className="flex items-center gap-2">
                <Store className="h-5 w-5 text-[#C2593F]" />
                <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
                  {data.businessName}
                </h1>
                {data.verified && (
                  <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-[#E9F3EF] text-[#2F5D50] text-xs font-semibold">
                    <BadgeCheck className="h-3.5 w-3.5" />
                    {t('common.verifiedSeller')}
                  </span>
                )}
              </div>
              <p className="inline-flex items-center gap-1.5 text-sm text-[#6B5E54] mt-1">
                <MapPin className="h-4 w-4 text-[#C2593F]" />
                {data.place} • {data.craftType}
              </p>
            </div>

            <Link
              to={`/explore?q=${encodeURIComponent(data.businessName)}`}
              className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#C2593F] text-white text-xs font-semibold hover:bg-[#A1442D]"
            >
              <Sparkles className="h-3.5 w-3.5" />
              Browse crafts
            </Link>
          </div>

          {!data.story && !data.howMade ? (
            <EmptyState title="This maker has not published a detailed story yet." />
          ) : (
            <div className="space-y-5 pt-2">
              {data.story && (
                <section className="space-y-1.5">
                  <h2 className="text-base font-bold text-[#1F1A17]">{t('seller.storyText')}</h2>
                  <p className="text-sm text-[#3F3630] leading-relaxed whitespace-pre-line">{data.story}</p>
                </section>
              )}
              {data.howMade && (
                <section className="rounded-xl bg-[#FAF7F2] border border-[#E7DDD1] p-4 space-y-1.5">
                  <h2 className="text-base font-bold text-[#1F1A17]">{t('seller.howMade')}</h2>
                  <p className="text-sm text-[#3F3630] leading-relaxed whitespace-pre-line">{data.howMade}</p>
                </section>
              )}
            </div>
          )}
        </div>
      </div>
    </article>
  );
}
