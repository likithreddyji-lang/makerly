import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { BadgeCheck, Heart, ShoppingBag, Sparkles } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { useAuth } from '../context/useAuth';
import type { FeedItemDto } from '../types/api';
import { optimizeImageUrl } from '../utils/media';

export function ProductCard({ item }: { item: FeedItemDto }) {
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [liked, setLiked] = useState(item.likedByMe);
  const [likeCount, setLikeCount] = useState(item.likeCount);
  const [toast, setToast] = useState<string | null>(null);

  const likeMutation = useMutation({
    mutationFn: async (currentlyLiked: boolean) => {
      if (currentlyLiked) {
        return (await api.delete<{ liked: boolean; likeCount: number }>(`/api/products/${item.id}/like`)).data;
      }
      return (await api.post<{ liked: boolean; likeCount: number }>(`/api/products/${item.id}/like`)).data;
    },
    onSuccess: (res) => {
      setLiked(res.liked);
      setLikeCount(res.likeCount);
      void queryClient.invalidateQueries({ queryKey: ['feed'] });
    },
    onError: (err) => {
      setToast(getApiErrorMessage(err));
    },
  });

  const cartMutation = useMutation({
    mutationFn: () => api.post('/api/cart/items', { productId: item.id, quantity: 1 }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['cart'] });
      setToast(t('feed.addedToCart'));
      setTimeout(() => setToast(null), 2000);
    },
    onError: (err) => {
      setToast(getApiErrorMessage(err));
    },
  });

  function handleLike() {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    likeMutation.mutate(liked);
  }

  function handleAddToCart() {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    cartMutation.mutate();
  }

  const coverUrl = optimizeImageUrl(item.media?.[0]?.url);

  return (
    <article className="rounded-2xl bg-white border border-[#E7DDD1] overflow-hidden shadow-xs flex flex-col">
      {/* Seller Header */}
      <div className="px-4 py-3 flex items-center justify-between gap-2">
        <Link to={`/sellers/${item.sellerId}/story`} className="tap-sm flex items-center gap-2 min-w-0">
          <span className="h-8 w-8 rounded-full bg-[#F1EAE0] text-[#C2593F] font-bold text-xs flex items-center justify-center shrink-0">
            {item.sellerName.slice(0, 2).toUpperCase()}
          </span>
          <span className="text-sm font-semibold text-[#1F1A17] truncate">{item.sellerName}</span>
          {item.sellerVerified && (
            <BadgeCheck
              className="h-4 w-4 text-[#2F5D50] shrink-0"
              aria-label={t('common.verifiedSeller')}
            />
          )}
        </Link>
        {item.newArrival && (
          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-[#FFF2ED] text-[#C2593F] text-[11px] font-semibold shrink-0">
            <Sparkles className="h-3 w-3" />
            {t('common.newArrival')}
          </span>
        )}
      </div>

      {/* Product Image */}
      <Link to={`/products/${item.id}`} className="block aspect-4/3 bg-[#F1EAE0] overflow-hidden">
        <img
          src={coverUrl}
          alt={item.title}
          loading="lazy"
          className="w-full h-full object-cover hover:scale-[1.02] transition-transform duration-300"
        />
      </Link>

      {/* Card Body & Actions */}
      <div className="p-4 flex-1 flex flex-col justify-between gap-3">
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <Link to={`/products/${item.id}`} className="tap-sm block">
              <h2 className="font-semibold text-base text-[#1F1A17] line-clamp-2 hover:text-[#C2593F]">
                {item.title}
              </h2>
            </Link>
            <p className="text-xs text-[#6B5E54] mt-0.5">{item.categoryName}</p>
          </div>
          <p className="text-base font-bold text-[#1F1A17] shrink-0">{formatRupees(item.pricePaise)}</p>
        </div>

        <div className="flex items-center justify-between gap-2 pt-1">
          <button
            type="button"
            onClick={handleLike}
            disabled={likeMutation.isPending}
            aria-pressed={liked}
            className={`inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border text-sm font-medium transition-colors cursor-pointer ${
              liked
                ? 'border-[#E7B5A6] bg-[#FFF2ED] text-[#C2593F]'
                : 'border-[#E7DDD1] bg-[#FAF7F2] text-[#5A4E45] hover:bg-[#F1EAE0]'
            }`}
          >
            <Heart className={`h-4 w-4 ${liked ? 'fill-[#C2593F]' : ''}`} />
            <span>{likeCount}</span>
          </button>

          <button
            type="button"
            onClick={handleAddToCart}
            disabled={item.stock <= 0 || cartMutation.isPending}
            className="flex-1 inline-flex items-center justify-center gap-1.5 px-4 py-2 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D] disabled:opacity-50 cursor-pointer"
          >
            <ShoppingBag className="h-4 w-4" />
            {item.stock > 0 ? t('feed.addToCart') : t('common.outOfStock')}
          </button>
        </div>

        {toast && <p className="text-xs font-medium text-[#2F5D50]">{toast}</p>}
      </div>
    </article>
  );
}
