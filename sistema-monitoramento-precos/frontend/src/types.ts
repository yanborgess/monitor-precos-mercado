export interface Product {
  id?: number;
  code: string;
  name: string;
  category: string;
  unit: string;
  purchasePrice: number | null;
  salePrice: number;
  currentStock: number;
  minStock: number;
  active: boolean;
}

export interface Supplier {
  id?: number;
  name: string;
  cnpj: string;
  contact: string;
  email: string;
  active: boolean;
}

export type PriceClassification = 'AUMENTOU' | 'DIMINUIU' | 'SEM_ALTERACAO' | 'NOVO' | 'PENDENTE';
export type AssociationStatus = 'ASSOCIADO_AUTO' | 'ASSOCIADO_MANUAL' | 'PENDENTE_ASSOCIACAO';
export type ImportStatus = 'AGUARDANDO_CONFIRMACAO' | 'FALHA_PARCIAL' | 'CONCLUIDA' | 'CONCLUIDA_COM_PENDENCIAS' | 'ERRO';

export interface ImportedItem {
  id: number;
  lineNumber: number;
  supplierRef: string;
  description: string;
  unit: string;
  packaging: string;
  quantity: number;
  unitPrice: number | null;
  product: Product | null;
  associationStatus: AssociationStatus;
  validPrice: boolean;
  invalidReason: string | null;
  classification: PriceClassification;
  previousPrice: number | null;
  priceDifference: number | null;
  variationPercent: number | null;
}

export interface PdfImport {
  id: number;
  supplier: Supplier;
  fileName: string;
  fileHash: string;
  importDate: string;
  confirmedDate: string | null;
  status: ImportStatus;
  totalItems: number;
  validItemsCount: number;
  pendingItemsCount: number;
  extractionErrorCount: number;
  extractionErrors: string | null;
  items: ImportedItem[];
}

export interface PriceHistoryRecord {
  id: number;
  product: Product;
  supplier: Supplier;
  pdfImport: { id: number; fileName: string };
  supplierRef: string;
  unit: string;
  packaging: string;
  previousPrice: number | null;
  currentPrice: number;
  priceDifference: number | null;
  variationPercent: number | null;
  classification: PriceClassification;
  recordedAt: string;
}

export interface ImportLog {
  id: number;
  importId: number | null;
  fileName: string;
  supplierName: string;
  level: string;
  eventType: string;
  message: string;
  timestamp: string;
}

export interface DashboardSummary {
  totalProducts: number;
  totalSuppliers: number;
  totalImports: number;
  totalPriceRecords: number;
  replenishmentAlerts: {
    productId: number;
    code: string;
    name: string;
    unit: string;
    currentStock: number;
    minStock: number;
    deficit: number;
  }[];
  priceRevisionSuggestions: {
    productId: number;
    code: string;
    name: string;
    purchasePrice: number;
    currentSalePrice: number;
    currentMarginPercent: number;
    suggestedSalePrice: number;
    reason: string;
  }[];
}
