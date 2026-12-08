import { useQuery } from '@tanstack/react-query';
import { Award, Mail, Phone, RotateCcw, Scale, ShieldCheck } from 'lucide-react';
import { useTranslation } from 'react-i18next';
import { api, getApiErrorMessage } from '../api/client';
import { ErrorState, LoadingState } from '../components/StateViews';
import { usePageTitle } from '../utils/usePageTitle';

interface RankingInfoDto {
  formula: string;
  freshnessDecayDays: number;
  newProductsRule: string;
  pagination: string;
}

export function HowRankingWorksPage() {
  const { t } = useTranslation();
  usePageTitle(t('pages.howRankingWorks'), 'How Makerly ranks handmade products fairly and gives new makers visibility.');

  const { data, isLoading, isError, error, refetch } = useQuery({
    queryKey: ['ranking-info'],
    queryFn: async () => (await api.get<RankingInfoDto>('/api/public/ranking-info')).data,
  });

  return (
    <article className="max-w-3xl mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-5">
      <div className="flex items-center gap-2.5">
        <Award className="h-6 w-6 text-[#C2593F]" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('pages.howRankingWorks')}
        </h1>
      </div>

      {isLoading ? (
        <LoadingState />
      ) : isError ? (
        <ErrorState message={getApiErrorMessage(error)} onRetry={() => refetch()} />
      ) : (
        <div className="space-y-4 text-sm text-[#3F3630] leading-relaxed">
          <p>
            Makerly ranks live products transparently so independent village, town, and city artisans compete fairly
            without paid ad boosts.
          </p>
          <div className="rounded-xl bg-[#FAF7F2] border border-[#E7DDD1] p-4 space-y-2">
            <p className="font-semibold text-[#1F1A17]">Ranking Formula</p>
            <code className="block text-xs bg-white border border-[#E7DDD1] rounded-lg px-3 py-2 text-[#C2593F]">
              {data?.formula ?? '0.40 * sales + 0.25 * rating + 0.15 * likes + 0.20 * freshness'}
            </code>
            <ul className="list-disc pl-5 space-y-1 text-xs text-[#5A4E45]">
              <li>Sales (40%): Verified paid orders normalized across live crafts.</li>
              <li>Buyer Rating (25%): Average verified-buyer rating (0 to 5 stars).</li>
              <li>Likes (15%): Community appreciation normalized across live crafts.</li>
              <li>Freshness (20%): Exponentially decays over ~{data?.freshnessDecayDays ?? 10} days.</li>
            </ul>
          </div>
          <div className="rounded-xl bg-[#E9F3EF] border border-[#CBE0D8] p-4">
            <p className="font-semibold text-[#2F5D50]">30% New-Makers Fair Visibility Rule</p>
            <p className="text-xs text-[#2F5D50] mt-1">
              {data?.newProductsRule ??
                'At least 30% of every feed page features products younger than 14 days when available.'}
            </p>
          </div>
        </div>
      )}
    </article>
  );
}

export function ReturnRefundPolicyPage() {
  const { t } = useTranslation();
  usePageTitle(t('pages.returnRefundPolicy'), 'Makerly per-product return rules and Razorpay refund timelines.');

  return (
    <article className="max-w-3xl mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4 text-sm text-[#3F3630] leading-relaxed">
      <div className="flex items-center gap-2.5">
        <RotateCcw className="h-6 w-6 text-[#C2593F]" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('pages.returnRefundPolicy')}
        </h1>
      </div>
      <p>
        Every product on Makerly displays its exact return eligibility, return window in days, and conditions right on
        the product page and at checkout.
      </p>
      <ul className="list-disc pl-5 space-y-2">
        <li>
          <strong>Homemade Food &amp; Pickles:</strong> Non-returnable by default for hygiene and safety unless the item
          arrives damaged or spoiled in transit.
        </li>
        <li>
          <strong>Crafts, Pottery, Baskets &amp; Books:</strong> Eligible items must be unused, unwashed, and returned
          in original packaging within the stated return window.
        </li>
        <li>
          <strong>Refund Processing:</strong> Approved refunds are credited back to the original Razorpay payment method
          within 5–7 business days.
        </li>
      </ul>
    </article>
  );
}

export function ContactGrievancePage() {
  const { t } = useTranslation();
  usePageTitle(t('pages.contactGrievance'), 'Customer support and Grievance Officer contact details for Makerly.');

  return (
    <article className="max-w-3xl mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4 text-sm text-[#3F3630]">
      <div className="flex items-center gap-2.5">
        <Mail className="h-6 w-6 text-[#C2593F]" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('pages.contactGrievance')}
        </h1>
      </div>
      <p>Need help with an order, damaged delivery, or seller onboarding? Reach our support team:</p>

      <div className="rounded-xl bg-[#FAF7F2] border border-[#E7DDD1] p-4 space-y-2">
        <p className="flex items-center gap-2">
          <Mail className="h-4 w-4 text-[#C2593F]" />
          <span>Support &amp; Grievance Email: support@makerly.in</span>
        </p>
        <p className="flex items-center gap-2">
          <Phone className="h-4 w-4 text-[#C2593F]" />
          <span>Support Phone: +91-80000-00000 (Mon–Sat, 9:30 AM – 6:30 PM IST)</span>
        </p>
        <p className="text-xs text-[#6B5E54] pt-1">
          Grievance Officer (Placeholder): Ms. Ananya Rao • Makerly Marketplace Support Desk • Grievances are
          acknowledged within 48 hours.
        </p>
      </div>
    </article>
  );
}

export function TermsPage() {
  const { t } = useTranslation();
  usePageTitle(t('pages.terms'), 'Terms of Use for buyers and independent makers on Makerly.');

  return (
    <article className="max-w-3xl mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4 text-sm text-[#3F3630] leading-relaxed">
      <div className="flex items-center gap-2.5">
        <Scale className="h-6 w-6 text-[#C2593F]" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('pages.terms')}
        </h1>
      </div>
      <p>
        Makerly connects independent Indian makers directly with buyers. Only admin-approved sellers may list handmade
        or workshop-crafted goods, and all sellers accept a truthfulness declaration upon application.
      </p>
      <p>
        All prices and shipping fees are computed on Makerly servers in Indian Rupees (INR). Orders are confirmed only
        after payment signature verification succeeds.
      </p>
    </article>
  );
}

export function PrivacyPage() {
  const { t } = useTranslation();
  usePageTitle(t('pages.privacy'), 'How Makerly protects buyer and seller personal data.');

  return (
    <article className="max-w-3xl mx-auto rounded-2xl border border-[#E7DDD1] bg-white p-6 space-y-4 text-sm text-[#3F3630] leading-relaxed">
      <div className="flex items-center gap-2.5">
        <ShieldCheck className="h-6 w-6 text-[#2F5D50]" />
        <h1 className="text-2xl font-bold text-[#1F1A17]" style={{ fontFamily: 'var(--font-display)' }}>
          {t('pages.privacy')}
        </h1>
      </div>
      <p>
        We store account passwords using strong BCrypt hashing and protect sessions with short-lived in-memory access
        tokens paired with httpOnly refresh cookies.
      </p>
      <p>
        Personal buyer and seller data (names, emails, phone numbers, addresses, and orders) are stored strictly in
        MySQL and are never indexed into the AI chatbot vector database.
      </p>
    </article>
  );
}
