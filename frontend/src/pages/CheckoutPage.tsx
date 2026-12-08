import { useState } from 'react';
import type { FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import axios from 'axios';
import { Gift, Lock, RotateCcw } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, formatRupees, getApiErrorMessage } from '../api/client';
import { EmptyState, ErrorState, LoadingState } from '../components/StateViews';
import { useAuth } from '../context/useAuth';
import type { CartDto, CheckoutResponse, OrderDto } from '../types/api';

interface RazorpayWindow extends Window {
  Razorpay?: new (options: Record<string, unknown>) => { open: () => void };
}

function loadRazorpayScript(): Promise<boolean> {
  return new Promise((resolve) => {
    const win = window as RazorpayWindow;
    if (win.Razorpay) {
      resolve(true);
      return;
    }
    const script = document.createElement('script');
    script.src = 'https://checkout.razorpay.com/v1/checkout.js';
    script.onload = () => resolve(true);
    script.onerror = () => resolve(false);
    document.body.appendChild(script);
  });
}

export function CheckoutPage() {
  const { t } = useTranslation();
  const { user } = useAuth();
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const [shippingName, setShippingName] = useState(user?.fullName ?? '');
  const [shippingPhone, setShippingPhone] = useState(user?.phone ?? '');
  const [shippingAddressLine1, setShippingAddressLine1] = useState('');
  const [shippingAddressLine2, setShippingAddressLine2] = useState('');
  const [shippingCity, setShippingCity] = useState('');
  const [shippingState, setShippingState] = useState('');
  const [shippingPincode, setShippingPincode] = useState('');
  const [isGift, setIsGift] = useState(false);
  const [giftMessage, setGiftMessage] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);
  const [razorpayMissing, setRazorpayMissing] = useState(false);

  const { data: cart, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['cart'],
    queryFn: async () => (await api.get<CartDto>('/api/cart')).data,
  });

  if (isLoading) return <LoadingState />;
  if (isError || !cart) return <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />;
  if (cart.items.length === 0) return <EmptyState title={t('buying.cartEmpty')} />;

  async function handleCheckout(e: FormEvent) {
    e.preventDefault();
    setErrorMsg(null);
    setRazorpayMissing(false);
    setSubmitting(true);

    try {
      const res = await api.post<CheckoutResponse>('/api/orders/checkout', {
        shippingName: shippingName.trim(),
        shippingPhone: shippingPhone.trim(),
        shippingAddressLine1: shippingAddressLine1.trim(),
        shippingAddressLine2: shippingAddressLine2.trim() || undefined,
        shippingCity: shippingCity.trim(),
        shippingState: shippingState.trim(),
        shippingPincode: shippingPincode.trim(),
        isGift,
        giftMessage: isGift ? giftMessage.trim() || undefined : undefined,
      });

      const checkout = res.data;
      if (!checkout.razorpayKeyId || checkout.razorpayKeyId.includes('your_key_id')) {
        setRazorpayMissing(true);
        setSubmitting(false);
        return;
      }

      const loaded = await loadRazorpayScript();
      const win = window as RazorpayWindow;
      if (!loaded || !win.Razorpay) {
        setErrorMsg('Could not load Razorpay checkout script. Please check your connection.');
        setSubmitting(false);
        return;
      }

      const rzp = new win.Razorpay({
        key: checkout.razorpayKeyId,
        amount: checkout.amountPaise,
        currency: checkout.currency,
        name: 'Makerly',
        description: `Order ${checkout.order.orderNumber}`,
        order_id: checkout.razorpayOrderId,
        prefill: {
          name: shippingName,
          email: user?.email ?? '',
          contact: shippingPhone,
        },
        handler: async (response: {
          razorpay_order_id: string;
          razorpay_payment_id: string;
          razorpay_signature: string;
        }) => {
          try {
            const verified = await api.post<OrderDto>('/api/payments/verify', {
              razorpayOrderId: response.razorpay_order_id,
              razorpayPaymentId: response.razorpay_payment_id,
              razorpaySignature: response.razorpay_signature,
            });
            await queryClient.invalidateQueries({ queryKey: ['cart'] });
            await queryClient.invalidateQueries({ queryKey: ['orders'] });
            navigate(`/orders/${verified.data.id}/success`, { replace: true });
          } catch (verifyErr) {
            setErrorMsg(getApiErrorMessage(verifyErr));
          } finally {
            setSubmitting(false);
          }
        },
        modal: {
          ondismiss: () => setSubmitting(false),
        },
      });
      rzp.open();
    } catch (err) {
      if (axios.isAxiosError(err) && err.response?.status === 503) {
        setRazorpayMissing(true);
      } else {
        setErrorMsg(getApiErrorMessage(err));
      }
      setSubmitting(false);
    }
  }

  return (
    <div className="max-w-4xl mx-auto space-y-6">
      <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
        {t('buying.checkoutTitle')}
      </h1>

      {razorpayMissing && (
        <div className="rounded-2xl border border-amber-300 bg-amber-50 p-4 space-y-1" role="status">
          <h2 className="font-semibold text-sm text-amber-950">{t('buying.razorpayMissingTitle')}</h2>
          <p className="text-sm text-amber-900">{t('buying.razorpayMissingBody')}</p>
        </div>
      )}

      {errorMsg && (
        <div className="rounded-2xl border border-red-200 bg-red-50 p-4 text-sm text-red-800" role="alert">
          {errorMsg}
        </div>
      )}

      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <form onSubmit={handleCheckout} className="md:col-span-2 rounded-2xl border border-[#E7DDD1] bg-white p-5 space-y-4">
          <h2 className="font-semibold text-base text-[#1F1A17]">{t('buying.shippingDetails')}</h2>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#5A4E45]">{t('buying.recipientName')}</span>
              <input
                type="text"
                required
                value={shippingName}
                onChange={(e) => setShippingName(e.target.value)}
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#5A4E45]">{t('auth.phone')}</span>
              <input
                type="tel"
                required
                minLength={10}
                value={shippingPhone}
                onChange={(e) => setShippingPhone(e.target.value)}
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              />
            </label>
          </div>

          <label className="block space-y-1">
            <span className="text-xs font-medium text-[#5A4E45]">{t('buying.address1')}</span>
            <input
              type="text"
              required
              value={shippingAddressLine1}
              onChange={(e) => setShippingAddressLine1(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>

          <label className="block space-y-1">
            <span className="text-xs font-medium text-[#5A4E45]">{t('buying.address2')}</span>
            <input
              type="text"
              value={shippingAddressLine2}
              onChange={(e) => setShippingAddressLine2(e.target.value)}
              className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
            />
          </label>

          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#5A4E45]">{t('buying.city')}</span>
              <input
                type="text"
                required
                value={shippingCity}
                onChange={(e) => setShippingCity(e.target.value)}
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#5A4E45]">{t('buying.state')}</span>
              <input
                type="text"
                required
                value={shippingState}
                onChange={(e) => setShippingState(e.target.value)}
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              />
            </label>
            <label className="block space-y-1">
              <span className="text-xs font-medium text-[#5A4E45]">{t('buying.pincode')}</span>
              <input
                type="text"
                required
                minLength={6}
                value={shippingPincode}
                onChange={(e) => setShippingPincode(e.target.value)}
                className="w-full rounded-xl border border-[#DFD2C3] px-3 py-2 text-sm"
              />
            </label>
          </div>

          {/* Gift Mode */}
          <div className="rounded-xl border border-[#E7DDD1] bg-[#FAF7F2] p-4 space-y-3">
            <label className="flex items-start gap-3 cursor-pointer">
              <input
                type="checkbox"
                checked={isGift}
                onChange={(e) => setIsGift(e.target.checked)}
                className="mt-1 h-5 w-5 accent-[#C2593F]"
              />
              <div>
                <div className="flex items-center gap-1.5 font-semibold text-sm text-[#1F1A17]">
                  <Gift className="h-4 w-4 text-[#C2593F]" />
                  {t('buying.giftModeTitle')}
                </div>
                <p className="text-xs text-[#6B5E54]">{t('buying.giftModeDesc')}</p>
              </div>
            </label>

            {isGift && (
              <textarea
                rows={2}
                maxLength={500}
                value={giftMessage}
                onChange={(e) => setGiftMessage(e.target.value)}
                placeholder={t('buying.giftMessagePlaceholder')}
                className="w-full rounded-xl border border-[#DFD2C3] bg-white p-3 text-sm"
              />
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full inline-flex items-center justify-center gap-2 px-5 py-3.5 rounded-xl bg-[#C2593F] text-white font-semibold hover:bg-[#A1442D] disabled:opacity-60 cursor-pointer"
          >
            <Lock className="h-4 w-4" />
            {submitting ? t('common.loading') : `${t('buying.placeAndPay')} (${formatRupees(cart.totalPaise)})`}
          </button>
        </form>

        <aside className="rounded-2xl border border-[#E7DDD1] bg-white p-5 h-fit space-y-4">
          <div className="space-y-3">
            {cart.items.map((item) => (
              <div key={item.productId} className="text-xs border-b border-[#F1EAE0] pb-2.5 space-y-1">
                <div className="flex justify-between font-semibold text-[#1F1A17]">
                  <span>
                    {item.title} × {item.quantity}
                  </span>
                  <span>{formatRupees(item.lineTotalPaise)}</span>
                </div>
                <p className="inline-flex items-center gap-1 text-[#2F5D50]">
                  <RotateCcw className="h-3 w-3" />
                  {item.returnable
                    ? t('discovery.returnableYes', { days: item.returnWindowDays })
                    : t('discovery.returnableNo')}
                </p>
              </div>
            ))}
          </div>

          <div className="space-y-1.5 text-sm">
            <div className="flex justify-between text-[#5A4E45]">
              <span>{t('buying.subtotal')}</span>
              <span>{formatRupees(cart.subtotalPaise)}</span>
            </div>
            <div className="flex justify-between text-[#5A4E45]">
              <span>{t('buying.shipping')}</span>
              <span>{cart.shippingPaise === 0 ? t('buying.free') : formatRupees(cart.shippingPaise)}</span>
            </div>
            <div className="border-t border-[#E7DDD1] pt-2 flex justify-between font-bold text-base">
              <span>{t('buying.total')}</span>
              <span>{formatRupees(cart.totalPaise)}</span>
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
}
