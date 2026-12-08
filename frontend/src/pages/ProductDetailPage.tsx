import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  BadgeCheck,
  Bookmark,
  Flag,
  RotateCcw,
  ShieldAlert,
  ShoppingBag,
  Star,
  Store,
} from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import { useAuth } from '../context/useAuth';
import type { ProductDto, ProductReviewsResponse } from '../types/api';
import { optimizeImageUrl } from '../utils/media';
import { usePageTitle } from '../utils/usePageTitle';

export function ProductDetailPage() {
  const { id } = useParams<{ id: string }>();
  const productId = Number(id);
  const { t } = useTranslation();
  const { isAuthenticated } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [selectedPhotoIdx, setSelectedPhotoIdx] = useState(0);
  const [quantity, setQuantity] = useState(1);
  const [wishlistOverride, setWishlistOverride] = useState<boolean | null>(null);
  const [actionMessage, setActionMessage] = useState<string | null>(null);
  const [actionError, setActionError] = useState<string | null>(null);

  const [reviewRating, setReviewRating] = useState(5);
  const [reviewComment, setReviewComment] = useState('');
  const [reviewError, setReviewError] = useState<string | null>(null);

  const [showReportModal, setShowReportModal] = useState(false);
  const [reportReason, setReportReason] = useState('');
  const [reportStatusMsg, setReportStatusMsg] = useState<string | null>(null);

  const { data: product, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['product', productId],
    queryFn: async () => (await api.get<ProductDto>(`/api/products/${productId}`)).data,
    enabled: Number.isFinite(productId) && productId > 0,
  });

  usePageTitle(product?.title ?? 'Product');

  const { data: reviewsData } = useQuery({
    queryKey: ['product-reviews', productId],
    queryFn: async () => (await api.get<ProductReviewsResponse>(`/api/products/${productId}/reviews`)).data,
    enabled: Number.isFinite(productId) && productId > 0,
  });

  const { data: wishlistItems } = useQuery({
    queryKey: ['wishlist'],
    queryFn: async () => (await api.get<ProductDto[]>('/api/wishlist')).data,
    enabled: isAuthenticated,
  });

  const wishlisted = wishlistOverride ?? wishlistItems?.some((w) => w.id === productId) ?? false;

  useEffect(() => {
    if (Number.isFinite(productId) && productId > 0) {
      void api.post(`/api/products/${productId}/view`).catch(() => {});
    }
  }, [productId]);

  const addCart = useMutation({
    mutationFn: () => api.post('/api/cart/items', { productId, quantity }),
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['cart'] });
      setActionError(null);
      setActionMessage(t('feed.addedToCart'));
    },
    onError: (err) => {
      setActionMessage(null);
      setActionError(getApiErrorMessage(err));
    },
  });

  const toggleWishlist = useMutation({
    mutationFn: async (currentlySaved: boolean) => {
      if (currentlySaved) {
        return (await api.delete<{ wishlisted: boolean }>(`/api/products/${productId}/wishlist`)).data;
      }
      return (await api.post<{ wishlisted: boolean }>(`/api/products/${productId}/wishlist`)).data;
    },
    onSuccess: (res) => {
      setWishlistOverride(res.wishlisted);
      void queryClient.invalidateQueries({ queryKey: ['wishlist'] });
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  const submitReview = useMutation({
    mutationFn: () =>
      api.post(`/api/products/${productId}/reviews`, {
        rating: reviewRating,
        comment: reviewComment.trim() || undefined,
      }),
    onSuccess: () => {
      setReviewComment('');
      setReviewError(null);
      void queryClient.invalidateQueries({ queryKey: ['product-reviews', productId] });
    },
    onError: (err) => setReviewError(getApiErrorMessage(err)),
  });

  const submitReport = useMutation({
    mutationFn: () => api.post(`/api/products/${productId}/report`, { reason: reportReason.trim() }),
    onSuccess: () => {
      setReportReason('');
      setShowReportModal(false);
      setReportStatusMsg(t('discovery.reportSubmitted'));
    },
    onError: (err) => setActionError(getApiErrorMessage(err)),
  });

  if (isLoading) return <LoadingState />;
  if (isError || !product) {
    return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;
  }

  const photos = product.media.length > 0 ? product.media : [{ type: 'IMAGE' as const, url: '', sortOrder: 0 }];
  const activePhoto = optimizeImageUrl(photos[selectedPhotoIdx]?.url, 900);

  function requireAuthThen(action: () => void) {
    if (!isAuthenticated) {
      navigate('/login', { state: { from: `/products/${productId}` } });
      return;
    }
    action();
  }

  function handleReviewSubmit(e: FormEvent) {
    e.preventDefault();
    requireAuthThen(() => submitReview.mutate());
  }

  function handleReportSubmit(e: FormEvent) {
    e.preventDefault();
    requireAuthThen(() => submitReport.mutate());
  }

  return (
    <div className="space-y-8">
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Photo Gallery */}
        <div className="space-y-3">
          <div className="aspect-square rounded-2xl overflow-hidden border border-[#E7DDD1] bg-[#F1EAE0]">
            <img src={activePhoto} alt={product.title} className="w-full h-full object-cover" />
          </div>
          {photos.length > 1 && (
            <div className="flex gap-2 overflow-x-auto pb-1">
              {photos.map((m, idx) => (
                <button
                  key={m.id ?? idx}
                  type="button"
                  onClick={() => setSelectedPhotoIdx(idx)}
                  className={`h-16 w-16 rounded-xl overflow-hidden border-2 shrink-0 cursor-pointer ${
                    idx === selectedPhotoIdx ? 'border-[#C2593F]' : 'border-[#E7DDD1]'
                  }`}
                >
                  <img src={optimizeImageUrl(m.url, 200)} alt="" className="w-full h-full object-cover" />
                </button>
              ))}
            </div>
          )}
        </div>

        {/* Product Details */}
        <div className="space-y-5">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-[#C2593F]">{product.categoryName}</p>
            <h1 className="text-2xl sm:text-3xl font-bold text-[#1F1A17] mt-1" style={{ fontFamily: 'var(--font-display)' }}>
              {product.title}
            </h1>
            <div className="flex items-center gap-3 mt-2">
              <span className="text-2xl font-bold text-[#1F1A17]">{formatRupees(product.pricePaise)}</span>
              <span
                className={`text-xs font-semibold px-2.5 py-1 rounded-full ${
                  product.stock > 0 ? 'bg-[#E9F3EF] text-[#2F5D50]' : 'bg-red-50 text-red-700'
                }`}
              >
                {product.stock > 0 ? t('common.inStock', { count: product.stock }) : t('common.outOfStock')}
              </span>
            </div>
          </div>

          {/* Seller & Maker Story Link */}
          <Link
            to={`/sellers/${product.sellerId}/story`}
            className="flex items-center justify-between gap-3 rounded-2xl border border-[#E7DDD1] bg-white p-3.5 hover:bg-[#FAF7F2]"
          >
            <div className="flex items-center gap-2.5">
              <Store className="h-5 w-5 text-[#C2593F]" />
              <div>
                <div className="flex items-center gap-1.5">
                  <span className="font-semibold text-sm text-[#1F1A17]">{product.sellerName}</span>
                  {product.sellerVerified && (
                    <BadgeCheck className="h-4 w-4 text-[#2F5D50]" aria-label={t('common.verifiedSeller')} />
                  )}
                </div>
                <span className="text-xs text-[#C2593F] font-medium">{t('discovery.makerStoryLink')} →</span>
              </div>
            </div>
          </Link>

          <p className="text-sm text-[#3F3630] leading-relaxed whitespace-pre-line">{product.description}</p>

          {/* Return Rule Box */}
          <div className="rounded-2xl border border-[#DFD2C3] bg-[#FFFDF9] p-4 space-y-1.5">
            <div className="flex items-center gap-2 font-semibold text-sm text-[#1F1A17]">
              <RotateCcw className="h-4 w-4 text-[#C2593F]" />
              {t('discovery.returnBoxTitle')}
            </div>
            <p className="text-sm font-medium text-[#2F5D50]">
              {product.returnable
                ? t('discovery.returnableYes', { days: product.returnWindowDays })
                : t('discovery.returnableNo')}
            </p>
            {product.returnConditions && (
              <p className="text-xs text-[#6B5E54]">
                <span className="font-semibold">{t('discovery.returnConditions')}:</span> {product.returnConditions}
              </p>
            )}
          </div>

          {/* Actions */}
          <div className="flex flex-wrap items-center gap-3">
            <select
              aria-label="Quantity"
              value={quantity}
              onChange={(e) => setQuantity(Number(e.target.value))}
              disabled={product.stock <= 0}
              className="rounded-xl border border-[#DFD2C3] bg-white px-3 py-2.5 text-sm font-semibold"
            >
              {Array.from({ length: Math.min(10, Math.max(1, product.stock)) }, (_, i) => i + 1).map((n) => (
                <option key={n} value={n}>
                  Qty: {n}
                </option>
              ))}
            </select>

            <button
              type="button"
              onClick={() => requireAuthThen(() => addCart.mutate())}
              disabled={product.stock <= 0 || addCart.isPending}
              className="flex-1 inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl bg-[#C2593F] text-white font-semibold hover:bg-[#A1442D] disabled:opacity-50 cursor-pointer"
            >
              <ShoppingBag className="h-4 w-4" />
              {product.stock > 0 ? t('feed.addToCart') : t('common.outOfStock')}
            </button>

            <button
              type="button"
              onClick={() => requireAuthThen(() => toggleWishlist.mutate(wishlisted))}
              disabled={toggleWishlist.isPending}
              aria-pressed={wishlisted}
              className={`inline-flex items-center gap-1.5 px-4 py-3 rounded-xl border text-sm font-semibold cursor-pointer ${
                wishlisted
                  ? 'border-[#C2593F] bg-[#FFF2ED] text-[#C2593F]'
                  : 'border-[#DFD2C3] bg-white text-[#5A4E45] hover:bg-[#F1EAE0]'
              }`}
            >
              <Bookmark className={`h-4 w-4 ${wishlisted ? 'fill-[#C2593F]' : ''}`} />
              <span className="hidden sm:inline">
                {wishlisted ? t('discovery.removeFromWishlist') : t('discovery.addToWishlist')}
              </span>
            </button>
          </div>

          {actionMessage && <p className="text-sm font-medium text-[#2F5D50]">{actionMessage}</p>}
          {actionError && <p className="text-sm font-medium text-red-700">{actionError}</p>}
          {reportStatusMsg && <p className="text-sm font-medium text-[#2F5D50]">{reportStatusMsg}</p>}

          <div>
            <button
              type="button"
              onClick={() => requireAuthThen(() => setShowReportModal((v) => !v))}
              className="tap-sm inline-flex items-center gap-1.5 text-xs font-medium text-[#6B5E54] hover:text-red-700 cursor-pointer"
            >
              <Flag className="h-3.5 w-3.5" />
              {t('discovery.reportButton')}
            </button>
          </div>

          {showReportModal && (
            <form onSubmit={handleReportSubmit} className="rounded-2xl border border-red-200 bg-red-50/60 p-4 space-y-3">
              <div className="flex items-center gap-2 text-sm font-semibold text-red-900">
                <ShieldAlert className="h-4 w-4" />
                {t('discovery.reportTitle')}
              </div>
              <textarea
                required
                minLength={5}
                rows={3}
                value={reportReason}
                onChange={(e) => setReportReason(e.target.value)}
                placeholder={t('discovery.reportReasonPlaceholder')}
                className="w-full rounded-xl border border-red-200 bg-white p-3 text-sm"
              />
              <div className="flex gap-2">
                <button
                  type="submit"
                  disabled={submitReport.isPending}
                  className="px-4 py-2 rounded-xl bg-red-600 text-white text-xs font-semibold cursor-pointer"
                >
                  {t('common.submit')}
                </button>
                <button
                  type="button"
                  onClick={() => setShowReportModal(false)}
                  className="px-4 py-2 rounded-xl border border-[#DFD2C3] bg-white text-xs font-semibold cursor-pointer"
                >
                  {t('common.cancel')}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>

      {/* Reviews Section */}
      <section className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-5">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
            {t('discovery.reviewsTitle')}
          </h2>
          {reviewsData && reviewsData.totalReviews > 0 && (
            <div className="inline-flex items-center gap-1.5 text-sm font-semibold text-[#1F1A17]">
              <Star className="h-4 w-4 fill-amber-500 text-amber-500" />
              {reviewsData.averageRating.toFixed(1)} ({reviewsData.totalReviews})
            </div>
          )}
        </div>

        {!reviewsData || reviewsData.reviews.length === 0 ? (
          <EmptyState title={t('discovery.noReviews')} />
        ) : (
          <div className="divide-y divide-[#F1EAE0]">
            {reviewsData.reviews.map((rev) => (
              <div key={rev.id} className="py-3 space-y-1">
                <div className="flex items-center justify-between">
                  <span className="font-semibold text-sm text-[#1F1A17]">{rev.buyerName}</span>
                  <span className="inline-flex items-center gap-1 text-xs font-semibold text-amber-600">
                    <Star className="h-3.5 w-3.5 fill-amber-500" />
                    {rev.rating}/5
                  </span>
                </div>
                {rev.comment && <p className="text-sm text-[#5A4E45]">{rev.comment}</p>}
              </div>
            ))}
          </div>
        )}

        {isAuthenticated && (
          <form onSubmit={handleReviewSubmit} className="border-t border-[#E7DDD1] pt-4 space-y-3">
            <h3 className="text-sm font-semibold text-[#1F1A17]">{t('discovery.writeReview')}</h3>
            {reviewError && <p className="text-xs font-medium text-red-700">{reviewError}</p>}
            <div className="flex items-center gap-3">
              <label className="text-xs font-medium text-[#6B5E54]">{t('discovery.rating')}</label>
              <select
                value={reviewRating}
                onChange={(e) => setReviewRating(Number(e.target.value))}
                className="rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              >
                {[5, 4, 3, 2, 1].map((r) => (
                  <option key={r} value={r}>
                    {r} ★
                  </option>
                ))}
              </select>
            </div>
            <textarea
              rows={2}
              value={reviewComment}
              onChange={(e) => setReviewComment(e.target.value)}
              placeholder={t('discovery.commentPlaceholder')}
              className="w-full rounded-xl border border-[#DFD2C3] p-3 text-sm"
            />
            <button
              type="submit"
              disabled={submitReview.isPending}
              className="px-4 py-2.5 rounded-xl bg-[#2F5D50] text-white text-sm font-semibold hover:bg-[#24493F] cursor-pointer"
            >
              {t('discovery.submitReview')}
            </button>
          </form>
        )}
      </section>
    </div>
  );
}
