export type Role = 'BUYER' | 'SELLER' | 'ADMIN';
export type UserStatus = 'ACTIVE' | 'SUSPENDED';
export type SellerStatus = 'PENDING' | 'APPROVED' | 'REJECTED';
export type ProductStatus = 'PENDING_REVIEW' | 'LIVE' | 'REMOVED';
export type MediaType = 'IMAGE' | 'VIDEO';
export type OrderStatus =
  | 'PENDING_PAYMENT'
  | 'PAID'
  | 'PACKED'
  | 'SHIPPED'
  | 'DELIVERED'
  | 'CANCELLED'
  | 'PAYMENT_FAILED';
export type ReportStatus = 'OPEN' | 'REVIEWED' | 'RESOLVED' | 'DISMISSED';
export type ChatIntent = 'POLICY' | 'CATEGORIES' | 'TOP_PRODUCTS' | 'RETURN_RULE' | 'OFF_TOPIC' | 'FALLBACK';

export interface UserDto {
  id: number;
  email: string;
  fullName: string;
  phone: string | null;
  role: Role;
  status: UserStatus;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserDto;
}

export interface ProductMediaDto {
  id?: number;
  type: MediaType;
  url: string;
  publicId?: string | null;
  sortOrder: number;
}

export interface FeedItemDto {
  id: number;
  title: string;
  description: string;
  pricePaise: number;
  stock: number;
  categoryId: number;
  categoryName: string;
  sellerId: number;
  sellerName: string;
  sellerVerified: boolean;
  returnable: boolean;
  returnWindowDays: number;
  media: ProductMediaDto[];
  likeCount: number;
  viewCount: number;
  salesCount: number;
  averageRating: number;
  likedByMe: boolean;
  wishlistedByMe: boolean;
  newArrival: boolean;
  rankingScore: number;
  createdAt: string;
}

export interface FeedResponseDto {
  items: FeedItemDto[];
  nextCursor: string | null;
  hasMore: boolean;
}

export interface CategoryDto {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  active: boolean;
  defaultReturnable: boolean;
  defaultReturnDays: number;
  maxReturnDays: number;
}

export interface ProductDto {
  id: number;
  sellerId: number;
  sellerName: string;
  sellerVerified: boolean;
  categoryId: number;
  categoryName: string;
  title: string;
  description: string;
  pricePaise: number;
  stock: number;
  status: ProductStatus;
  removalReason: string | null;
  returnable: boolean;
  returnWindowDays: number;
  returnConditions: string | null;
  media: ProductMediaDto[];
  createdAt: string;
  updatedAt: string;
}

export interface SellerProfileDto {
  id: number;
  userId: number;
  ownerName: string;
  businessName: string;
  city: string;
  state: string;
  craftType: string;
  bio: string | null;
  status: SellerStatus;
  declarationAccepted: boolean;
  verified: boolean;
  rejectionReason: string | null;
  createdAt: string;
}

export interface MakerStoryDto {
  sellerId: number;
  businessName: string;
  verified: boolean;
  city: string;
  state: string;
  craftType: string;
  photoUrl: string | null;
  place: string;
  story: string | null;
  howMade: string | null;
  updatedAt: string;
}

export interface CartLineDto {
  productId: number;
  title: string;
  imageUrl: string | null;
  sellerName: string;
  unitPricePaise: number;
  quantity: number;
  lineTotalPaise: number;
  availableStock: number;
  returnable: boolean;
  returnWindowDays: number;
  returnConditions: string | null;
}

export interface CartDto {
  items: CartLineDto[];
  subtotalPaise: number;
  shippingPaise: number;
  totalPaise: number;
}

export interface OrderItemDto {
  id: number;
  productId: number;
  sellerId: number;
  sellerName: string;
  productTitle: string;
  unitPricePaise: number;
  quantity: number;
  lineTotalPaise: number;
  returnable: boolean;
  returnWindowDays: number;
  returnConditions: string | null;
}

export interface OrderDto {
  id: number;
  orderNumber: string;
  status: OrderStatus;
  shippingName: string;
  shippingPhone: string;
  shippingAddressLine1: string;
  shippingAddressLine2: string | null;
  shippingCity: string;
  shippingState: string;
  shippingPincode: string;
  isGift: boolean;
  giftMessage: string | null;
  subtotalPaise: number;
  shippingPaise: number;
  totalPaise: number;
  items: OrderItemDto[];
  createdAt: string;
}

export interface CheckoutResponse {
  order: OrderDto;
  razorpayKeyId: string;
  razorpayOrderId: string;
  amountPaise: number;
  currency: string;
}

export interface PackingSlipDto {
  orderNumber: string;
  shippingName: string;
  shippingAddressLine1: string;
  shippingAddressLine2: string | null;
  shippingCity: string;
  shippingState: string;
  shippingPincode: string;
  isGift: boolean;
  giftMessage: string | null;
  subtotalPaise: number | null;
  shippingPaise: number | null;
  totalPaise: number | null;
  items: Array<{
    productTitle: string;
    sellerName: string;
    quantity: number;
    unitPricePaise: number | null;
    lineTotalPaise: number | null;
  }>;
  createdAt: string;
}

export interface ReviewDto {
  id: number;
  productId: number;
  buyerId: number;
  buyerName: string;
  rating: number;
  comment: string | null;
  createdAt: string;
}

export interface ProductReviewsResponse {
  averageRating: number;
  totalReviews: number;
  reviews: ReviewDto[];
}

export interface ReportDto {
  id: number;
  productId: number;
  productTitle: string;
  reporterId: number;
  reporterName: string;
  reason: string;
  status: ReportStatus;
  adminNotes: string | null;
  resolvedBy: number | null;
  resolvedAt: string | null;
  createdAt: string;
}

export interface SellerDashboardDto {
  totalViews: number;
  totalLikes: number;
  totalOrders: number;
  totalRevenuePaise: number;
  products: Array<{
    productId: number;
    title: string;
    status: ProductStatus;
    stock: number;
    views: number;
    likes: number;
    orders: number;
    unitsSold: number;
    revenuePaise: number;
    averageRating: number;
  }>;
}

export interface CollectionDto {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  bannerImageUrl: string | null;
  startDate: string;
  endDate: string;
  active: boolean;
  products: ProductDto[];
}

export interface NotificationDto {
  id: number;
  channel: string;
  title: string;
  message: string;
  read: boolean;
  referenceType: string | null;
  referenceId: number | null;
  createdAt: string;
}

export interface NotificationListResponse {
  unreadCount: number;
  items: NotificationDto[];
}

export interface CloudinarySignResponse {
  cloudName: string;
  apiKey: string;
  timestamp: number;
  folder: string;
  allowedFormats: string;
  maxFileSizeBytes: number;
  signature: string;
  uploadUrl: string;
}

export interface ChatResponse {
  answer: string;
  intent: ChatIntent;
  refused: boolean;
}

export interface PolicyIngestResponse {
  filesProcessed: number;
  chunksIndexed: number;
  files: string[];
}

export interface ChatLogDto {
  id: number;
  userId: number | null;
  sessionId: string | null;
  question: string;
  answer: string;
  intent: ChatIntent;
  refused: boolean;
  createdAt: string;
}
