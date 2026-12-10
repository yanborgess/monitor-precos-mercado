import {
  DashboardSummary,
  ImportLog,
  PdfImport,
  PriceHistoryRecord,
  Product,
  Supplier,
} from './types';

const API_BASE = import.meta.env.VITE_API_URL || '/api';

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, options);
  if (!res.ok) {
    let msg = `Erro HTTP ${res.status}`;
    try {
      const data = await res.json();
      if (data.message) msg = data.message;
    } catch {
      // ignore parse error
    }
    throw new Error(msg);
  }
  return res.json();
}

export const api = {
  getDashboard: () => request<DashboardSummary>('/dashboard'),

  // Produtos (US-01, US-02)
  getProducts: (search = '') =>
    request<Product[]>(`/products${search ? `?search=${encodeURIComponent(search)}` : ''}`),
  createProduct: (product: Product) =>
    request<Product>('/products', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(product),
    }),
  updateProduct: (id: number, product: Product) =>
    request<Product>(`/products/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(product),
    }),

  // Fornecedores (US-03, US-04)
  getSuppliers: () => request<Supplier[]>('/suppliers'),
  createSupplier: (supplier: Supplier) =>
    request<Supplier>('/suppliers', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(supplier),
    }),

  // Importação PDF (US-05 a US-17)
  getImports: () => request<PdfImport[]>('/imports'),
  getImport: (id: number) => request<PdfImport>(`/imports/${id}`),
  uploadPdf: (supplierId: number, file: File) => {
    const fd = new FormData();
    fd.append('supplierId', String(supplierId));
    fd.append('file', file);
    return request<PdfImport>('/imports/upload', {
      method: 'POST',
      body: fd,
    });
  },
  associateItem: (
    importId: number,
    itemId: number,
    productId: number,
    correctedPrice?: number | null,
    saveMapping = true
  ) =>
    request<PdfImport>(`/imports/${importId}/items/${itemId}/associate`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ productId, correctedPrice, saveMapping }),
    }),
  confirmImport: (importId: number) =>
    request<PdfImport>(`/imports/${importId}/confirm`, {
      method: 'POST',
    }),

  // Histórico e Logs (US-15, US-17)
  getHistory: (filters: { productId?: string; supplierId?: string; importId?: string }) => {
    const params = new URLSearchParams();
    if (filters.productId) params.set('productId', filters.productId);
    if (filters.supplierId) params.set('supplierId', filters.supplierId);
    if (filters.importId) params.set('importId', filters.importId);
    const qs = params.toString();
    return request<PriceHistoryRecord[]>(`/history${qs ? `?${qs}` : ''}`);
  },
  getLogs: (importId?: number) =>
    request<ImportLog[]>(importId ? `/imports/${importId}/logs` : '/imports/logs'),
};
