import { useState } from 'react';
import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { Search, X } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { FeedSkeleton } from '../components/FeedSkeleton';
import { ProductCard } from '../components/ProductCard';
import { EmptyState, ErrorState } from '../components/StateViews';
import type { CategoryDto, FeedResponseDto } from '../types/api';
import { usePageTitle } from '../utils/usePageTitle';

export function ExplorePage() {
  const { t } = useTranslation();
  usePageTitle(t('discovery.searchTitle'));
  const [searchParams, setSearchParams] = useSearchParams();

  const initialQ = searchParams.get('q') ?? '';
  const selectedCategoryId = searchParams.get('categoryId') ? Number(searchParams.get('categoryId')) : undefined;

  const [inputQ, setInputQ] = useState(initialQ);
  const activeQ = searchParams.get('q') ?? '';

  const { data: categories } = useQuery({
    queryKey: ['categories'],
    queryFn: async () => (await api.get<CategoryDto[]>('/api/categories')).data,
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
    queryKey: ['search', activeQ, selectedCategoryId ?? 'all'],
    initialPageParam: undefined as string | undefined,
    queryFn: async ({ pageParam }) => {
      const params: Record<string, string | number> = { limit: 12 };
      if (activeQ.trim()) params.q = activeQ.trim();
      if (selectedCategoryId) params.categoryId = selectedCategoryId;
      if (pageParam) params.cursor = pageParam;
      return (await api.get<FeedResponseDto>('/api/products/search', { params })).data;
    },
    getNextPageParam: (lastPage) => (lastPage.hasMore && lastPage.nextCursor ? lastPage.nextCursor : undefined),
  });

  function applyFilters(nextQ: string, nextCat?: number) {
    const next = new URLSearchParams();
    if (nextQ.trim()) next.set('q', nextQ.trim());
    if (nextCat) next.set('categoryId', String(nextCat));
    setSearchParams(next);
  }

  function handleSearchSubmit(e: FormEvent) {
    e.preventDefault();
    applyFilters(inputQ, selectedCategoryId);
  }

  const items = data?.pages.flatMap((p) => p.items) ?? [];

  return (
    <div className="space-y-5">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('discovery.searchTitle')}
      </h1>

      <form onSubmit={handleSearchSubmit} className="flex gap-2">
        <div className="relative flex-1">
          <Search className="h-4 w-4 text-[#8D7F73] absolute left-3.5 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={inputQ}
            onChange={(e) => setInputQ(e.target.value)}
            placeholder={t('discovery.searchPlaceholder')}
            aria-label={t('discovery.searchPlaceholder')}
            className="w-full pl-10 pr-9 py-2.5 rounded-xl border border-[#DFD2C3] bg-white text-sm focus:outline-none focus:ring-2 focus:ring-[#C2593F]"
          />
          {inputQ && (
            <button
              type="button"
              onClick={() => {
                setInputQ('');
                applyFilters('', selectedCategoryId);
              }}
              aria-label="Clear search"
              className="tap-sm absolute right-2 top-1/2 -translate-y-1/2 p-1 text-[#8D7F73] hover:text-[#1F1A17] cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          )}
        </div>
        <button
          type="submit"
          className="px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D] cursor-pointer"
        >
          {t('nav.search')}
        </button>
      </form>

      {/* Category Chips */}
      <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1" role="tablist" aria-label="Categories">
        <button
          type="button"
          onClick={() => applyFilters(activeQ, undefined)}
          className={`tap-sm px-4 py-2 rounded-full text-xs font-semibold whitespace-nowrap border transition-colors cursor-pointer ${
            !selectedCategoryId
              ? 'bg-[#1F1A17] text-white border-[#1F1A17]'
              : 'bg-white text-[#5A4E45] border-[#DFD2C3] hover:bg-[#F1EAE0]'
          }`}
        >
          {t('discovery.allCategories')}
        </button>
        {(categories ?? []).map((cat) => {
          const active = selectedCategoryId === cat.id;
          return (
            <button
              key={cat.id}
              type="button"
              onClick={() => applyFilters(activeQ, cat.id)}
              className={`tap-sm px-4 py-2 rounded-full text-xs font-semibold whitespace-nowrap border transition-colors cursor-pointer ${
                active
                  ? 'bg-[#C2593F] text-white border-[#C2593F]'
                  : 'bg-white text-[#5A4E45] border-[#DFD2C3] hover:bg-[#F1EAE0]'
              }`}
            >
              {cat.name}
            </button>
          );
        })}
      </div>

      {isLoading ? (
        <FeedSkeleton />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : items.length === 0 ? (
        <EmptyState title={t('discovery.noResults')} />
      ) : (
        <>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
            {items.map((item) => (
              <ProductCard key={item.id} item={item} />
            ))}
          </div>
          {hasNextPage && (
            <div className="text-center pt-2">
              <button
                type="button"
                onClick={() => fetchNextPage()}
                disabled={isFetchingNextPage}
                className="px-6 py-3 rounded-xl border border-[#DFD2C3] bg-white text-sm font-semibold hover:bg-[#F1EAE0] cursor-pointer"
              >
                {isFetchingNextPage ? t('feed.loadingMore') : t('feed.loadMore')}
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
}
