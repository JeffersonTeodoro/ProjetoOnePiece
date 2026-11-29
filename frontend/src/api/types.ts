export interface ApiPage<T> {
  content: T[];
  totalPages: number;
  totalElements: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface User {
  id: string;
  email: string;
  firstName: string;
  lastName: string;
  roles: string[];
  emailVerified: boolean;
}

export interface Tokens {
  tokenType: string;
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
  user: User;
}

export interface Printing {
  id: string;
  editionCode: string;
  editionName: string;
  collectorNumber: string;
  rarity: string;
  variant: string;
  alternateArt: boolean;
  language: string;
  finish: string;
  imageUrl: string | null;
  releaseDate: string | null;
}

export interface Price {
  priceKind: string;
  finish: string;
  currency: string;
  minimum: number | null;
  average: number | null;
  maximum: number | null;
  source: string;
  observedAt: string;
}

export interface Card {
  id: string;
  name: string;
  nameAlt: string | null;
  characterName: string | null;
  cardCode: string;
  rarity: string;
  cardType?: string;
  artist?: string;
  printings: Printing[];
  latestPrices?: Price[];
}

export interface Listing {
  id: string;
  storeId: string;
  storeName: string;
  printingId: string;
  cardName: string;
  cardCode: string;
  editionCode: string;
  collectorNumber: string;
  title: string;
  description: string | null;
  condition: string;
  language: string;
  variant: string;
  finish: string;
  unitPrice: number;
  currency: string;
  status: string;
  available: number;
  reserved: number;
  imageUrls: string[];
}

export interface CartItem {
  id: string;
  listingId: string;
  storeId: string;
  storeName: string;
  cardName: string;
  editionCode: string;
  collectorNumber: string;
  quantity: number;
  unitPrice: number;
  subtotal: number;
}

export interface Cart {
  items: CartItem[];
  subtotal: number;
  currency: string;
}

export interface Address {
  id: string;
  label: string;
  recipient: string;
  phone: string;
  street: string;
  number: string;
  complement: string | null;
  district: string;
  city: string;
  state: string;
  postalCode: string;
  countryCode: string;
  defaultAddress: boolean;
}

export interface SellerOrder {
  id: string;
  storeId: string;
  storeName: string;
  status: string;
  itemsSubtotal: number;
  shippingAmount: number;
  shippingServiceName: string;
  estimatedDeliveryDays: number | null;
  commissionAmount: number;
  sellerAmount: number;
  items: Array<{
    listingId: string;
    title: string;
    cardName: string;
    editionCode: string;
    collectorNumber: string;
    quantity: number;
    unitPrice: number;
    lineTotal: number;
  }>;
}

export interface Order {
  id: string;
  status: string;
  currency: string;
  itemsSubtotal: number;
  shippingTotal: number;
  grandTotal: number;
  createdAt: string;
  sellerOrders: SellerOrder[];
}

export interface PaymentResponse {
  orderId: string;
  provider: string;
  status: string;
  amount: number;
  currency: string;
  sellerPayments: Array<{
    sellerOrderId: string;
    status: string;
    amount: number;
    currency: string;
    checkoutUrl: string | null;
  }>;
}

export interface PublicStore {
  id: string;
  name: string;
  slug: string;
  description: string | null;
  sellerType: "BUSINESS" | "INDIVIDUAL";
  city: string | null;
  state: string | null;
  publicContactEmail: string | null;
  publicContactPhone: string | null;
}

export interface CollectionItem {
  id: string;
  printingId: string;
  cardName: string;
  cardCode: string;
  editionCode: string;
  editionName: string;
  collectorNumber: string;
  rarity: string;
  variant: string;
  quantity: number;
  condition: string;
  language: string;
  paidUnitPrice: number | null;
  acquiredAt: string | null;
  favorite: boolean;
  notes: string | null;
  category: { id: string; name: string } | null;
}

export interface CollectionSummary {
  collectionId: string;
  uniquePrintings: number;
  totalCards: number;
  estimatedMarketValue: number;
  priceSource: string;
  priceObservedAt: string | null;
  totalInvested: number;
  mostValuableCards: CollectionItem[];
}

export interface CollectionHistory {
  items: Array<{
    itemId: string;
    eventType: string;
    oldQuantity: number | null;
    newQuantity: number | null;
    createdAt: string;
  }>;
  prices: Array<{
    estimatedValue: number;
    source: string;
    capturedAt: string;
  }>;
}

export interface StoreReview {
  id: string;
  storeId: string;
  rating: number;
  comment: string | null;
  createdAt: string;
}
