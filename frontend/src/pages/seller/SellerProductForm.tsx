import { useState } from 'react';
import type { ChangeEvent, FormEvent } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import { ImagePlus, Trash2, UploadCloud } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../../api/client';
import { ErrorState, LoadingState } from '../../components/StateViews';
import type { CategoryDto, CloudinarySignResponse, ProductDto, ProductMediaDto } from '../../types/api';
import { optimizeImageUrl } from '../../utils/media';

const MAX_IMAGES = 5;
const MAX_BYTES = 5 * 1024 * 1024;
const ALLOWED_EXTS = new Set(['jpg', 'jpeg', 'png', 'webp']);

export function SellerProductForm({
  initialProduct,
  onSaved,
  onCancel,
}: {
  initialProduct?: ProductDto | null;
  onSaved: () => void;
  onCancel?: () => void;
}) {
  const { t } = useTranslation();
  const queryClient = useQueryClient();

  const { data: categories, isLoading: catsLoading, isError: catsError, error: catsErr } = useQuery({
    queryKey: ['categories'],
    queryFn: async () => (await api.get<CategoryDto[]>('/api/categories')).data,
  });

  const firstCat = categories?.[0];
  const [categoryId, setCategoryId] = useState<number | ''>(initialProduct?.categoryId ?? '');
  const [title, setTitle] = useState(initialProduct?.title ?? '');
  const [description, setDescription] = useState(initialProduct?.description ?? '');
  const [priceRupees, setPriceRupees] = useState(
    initialProduct ? String(initialProduct.pricePaise / 100) : '',
  );
  const [stock, setStock] = useState(initialProduct ? String(initialProduct.stock) : '5');
  const [returnable, setReturnable] = useState<boolean | null>(
    initialProduct ? initialProduct.returnable : null,
  );
  const [returnWindowDays, setReturnWindowDays] = useState<string>(
    initialProduct ? String(initialProduct.returnWindowDays) : '',
  );
  const [returnConditions, setReturnConditions] = useState(initialProduct?.returnConditions ?? '');
  const [media, setMedia] = useState<ProductMediaDto[]>(initialProduct?.media ?? []);

  const [manualUrl, setManualUrl] = useState('');
  const [uploading, setUploading] = useState(false);
  const [cloudinaryMissing, setCloudinaryMissing] = useState(false);
  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  if (catsLoading) return <LoadingState />;
  if (catsError) return <ErrorState message={getApiErrorMessage(catsErr)} />;

  const activeCategoryId = categoryId === '' ? (firstCat?.id ?? 0) : categoryId;
  const activeCategory = categories?.find((c) => c.id === activeCategoryId);
  const categoryAllowsReturn = activeCategory ? activeCategory.maxReturnDays > 0 : true;
  const effectiveReturnable =
    returnable !== null
      ? categoryAllowsReturn && returnable
      : Boolean(activeCategory?.defaultReturnable && categoryAllowsReturn);
  const maxDays = activeCategory?.maxReturnDays ?? 14;
  const effectiveReturnDays = effectiveReturnable
    ? returnWindowDays !== ''
      ? Number(returnWindowDays)
      : activeCategory?.defaultReturnDays ?? 7
    : 0;

  function handleCategoryChange(nextId: number) {
    setCategoryId(nextId);
    const cat = categories?.find((c) => c.id === nextId);
    if (cat) {
      setReturnable(cat.defaultReturnable && cat.maxReturnDays > 0);
      setReturnWindowDays(cat.defaultReturnable ? String(cat.defaultReturnDays) : '0');
    }
  }

  async function handleFileUpload(e: ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    e.target.value = '';
    if (!file) return;

    setErrorMsg(null);
    if (media.length >= MAX_IMAGES) {
      setErrorMsg('Maximum 5 images allowed per product.');
      return;
    }

    const ext = file.name.split('.').pop()?.toLowerCase() ?? '';
    if (!ALLOWED_EXTS.has(ext)) {
      setErrorMsg('Only JPG, PNG, and WEBP images are allowed.');
      return;
    }
    if (file.size > MAX_BYTES) {
      setErrorMsg('Each image must be 5 MB or smaller.');
      return;
    }

    setUploading(true);
    try {
      const signRes = await api.post<CloudinarySignResponse>('/api/uploads/sign', {
        format: ext,
        fileSizeBytes: file.size,
      });
      const sign = signRes.data;

      const form = new FormData();
      form.append('file', file);
      form.append('api_key', sign.apiKey);
      form.append('timestamp', String(sign.timestamp));
      form.append('signature', sign.signature);
      form.append('folder', sign.folder);
      form.append('allowed_formats', sign.allowedFormats);

      const uploadResp = await fetch(sign.uploadUrl, { method: 'POST', body: form });
      if (!uploadResp.ok) {
        throw new Error('Cloudinary upload failed. Please check Cloudinary keys.');
      }
      const uploaded = (await uploadResp.json()) as { secure_url: string; public_id: string };
      setMedia((prev) => [
        ...prev,
        { type: 'IMAGE', url: uploaded.secure_url, publicId: uploaded.public_id, sortOrder: prev.length },
      ]);
      setCloudinaryMissing(false);
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.status === 503) {
        setCloudinaryMissing(true);
      } else {
        setErrorMsg(getApiErrorMessage(err));
      }
    } finally {
      setUploading(false);
    }
  }

  function handleAddManualUrl() {
    const trimmed = manualUrl.trim();
    if (!trimmed) return;
    if (media.length >= MAX_IMAGES) {
      setErrorMsg('Maximum 5 images allowed per product.');
      return;
    }
    setMedia((prev) => [...prev, { type: 'IMAGE', url: trimmed, publicId: null, sortOrder: prev.length }]);
    setManualUrl('');
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setErrorMsg(null);
    const priceNum = Number(priceRupees);
    if (!Number.isFinite(priceNum) || priceNum <= 0) {
      setErrorMsg('Enter a valid price in rupees.');
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        categoryId: activeCategoryId,
        title: title.trim(),
        description: description.trim(),
        pricePaise: Math.round(priceNum * 100),
        stock: Number(stock),
        returnable: effectiveReturnable,
        returnWindowDays: effectiveReturnDays,
        returnConditions: returnConditions.trim() || undefined,
        media: media.map((m, idx) => ({
          type: 'IMAGE' as const,
          url: m.url,
          publicId: m.publicId ?? undefined,
          sortOrder: idx,
        })),
      };

      if (initialProduct) {
        await api.put(`/api/seller/products/${initialProduct.id}`, payload);
      } else {
        await api.post('/api/seller/products', payload);
      }
      await queryClient.invalidateQueries({ queryKey: ['seller-products'] });
      await queryClient.invalidateQueries({ queryKey: ['seller-dashboard'] });
      onSaved();
    } catch (err) {
      setErrorMsg(getApiErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <form onSubmit={handleSubmit} className="rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-4">
      <h2 className="text-lg font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {initialProduct ? t('seller.editProduct') : t('seller.addProduct')}
      </h2>

      {errorMsg && (
        <div className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-800" role="alert">
          {errorMsg}
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.category')}</span>
          <select
            value={activeCategoryId}
            onChange={(e) => handleCategoryChange(Number(e.target.value))}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2.5 text-sm bg-white"
          >
            {(categories ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </label>

        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.productTitle')}</span>
          <input
            type="text"
            required
            minLength={3}
            maxLength={200}
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </label>
      </div>

      <label className="block space-y-1">
        <span className="text-xs font-medium text-[#5A4E45]">{t('seller.productDescription')}</span>
        <textarea
          required
          minLength={10}
          rows={3}
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          className="w-full rounded-xl border border-[#DFD2C3] p-3 text-sm"
        />
      </label>

      <div className="grid grid-cols-2 gap-3">
        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.priceRupees')}</span>
          <input
            type="number"
            required
            min="1"
            step="0.01"
            value={priceRupees}
            onChange={(e) => setPriceRupees(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </label>

        <label className="block space-y-1">
          <span className="text-xs font-medium text-[#5A4E45]">{t('seller.stock')}</span>
          <input
            type="number"
            required
            min="0"
            value={stock}
            onChange={(e) => setStock(e.target.value)}
            className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
          />
        </label>
      </div>

      {/* Return Rule Controls */}
      <div className="rounded-xl border border-[#E7DDD1] bg-[#FAF7F2] p-4 space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <label className="inline-flex items-center gap-2.5 text-sm font-medium text-[#1F1A17] cursor-pointer">
            <input
              type="checkbox"
              checked={effectiveReturnable}
              disabled={!categoryAllowsReturn}
              onChange={(e) => {
                const checked = e.target.checked;
                setReturnable(checked);
                setReturnWindowDays(checked ? String(activeCategory?.defaultReturnDays || 7) : '0');
              }}
              className="h-5 w-5 accent-[#C2593F]"
            />
            {t('seller.returnable')}
          </label>

          {effectiveReturnable && (
            <label className="flex items-center gap-2 text-xs font-medium text-[#5A4E45]">
              <span>{t('seller.returnDays', { max: maxDays })}</span>
              <input
                type="number"
                min={1}
                max={maxDays}
                value={effectiveReturnDays}
                onChange={(e) => setReturnWindowDays(e.target.value)}
                className="w-20 rounded-xl border border-[#DFD2C3] bg-white px-2.5 py-1.5 text-sm"
              />
            </label>
          )}
        </div>
        {!categoryAllowsReturn && (
          <p className="text-xs text-[#6B5E54]">{t('discovery.returnableNo')}</p>
        )}
        <input
          type="text"
          value={returnConditions}
          onChange={(e) => setReturnConditions(e.target.value)}
          placeholder={t('seller.returnConditionsLabel')}
          className="w-full rounded-xl border border-[#DFD2C3] bg-white px-3 py-2 text-sm"
        />
      </div>

      {/* Photos (Cloudinary signed upload + manual URL fallback) */}
      <div className="space-y-3">
        <p className="text-xs font-semibold text-[#5A4E45]">{t('seller.photosTitle')}</p>

        {cloudinaryMissing && (
          <div className="rounded-xl border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
            {t('seller.cloudinaryMissing')}
          </div>
        )}

        <div className="flex flex-wrap items-center gap-2">
          <label className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-[#DFD2C3] bg-white text-xs font-semibold hover:bg-[#F1EAE0] cursor-pointer">
            <UploadCloud className="h-4 w-4 text-[#C2593F]" />
            {uploading ? t('common.loading') : t('seller.uploadPhoto')}
            <input
              type="file"
              accept=".jpg,.jpeg,.png,.webp,image/jpeg,image/png,image/webp"
              onChange={handleFileUpload}
              disabled={uploading || media.length >= MAX_IMAGES}
              className="hidden"
            />
          </label>

          <div className="flex-1 flex gap-2 min-w-[220px]">
            <input
              type="url"
              value={manualUrl}
              onChange={(e) => setManualUrl(e.target.value)}
              placeholder={t('seller.imageUrlPlaceholder')}
              className="flex-1 rounded-xl border border-[#DFD2C3] px-3 py-2 text-xs"
            />
            <button
              type="button"
              onClick={handleAddManualUrl}
              disabled={!manualUrl.trim() || media.length >= MAX_IMAGES}
              className="inline-flex items-center gap-1 px-3 py-2 rounded-xl border border-[#DFD2C3] bg-[#FAF7F2] text-xs font-semibold cursor-pointer"
            >
              <ImagePlus className="h-4 w-4" />
              Add
            </button>
          </div>
        </div>

        {media.length > 0 && (
          <div className="flex flex-wrap gap-3">
            {media.map((m, idx) => (
              <div key={`${m.url}-${idx}`} className="relative h-20 w-20 rounded-xl overflow-hidden border border-[#E7DDD1]">
                <img src={optimizeImageUrl(m.url, 200)} alt="" className="w-full h-full object-cover" />
                <button
                  type="button"
                  onClick={() => setMedia((prev) => prev.filter((_, i) => i !== idx))}
                  aria-label="Remove photo"
                  className="tap-sm absolute top-1 right-1 h-6 w-6 rounded-full bg-black/70 text-white flex items-center justify-center cursor-pointer"
                >
                  <Trash2 className="h-3 w-3" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="flex gap-2 pt-2">
        <button
          type="submit"
          disabled={submitting}
          className="px-5 py-2.5 rounded-xl bg-[#C2593F] text-white text-sm font-semibold hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
        >
          {submitting ? t('common.loading') : t('common.save')}
        </button>
        {onCancel && (
          <button
            type="button"
            onClick={onCancel}
            className="px-4 py-2.5 rounded-xl border border-[#DFD2C3] bg-white text-sm font-semibold cursor-pointer"
          >
            {t('common.cancel')}
          </button>
        )}
      </div>
    </form>
  );
}
