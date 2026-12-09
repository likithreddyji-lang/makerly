import '@testing-library/jest-dom/vitest';
import { describe, expect, it, vi } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router-dom';
import '../i18n';
import i18n from '../i18n';
import { AuthContext } from '../context/useAuth';
import { LanguageSwitcher } from '../components/LanguageSwitcher';
import { ProductCard } from '../components/ProductCard';
import { ChatbotWidget } from '../components/ChatbotWidget';
import { AccountPage } from '../pages/AccountPage';
import { api } from '../api/client';
import type { FeedItemDto } from '../types/api';

function renderWithProviders(ui: React.ReactNode) {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  return render(
    <QueryClientProvider client={qc}>
      <AuthContext.Provider
        value={{
          user: null,
          isLoading: false,
          isAuthenticated: false,
          login: vi.fn(),
          register: vi.fn(),
          logout: vi.fn(),
          refreshUser: vi.fn(),
        }}
      >
        <MemoryRouter>{ui}</MemoryRouter>
      </AuthContext.Provider>
    </QueryClientProvider>,
  );
}

describe('Makerly Frontend Core Components', () => {
  it('switches language between English, Telugu, and Hindi', async () => {
    renderWithProviders(<LanguageSwitcher />);
    expect(i18n.language).toBe('en');

    fireEvent.click(screen.getByRole('button', { name: 'తెలుగు' }));
    await waitFor(() => expect(i18n.language).toBe('te'));

    fireEvent.click(screen.getByRole('button', { name: 'हिन्दी' }));
    await waitFor(() => expect(i18n.language).toBe('hi'));

    fireEvent.click(screen.getByRole('button', { name: 'EN' }));
    await waitFor(() => expect(i18n.language).toBe('en'));
  });

  it('renders product card with price, verified badge, and new arrival tag', () => {
    const item: FeedItemDto = {
      id: 42,
      title: 'Handwoven Bamboo Basket',
      description: 'Traditional Assam cane basket',
      pricePaise: 79_900,
      stock: 4,
      categoryId: 2,
      categoryName: 'Baskets & Bamboo Craft',
      sellerId: 7,
      sellerName: 'Assam Cane Co',
      sellerVerified: true,
      returnable: true,
      returnWindowDays: 7,
      media: [],
      likeCount: 12,
      viewCount: 55,
      salesCount: 3,
      averageRating: 4.8,
      likedByMe: false,
      wishlistedByMe: false,
      newArrival: true,
      rankingScore: 0.81,
      createdAt: new Date().toISOString(),
    };

    renderWithProviders(<ProductCard item={item} />);
    expect(screen.getByText('Handwoven Bamboo Basket')).toBeInTheDocument();
    expect(screen.getByText('Assam Cane Co')).toBeInTheDocument();
    expect(screen.getByText('₹799')).toBeInTheDocument();
    expect(screen.getByLabelText('Verified Maker')).toBeInTheDocument();
    expect(screen.getByText('New')).toBeInTheDocument();
  });

  it('opens floating chatbot and displays backend off-topic refusal', async () => {
    const postSpy = vi.spyOn(api, 'post').mockResolvedValueOnce({
      data: {
        answer: 'I can only help with questions about Makerly.',
        intent: 'OFF_TOPIC',
        refused: true,
      },
    });

    renderWithProviders(<ChatbotWidget />);
    fireEvent.click(screen.getByRole('button', { name: /Makerly Assistant/i }));

    const input = screen.getByPlaceholderText('Ask a question about Makerly...');
    fireEvent.change(input, { target: { value: 'What is the capital of France?' } });
    fireEvent.click(screen.getByRole('button', { name: 'Send' }));

    await waitFor(() =>
      expect(screen.getByText('I can only help with questions about Makerly.')).toBeInTheDocument(),
    );
    expect(postSpy).toHaveBeenCalledWith('/api/chat', expect.objectContaining({
      question: 'What is the capital of France?',
    }));
    postSpy.mockRestore();
  });

  it('renders safe basic markdown in chatbot answers without allowing raw HTML', async () => {
    const postSpy = vi.spyOn(api, 'post').mockResolvedValueOnce({
      data: {
        answer:
          '**Shipping summary**\nLine two info\n- Dispatch in **2 to 4 business days**\n- Delivery in 5 to 9 days\n<script>alert("xss")</script>',
        intent: 'POLICY',
        refused: false,
      },
    });

    const { container } = renderWithProviders(<ChatbotWidget />);
    fireEvent.click(screen.getByRole('button', { name: /Makerly Assistant/i }));

    const input = screen.getByPlaceholderText('Ask a question about Makerly...');
    fireEvent.change(input, { target: { value: 'How long does delivery take?' } });
    fireEvent.click(screen.getByRole('button', { name: 'Send' }));

    await waitFor(() => expect(screen.getByText('Shipping summary')).toBeInTheDocument());
    expect(screen.getByText('Shipping summary').tagName).toBe('STRONG');
    expect(screen.getByText('2 to 4 business days').tagName).toBe('STRONG');
    expect(container.querySelectorAll('ul li')).toHaveLength(2);
    expect(container.querySelectorAll('br')).toHaveLength(1);
    expect(container.querySelector('script')).toBeNull();
    expect(screen.getByText('<script>alert("xss")</script>')).toBeInTheDocument();
    postSpy.mockRestore();
  });

  it('validates and submits change password form on account page', async () => {
    const postSpy = vi.spyOn(api, 'post').mockResolvedValueOnce({
      data: { message: 'Password updated successfully.' },
    });

    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <AuthContext.Provider
          value={{
            user: {
              id: 1,
              fullName: 'Admin',
              email: 'admin@makerly.in',
              phone: null,
              role: 'ADMIN',
              status: 'ACTIVE',
            },
            isLoading: false,
            isAuthenticated: true,
            login: vi.fn(),
            register: vi.fn(),
            logout: vi.fn(),
            refreshUser: vi.fn(),
          }}
        >
          <MemoryRouter>
            <AccountPage />
          </MemoryRouter>
        </AuthContext.Provider>
      </QueryClientProvider>,
    );

    fireEvent.change(screen.getByLabelText('Current password'), { target: { value: 'OldPassword123' } });
    fireEvent.change(screen.getByLabelText('New password'), { target: { value: 'NewStrongPass99!' } });
    fireEvent.change(screen.getByLabelText('Confirm new password'), { target: { value: 'NewStrongPass99!' } });
    fireEvent.click(screen.getByRole('button', { name: 'Update password' }));

    await waitFor(() =>
      expect(screen.getByText('Password updated successfully.')).toBeInTheDocument(),
    );
    expect(postSpy).toHaveBeenCalledWith('/api/auth/change-password', {
      currentPassword: 'OldPassword123',
      newPassword: 'NewStrongPass99!',
    });
    postSpy.mockRestore();
  });
});
