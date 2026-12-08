import { useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { Sparkles } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { FeedSkeleton } from '../components/FeedSkeleton';
import { ProductCard } from '../components/ProductCard';
import { EmptyState, ErrorState } from '../components/StateViews';
import type { CollectionDto, FeedResponseDto } from '../types/api';
import { usePageTitle } from '../utils/usePageTitle';

export function FeedPage() {
  const { t } = useTranslation();
  usePageTitle(t('feed.title'), t('tagline'));
  const sentinelRef = useRef<HTMLDivElement | null>(null);

  const { data: activeCollections } = useQuery({
    queryKey: ['collections', 'active'],
    queryFn: async () => (await api.get<CollectionDto[]>('/api/collections/active')).data,
  });

  const {
    data,
    isLoading,
    isError,
    error,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    refetch,
  } = useInfiniteQuery({
    queryKey: ['feed'],
    initialPageParam: undefined as string | undefined,
    queryFn: async ({ pageParam }) => {
      const params: Record<string, string | number> = { limit: 10 };
      if (pageParam) params.cursor = pageParam;
      return (await api.get<FeedResponseDto>('/api/feed', { params })).data;
    },
    getNextPageParam: (lastPage) => (lastPage.hasMore && lastPage.nextCursor ? lastPage.nextCursor : undefined),
  });

  useEffect(() => {
    const el = sentinelRef.current;
    if (!el || !hasNextPage) return;

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting && hasNextPage && !isFetchingNextPage) {
          void fetchNextPage();
        }
      },
      { rootMargin: '200px' },
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, [hasNextPage, isFetchingNextPage, fetchNextPage]);

  const items = data?.pages.flatMap((p) => p.items) ?? [];
  const featuredCollection = activeCollections?.[0];

  return (
    <div className="space-y-6">
      {/* Festival Collection Banner */}
      {featuredCollection && (
        <section className="rounded-2xl bg-linear-to-r from-[#C2593F] to-[#9E3F29] text-white p-5 sm:p-6 shadow-xs">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="space-y-1.5">
              <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-white/20 text-xs font-semibold">
                <Sparkles className="h-3.5 w-3.5" />
                {t('feed.festivalTag')}
              </span>
              <h2 className="text-2xl font-bold" style={{ fontFamily: 'var(--font-display)' }}>
                {featuredCollection.name}
              </h2>
              {featuredCollection.description && (
                <p className="text-sm text-white/90 max-w-xl">{featuredCollection.description}</p>
              )}
            </div>
            <Link
              to={`/collections/${featuredCollection.slug}`}
              className="inline-flex items-center justify-center px-5 py-2.5 rounded-xl bg-white text-[#C2593F] font-semibold text-sm hover:bg-[#FAF7F2] shrink-0"
            >
              {t('feed.exploreCollection', { count: featuredCollection.products.length })}
            </Link>
          </div>
        </section>
      )}

      <div className="flex items-end justify-between gap-3">
        <div>
          <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('feed.title')}
          </h1>
          <p className="text-sm text-[#6B5E54] mt-1">{t('feed.subtitle')}</p>
        </div>
      </div>

      {isLoading ? (
        <FeedSkeleton />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : items.length === 0 ? (
        <EmptyState
          title={t('feed.emptyTitle')}
          description={t('feed.emptyBody')}
          action={
            <Link
              to="/seller"
              className="inline-flex items-center px-4 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D]"
            >
              {t('nav.sell')}
            </Link>
          }
        />
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
            {items.map((item) => (
              <ProductCard key={item.id} item={item} />
            ))}
          </div>

          <div ref={sentinelRef} className="pt-2 text-center">
            {hasNextPage ? (
              <button
                type="button"
                onClick={() => fetchNextPage()}
                disabled={isFetchingNextPage}
                className="inline-flex items-center justify-center px-6 py-3 rounded-xl border border-[#DFD2C3] bg-white text-sm font-semibold text-[#1F1A17] hover:bg-[#F1EAE0] cursor-pointer"
              >
                {isFetchingNextPage ? t('feed.loadingMore') : t('feed.loadMore')}
              </button>
            ) : (
              <p className="text-xs text-[#8D7F73] py-3">{t('feed.endOfFeed')}</p>
            )}
          </div>
        </>
      )}
    </div>
  );
}
