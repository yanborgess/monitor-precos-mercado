import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  FileUp,
  History,
  LayoutDashboard,
  Package,
  ScrollText,
  Truck,
} from 'lucide-react';
import { api } from './api';
import {
  DashboardSummary,
  ImportLog,
  PdfImport,
  PriceHistoryRecord,
  Product,
  Supplier,
} from './types';
import { formatCurrency, formatPercent, getClassificationMeta } from './utils/format';

type Tab = 'dashboard' | 'products' | 'suppliers' | 'imports' | 'history' | 'logs';

export default function App() {
  const [activeTab, setActiveTab] = useState<Tab>('dashboard');
  const [error, setError] = useState<string | null>(null);
  const [success, setSuccess] = useState<string | null>(null);

  // Shared lists
  const [products, setProducts] = useState<Product[]>([]);
  const [suppliers, setSuppliers] = useState<Supplier[]>([]);
  const [dashboard, setDashboard] = useState<DashboardSummary | null>(null);

  // Products tab state
  const [productSearch, setProductSearch] = useState('');
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [prodForm, setProdForm] = useState<Product>({
    code: '',
    name: '',
    category: '',
    unit: 'UN',
    purchasePrice: null,
    salePrice: 0,
    currentStock: 0,
    minStock: 0,
    active: true,
  });

  // Suppliers tab state
  const [supForm, setSupForm] = useState<Supplier>({
    name: '',
    cnpj: '',
    contact: '',
    email: '',
    active: true,
  });

  // Imports tab state
  const [imports, setImports] = useState<PdfImport[]>([]);
  const [selectedImport, setSelectedImport] = useState<PdfImport | null>(null);
  const [uploadSupplierId, setUploadSupplierId] = useState<string>('');
  const [uploadFile, setUploadFile] = useState<File | null>(null);
  const [uploading, setUploading] = useState(false);

  // History tab state
  const [historyRecords, setHistoryRecords] = useState<PriceHistoryRecord[]>([]);
  const [histProductId, setHistProductId] = useState('');
  const [histSupplierId, setHistSupplierId] = useState('');
  const [histImportId, setHistImportId] = useState('');

  // Logs tab state
  const [logs, setLogs] = useState<ImportLog[]>([]);
  const [logImportFilter, setLogImportFilter] = useState('');

  const clearAlerts = () => {
    setError(null);
    setSuccess(null);
  };

  const loadBaseData = async () => {
    try {
      const [prods, sups, dash] = await Promise.all([
        api.getProducts(),
        api.getSuppliers(),
        api.getDashboard(),
      ]);
      setProducts(prods);
      setSuppliers(sups);
      setDashboard(dash);
      if (sups.length > 0 && !uploadSupplierId) {
        setUploadSupplierId(String(sups[0].id));
      }
    } catch (e: any) {
      setError(e.message);
    }
  };

  useEffect(() => {
    loadBaseData();
  }, []);

  useEffect(() => {
    clearAlerts();
    if (activeTab === 'dashboard') loadBaseData();
    if (activeTab === 'products') api.getProducts(productSearch).then(setProducts).catch((e) => setError(e.message));
    if (activeTab === 'suppliers') api.getSuppliers().then(setSuppliers).catch((e) => setError(e.message));
    if (activeTab === 'imports') api.getImports().then(setImports).catch((e) => setError(e.message));
    if (activeTab === 'history') loadHistory();
    if (activeTab === 'logs') loadLogs();
  }, [activeTab]);

  // --- Handlers: Products ---
  const handleSaveProduct = async (e: React.FormEvent) => {
    e.preventDefault();
    clearAlerts();
    try {
      if (editingProduct?.id) {
        await api.updateProduct(editingProduct.id, prodForm);
        setSuccess('Produto atualizado com sucesso!');
      } else {
        await api.createProduct(prodForm);
        setSuccess('Produto cadastrado com sucesso!');
      }
      setEditingProduct(null);
      setProdForm({
        code: '',
        name: '',
        category: '',
        unit: 'UN',
        purchasePrice: null,
        salePrice: 0,
        currentStock: 0,
        minStock: 0,
        active: true,
      });
      const updated = await api.getProducts(productSearch);
      setProducts(updated);
      loadBaseData();
    } catch (err: any) {
      setError(err.message);
    }
  };

  const startEditProduct = (p: Product) => {
    setEditingProduct(p);
    setProdForm({ ...p });
  };

  const handleSearchProducts = async (val: string) => {
    setProductSearch(val);
    try {
      setProducts(await api.getProducts(val));
    } catch (err: any) {
      setError(err.message);
    }
  };

  // --- Handlers: Suppliers ---
  const handleCreateSupplier = async (e: React.FormEvent) => {
    e.preventDefault();
    clearAlerts();
    try {
      await api.createSupplier(supForm);
      setSuccess('Fornecedor cadastrado com sucesso!');
      setSupForm({ name: '', cnpj: '', contact: '', email: '', active: true });
      const sups = await api.getSuppliers();
      setSuppliers(sups);
      loadBaseData();
    } catch (err: any) {
      setError(err.message);
    }
  };

  // --- Handlers: Imports ---
  const handleUploadPdf = async (e: React.FormEvent) => {
    e.preventDefault();
    clearAlerts();
    if (!uploadSupplierId || !uploadFile) {
      setError('Selecione o fornecedor e um arquivo PDF.');
      return;
    }
    setUploading(true);
    try {
      const created = await api.uploadPdf(Number(uploadSupplierId), uploadFile);
      setSelectedImport(created);
      setImports(await api.getImports());
      setUploadFile(null);
      if (created.extractionErrorCount > 0) {
        setError(`Importação #${created.id} extraída com falha parcial (${created.extractionErrorCount} linha(s) com erro). Confira abaixo.`);
      } else {
        setSuccess(`PDF extraído com sucesso! Confira os ${created.totalItems} item(ns) antes de concluir.`);
      }
    } catch (err: any) {
      setError(err.message);
    } finally {
      setUploading(false);
    }
  };

  const handleAssociateItem = async (itemId: number, productIdStr: string) => {
    if (!selectedImport || !productIdStr) return;
    clearAlerts();
    try {
      const updated = await api.associateItem(selectedImport.id, itemId, Number(productIdStr), null, true);
      setSelectedImport(updated);
      setSuccess('Vínculo salvo para esta importação e para futuras tabelas deste fornecedor.');
    } catch (err: any) {
      setError(err.message);
    }
  };

  const handleConfirmImport = async () => {
    if (!selectedImport) return;
    clearAlerts();
    try {
      const confirmed = await api.confirmImport(selectedImport.id);
      setSelectedImport(confirmed);
      setImports(await api.getImports());
      loadBaseData();
      setSuccess(
        `Importação #${confirmed.id} concluída! ${confirmed.validItemsCount} preço(s) gravado(s) no histórico e ${confirmed.pendingItemsCount} pendente(s).`
      );
    } catch (err: any) {
      setError(err.message);
    }
  };

  // --- Handlers: History & Logs ---
  const loadHistory = async () => {
    try {
      const list = await api.getHistory({
        productId: histProductId,
        supplierId: histSupplierId,
        importId: histImportId,
      });
      setHistoryRecords(list);
    } catch (err: any) {
      setError(err.message);
    }
  };

  const loadLogs = async (impId?: string) => {
    try {
      const list = await api.getLogs(impId ? Number(impId) : undefined);
      setLogs(list);
    } catch (err: any) {
      setError(err.message);
    }
  };

  return (
    <div className="app-layout">
      <aside className="sidebar">
        <div className="brand">
          <h1>MonitoraPreço</h1>
          <span>DevOps AV2 • UNIESP</span>
        </div>

        <button
          className={`nav-btn ${activeTab === 'dashboard' ? 'active' : ''}`}
          onClick={() => setActiveTab('dashboard')}
        >
          <LayoutDashboard size={18} /> Visão Geral & Alertas
        </button>

        <button
          className={`nav-btn ${activeTab === 'imports' ? 'active' : ''}`}
          onClick={() => setActiveTab('imports')}
        >
          <FileUp size={18} /> Importar PDF & Conferência
        </button>

        <button
          className={`nav-btn ${activeTab === 'history' ? 'active' : ''}`}
          onClick={() => setActiveTab('history')}
        >
          <History size={18} /> Histórico & Evolução
        </button>

        <button
          className={`nav-btn ${activeTab === 'products' ? 'active' : ''}`}
          onClick={() => setActiveTab('products')}
        >
          <Package size={18} /> Produtos
        </button>

        <button
          className={`nav-btn ${activeTab === 'suppliers' ? 'active' : ''}`}
          onClick={() => setActiveTab('suppliers')}
        >
          <Truck size={18} /> Fornecedores
        </button>

        <button
          className={`nav-btn ${activeTab === 'logs' ? 'active' : ''}`}
          onClick={() => setActiveTab('logs')}
        >
          <ScrollText size={18} /> Logs de Auditoria
        </button>
      </aside>

      <main className="main-content">
        {error && <div className="alert alert-error">{error}</div>}
        {success && <div className="alert alert-success">{success}</div>}

        {/* ================= DASHBOARD ================= */}
        {activeTab === 'dashboard' && dashboard && (
          <div>
            <div className="page-header">
              <h2>Painel de Monitoramento de Preços, Estoque e Compras</h2>
              <button className="btn" onClick={() => setActiveTab('imports')}>
                <FileUp size={16} /> Nova Importação PDF
              </button>
            </div>

            <div className="grid-4">
              <div className="stat-card">
                <div className="label">Produtos Cadastrados</div>
                <div className="value">{dashboard.totalProducts}</div>
              </div>
              <div className="stat-card">
                <div className="label">Fornecedores Ativos</div>
                <div className="value">{dashboard.totalSuppliers}</div>
              </div>
              <div className="stat-card">
                <div className="label">Importações Realizadas</div>
                <div className="value">{dashboard.totalImports}</div>
              </div>
              <div className="stat-card">
                <div className="label">Registros no Histórico</div>
                <div className="value">{dashboard.totalPriceRecords}</div>
              </div>
            </div>

            {/* US-18: Sinalizar necessidade de reposição */}
            <div className="card">
              <h3 style={{ marginTop: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
                <AlertTriangle size={18} color="#d97706" /> Alertas de Reposição de Estoque (US-18)
              </h3>
              {dashboard.replenishmentAlerts.length === 0 ? (
                <p style={{ color: '#64748b' }}>Nenhum produto abaixo do estoque mínimo.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Código</th>
                      <th>Produto</th>
                      <th>Estoque Atual</th>
                      <th>Estoque Mínimo</th>
                      <th>Déficit</th>
                    </tr>
                  </thead>
                  <tbody>
                    {dashboard.replenishmentAlerts.map((a) => (
                      <tr key={a.productId}>
                        <td>{a.code || '—'}</td>
                        <td><strong>{a.name}</strong></td>
                        <td>{a.currentStock} {a.unit}</td>
                        <td>{a.minStock} {a.unit}</td>
                        <td><span className="badge badge-pending">Repor {a.deficit} {a.unit}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>

            {/* US-19: Sugerir revisão do preço de venda */}
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Sugestões de Revisão de Preço de Venda (US-19)</h3>
              {dashboard.priceRevisionSuggestions.length === 0 ? (
                <p style={{ color: '#64748b' }}>Todas as margens estão dentro da meta configurada.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Código</th>
                      <th>Produto</th>
                      <th>Último Custo</th>
                      <th>Venda Atual</th>
                      <th>Margem Atual</th>
                      <th>Venda Sugerida</th>
                      <th>Motivo</th>
                    </tr>
                  </thead>
                  <tbody>
                    {dashboard.priceRevisionSuggestions.map((s) => (
                      <tr key={s.productId}>
                        <td>{s.code || '—'}</td>
                        <td><strong>{s.name}</strong></td>
                        <td>{formatCurrency(s.purchasePrice)}</td>
                        <td>{formatCurrency(s.currentSalePrice)}</td>
                        <td>{formatPercent(s.currentMarginPercent)}</td>
                        <td><strong>{formatCurrency(s.suggestedSalePrice)}</strong></td>
                        <td><span className="badge badge-up">{s.reason}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>
        )}

        {/* ================= IMPORTAÇÃO PDF & CONFERÊNCIA ================= */}
        {activeTab === 'imports' && (
          <div>
            <div className="page-header">
              <h2>Importação de Tabelas de Preços (PDF)</h2>
            </div>

            <div className="card">
              <h3 style={{ marginTop: 0 }}>1. Enviar PDF do Fornecedor (US-05 / US-06)</h3>
              <form className="form-grid" onSubmit={handleUploadPdf}>
                <div className="field">
                  <label>Fornecedor *</label>
                  <select
                    value={uploadSupplierId}
                    onChange={(e) => setUploadSupplierId(e.target.value)}
                    required
                  >
                    <option value="">Selecione...</option>
                    {suppliers.map((s) => (
                      <option key={s.id} value={s.id}>
                        {s.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Arquivo PDF *</label>
                  <input
                    type="file"
                    accept=".pdf,application/pdf"
                    onChange={(e) => setUploadFile(e.target.files?.[0] || null)}
                    required
                  />
                </div>

                <div>
                  <button className="btn" type="submit" disabled={uploading}>
                    <FileUp size={16} /> {uploading ? 'Extraindo...' : 'Enviar e Extrair'}
                  </button>
                </div>
              </form>
            </div>

            {/* Prévia e Conferência (US-07, US-08, US-09, US-10, US-11, US-13, US-14, US-16) */}
            {selectedImport && (
              <div className="card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
                  <div>
                    <h3 style={{ margin: 0 }}>
                      Conferência da Importação #{selectedImport.id} — {selectedImport.fileName}
                    </h3>
                    <small style={{ color: '#64748b' }}>
                      Fornecedor: <strong>{selectedImport.supplier.name}</strong> | Status:{' '}
                      <strong>{selectedImport.status}</strong> | Hash SHA-256:{' '}
                      <code>{selectedImport.fileHash.slice(0, 16)}...</code>
                    </small>
                  </div>

                  {selectedImport.status !== 'CONCLUIDA' &&
                    selectedImport.status !== 'CONCLUIDA_COM_PENDENCIAS' && (
                      <button className="btn btn-success" onClick={handleConfirmImport}>
                        <CheckCircle2 size={16} /> Concluir Importação e Salvar Histórico
                      </button>
                    )}
                </div>

                {selectedImport.extractionErrors && (
                  <div className="alert alert-warn">
                    <strong>Falha Parcial de Extração (US-16):</strong>
                    <pre style={{ margin: '6px 0 0', whiteSpace: 'pre-wrap', fontSize: '0.82rem' }}>
                      {selectedImport.extractionErrors}
                    </pre>
                  </div>
                )}

                <table>
                  <thead>
                    <tr>
                      <th>Ref.</th>
                      <th>Descrição (PDF)</th>
                      <th>Unid/Emb</th>
                      <th>Qtd</th>
                      <th>Preço Anterior</th>
                      <th>Preço Atual</th>
                      <th>Diferença</th>
                      <th>Variação %</th>
                      <th>Status</th>
                      <th>Produto Interno Associado (US-09/US-10)</th>
                    </tr>
                  </thead>
                  <tbody>
                    {selectedImport.items.map((item) => {
                      const meta = getClassificationMeta(item.classification);
                      const isLocked =
                        selectedImport.status === 'CONCLUIDA' ||
                        selectedImport.status === 'CONCLUIDA_COM_PENDENCIAS';
                      return (
                        <tr key={item.id}>
                          <td><code>{item.supplierRef}</code></td>
                          <td>
                            {item.description}
                            {item.invalidReason && (
                              <div style={{ color: '#b45309', fontSize: '0.78rem' }}>
                                ⚠ {item.invalidReason}
                              </div>
                            )}
                          </td>
                          <td>{item.unit} / {item.packaging}</td>
                          <td>{item.quantity}</td>
                          <td>{formatCurrency(item.previousPrice)}</td>
                          <td><strong>{formatCurrency(item.unitPrice)}</strong></td>
                          <td>{formatCurrency(item.priceDifference)}</td>
                          <td>{formatPercent(item.variationPercent)}</td>
                          <td>
                            <span className={`badge ${meta.badgeClass}`}>
                              {meta.symbol} {meta.label}
                            </span>
                          </td>
                          <td>
                            {isLocked ? (
                              <span>{item.product ? `${item.product.code} - ${item.product.name}` : 'Não associado'}</span>
                            ) : (
                              <select
                                value={item.product?.id || ''}
                                onChange={(e) => handleAssociateItem(item.id, e.target.value)}
                                style={{ maxWidth: 230 }}
                              >
                                <option value="">-- Selecionar produto --</option>
                                {products.map((p) => (
                                  <option key={p.id} value={p.id}>
                                    {p.code ? `[${p.code}] ` : ''}{p.name} ({p.unit})
                                  </option>
                                ))}
                              </select>
                            )}
                            {item.associationStatus === 'ASSOCIADO_AUTO' && (
                              <div style={{ fontSize: '0.74rem', color: '#15803d' }}>✓ Auto-associado</div>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            )}

            {/* Lista de importações anteriores */}
            <div className="card">
              <h3 style={{ marginTop: 0 }}>Histórico de Importações Enviadas</h3>
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Data</th>
                    <th>Fornecedor</th>
                    <th>Arquivo</th>
                    <th>Itens</th>
                    <th>Válidos</th>
                    <th>Pendentes</th>
                    <th>Status</th>
                    <th>Ação</th>
                  </tr>
                </thead>
                <tbody>
                  {imports.map((imp) => (
                    <tr key={imp.id}>
                      <td>#{imp.id}</td>
                      <td>{new Date(imp.importDate).toLocaleString('pt-BR')}</td>
                      <td>{imp.supplier.name}</td>
                      <td>{imp.fileName}</td>
                      <td>{imp.totalItems}</td>
                      <td>{imp.validItemsCount}</td>
                      <td>{imp.pendingItemsCount}</td>
                      <td><strong>{imp.status}</strong></td>
                      <td>
                        <button
                          className="btn btn-secondary btn-sm"
                          onClick={() => api.getImport(imp.id).then(setSelectedImport)}
                        >
                          Abrir
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ================= HISTÓRICO & GRÁFICOS ================= */}
        {activeTab === 'history' && (
          <div>
            <div className="page-header">
              <h2>Histórico Cronológico e Evolução de Preços (US-15 / US-20)</h2>
            </div>

            <div className="card">
              <div className="form-grid">
                <div className="field">
                  <label>Filtrar por Produto</label>
                  <select value={histProductId} onChange={(e) => setHistProductId(e.target.value)}>
                    <option value="">Todos os produtos</option>
                    {products.map((p) => (
                      <option key={p.id} value={p.id}>
                        {p.code ? `[${p.code}] ` : ''}{p.name}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Filtrar por Fornecedor</label>
                  <select value={histSupplierId} onChange={(e) => setHistSupplierId(e.target.value)}>
                    <option value="">Todos os fornecedores</option>
                    {suppliers.map((s) => (
                      <option key={s.id} value={s.id}>{s.name}</option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Filtrar por Importação (ID)</label>
                  <input
                    type="number"
                    placeholder="Ex: 1"
                    value={histImportId}
                    onChange={(e) => setHistImportId(e.target.value)}
                  />
                </div>

                <div>
                  <button className="btn" onClick={loadHistory}>Consultar Histórico</button>
                </div>
              </div>
            </div>

            {/* US-20: Gráfico SVG de evolução quando um produto específico está filtrado e tem >= 2 pontos */}
            {histProductId && historyRecords.length >= 2 && (
              <div className="card">
                <h3 style={{ marginTop: 0 }}>Gráfico de Evolução de Preço de Compra (US-20)</h3>
                <PriceEvolutionChart records={historyRecords} />
              </div>
            )}

            <div className="card">
              <table>
                <thead>
                  <tr>
                    <th>Data/Hora</th>
                    <th>Importação</th>
                    <th>Produto</th>
                    <th>Fornecedor</th>
                    <th>Emb.</th>
                    <th>Preço Anterior</th>
                    <th>Preço Atual</th>
                    <th>Diferença</th>
                    <th>Variação %</th>
                    <th>Classificação</th>
                  </tr>
                </thead>
                <tbody>
                  {historyRecords.length === 0 ? (
                    <tr>
                      <td colSpan={10} style={{ textAlign: 'center', color: '#64748b' }}>
                        Nenhum registro encontrado no histórico.
                      </td>
                    </tr>
                  ) : (
                    historyRecords.map((h) => {
                      const meta = getClassificationMeta(h.classification);
                      return (
                        <tr key={h.id}>
                          <td>{new Date(h.recordedAt).toLocaleString('pt-BR')}</td>
                          <td>#{h.pdfImport?.id} ({h.pdfImport?.fileName})</td>
                          <td><strong>{h.product?.name}</strong></td>
                          <td>{h.supplier?.name}</td>
                          <td>{h.unit}/{h.packaging}</td>
                          <td>{formatCurrency(h.previousPrice)}</td>
                          <td><strong>{formatCurrency(h.currentPrice)}</strong></td>
                          <td>{formatCurrency(h.priceDifference)}</td>
                          <td>{formatPercent(h.variationPercent)}</td>
                          <td>
                            <span className={`badge ${meta.badgeClass}`}>
                              {meta.symbol} {meta.label}
                            </span>
                          </td>
                        </tr>
                      );
                    })
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ================= PRODUTOS ================= */}
        {activeTab === 'products' && (
          <div>
            <div className="page-header">
              <h2>Catálogo de Produtos (US-01 / US-02)</h2>
            </div>

            <div className="card">
              <h3 style={{ marginTop: 0 }}>
                {editingProduct ? `Editando Produto #${editingProduct.id}` : 'Cadastrar Novo Produto'}
              </h3>
              <form className="form-grid" onSubmit={handleSaveProduct}>
                <div className="field">
                  <label>Código</label>
                  <input
                    value={prodForm.code}
                    onChange={(e) => setProdForm({ ...prodForm, code: e.target.value })}
                    placeholder="PRD-007"
                  />
                </div>
                <div className="field">
                  <label>Nome *</label>
                  <input
                    value={prodForm.name}
                    onChange={(e) => setProdForm({ ...prodForm, name: e.target.value })}
                    required
                  />
                </div>
                <div className="field">
                  <label>Categoria</label>
                  <input
                    value={prodForm.category}
                    onChange={(e) => setProdForm({ ...prodForm, category: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Unidade</label>
                  <input
                    value={prodForm.unit}
                    onChange={(e) => setProdForm({ ...prodForm, unit: e.target.value })}
                    placeholder="UN, PCT, CX"
                  />
                </div>
                <div className="field">
                  <label>Preço Compra (R$)</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    value={prodForm.purchasePrice ?? ''}
                    onChange={(e) =>
                      setProdForm({
                        ...prodForm,
                        purchasePrice: e.target.value ? Number(e.target.value) : null,
                      })
                    }
                  />
                </div>
                <div className="field">
                  <label>Preço Venda (R$) *</label>
                  <input
                    type="number"
                    step="0.01"
                    min="0"
                    required
                    value={prodForm.salePrice}
                    onChange={(e) => setProdForm({ ...prodForm, salePrice: Number(e.target.value) })}
                  />
                </div>
                <div className="field">
                  <label>Estoque Atual</label>
                  <input
                    type="number"
                    value={prodForm.currentStock}
                    onChange={(e) => setProdForm({ ...prodForm, currentStock: Number(e.target.value) })}
                  />
                </div>
                <div className="field">
                  <label>Estoque Mínimo</label>
                  <input
                    type="number"
                    value={prodForm.minStock}
                    onChange={(e) => setProdForm({ ...prodForm, minStock: Number(e.target.value) })}
                  />
                </div>
                <div style={{ display: 'flex', gap: 8 }}>
                  <button className="btn" type="submit">
                    {editingProduct ? 'Salvar Alterações' : 'Cadastrar'}
                  </button>
                  {editingProduct && (
                    <button
                      type="button"
                      className="btn btn-secondary"
                      onClick={() => {
                        setEditingProduct(null);
                        setProdForm({
                          code: '',
                          name: '',
                          category: '',
                          unit: 'UN',
                          purchasePrice: null,
                          salePrice: 0,
                          currentStock: 0,
                          minStock: 0,
                          active: true,
                        });
                      }}
                    >
                      Cancelar
                    </button>
                  )}
                </div>
              </form>
            </div>

            <div className="card">
              <div style={{ marginBottom: 12 }}>
                <input
                  style={{ width: '100%', maxWidth: 400 }}
                  placeholder="Buscar produto por nome ou código..."
                  value={productSearch}
                  onChange={(e) => handleSearchProducts(e.target.value)}
                />
              </div>

              <table>
                <thead>
                  <tr>
                    <th>Código</th>
                    <th>Nome</th>
                    <th>Categoria</th>
                    <th>Unid.</th>
                    <th>Compra</th>
                    <th>Venda</th>
                    <th>Estoque (Atual/Mín)</th>
                    <th>Status</th>
                    <th>Ações</th>
                  </tr>
                </thead>
                <tbody>
                  {products.map((p) => (
                    <tr key={p.id}>
                      <td><code>{p.code || '—'}</code></td>
                      <td><strong>{p.name}</strong></td>
                      <td>{p.category || '—'}</td>
                      <td>{p.unit}</td>
                      <td>{formatCurrency(p.purchasePrice)}</td>
                      <td>{formatCurrency(p.salePrice)}</td>
                      <td>{p.currentStock} / {p.minStock}</td>
                      <td>{p.active ? 'Ativo' : 'Inativo'}</td>
                      <td>
                        <button className="btn btn-secondary btn-sm" onClick={() => startEditProduct(p)}>
                          Editar
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ================= FORNECEDORES ================= */}
        {activeTab === 'suppliers' && (
          <div>
            <div className="page-header">
              <h2>Fornecedores (US-03 / US-04)</h2>
            </div>

            <div className="card">
              <h3 style={{ marginTop: 0 }}>Cadastrar Fornecedor</h3>
              <form className="form-grid" onSubmit={handleCreateSupplier}>
                <div className="field">
                  <label>Nome *</label>
                  <input
                    required
                    value={supForm.name}
                    onChange={(e) => setSupForm({ ...supForm, name: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>CNPJ</label>
                  <input
                    value={supForm.cnpj}
                    onChange={(e) => setSupForm({ ...supForm, cnpj: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>Contato / Telefone</label>
                  <input
                    value={supForm.contact}
                    onChange={(e) => setSupForm({ ...supForm, contact: e.target.value })}
                  />
                </div>
                <div className="field">
                  <label>E-mail</label>
                  <input
                    type="email"
                    value={supForm.email}
                    onChange={(e) => setSupForm({ ...supForm, email: e.target.value })}
                  />
                </div>
                <div>
                  <button className="btn" type="submit">Cadastrar Fornecedor</button>
                </div>
              </form>
            </div>

            <div className="card">
              <table>
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Nome</th>
                    <th>CNPJ</th>
                    <th>Contato</th>
                    <th>E-mail</th>
                  </tr>
                </thead>
                <tbody>
                  {suppliers.map((s) => (
                    <tr key={s.id}>
                      <td>#{s.id}</td>
                      <td><strong>{s.name}</strong></td>
                      <td>{s.cnpj || '—'}</td>
                      <td>{s.contact || '—'}</td>
                      <td>{s.email || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}

        {/* ================= LOGS ================= */}
        {activeTab === 'logs' && (
          <div>
            <div className="page-header">
              <h2>Logs de Rastreabilidade de Importação (US-17)</h2>
            </div>

            <div className="card">
              <div className="form-grid" style={{ maxWidth: 420 }}>
                <div className="field">
                  <label>Filtrar por ID da Importação</label>
                  <input
                    type="number"
                    placeholder="Todas"
                    value={logImportFilter}
                    onChange={(e) => setLogImportFilter(e.target.value)}
                  />
                </div>
                <div>
                  <button className="btn" onClick={() => loadLogs(logImportFilter)}>Filtrar Logs</button>
                </div>
              </div>
            </div>

            <div className="card">
              <table>
                <thead>
                  <tr>
                    <th>Data/Hora</th>
                    <th>Importação</th>
                    <th>Fornecedor</th>
                    <th>Arquivo</th>
                    <th>Nível</th>
                    <th>Evento</th>
                    <th>Mensagem</th>
                  </tr>
                </thead>
                <tbody>
                  {logs.map((l) => (
                    <tr key={l.id}>
                      <td>{new Date(l.timestamp).toLocaleString('pt-BR')}</td>
                      <td>{l.importId ? `#${l.importId}` : '—'}</td>
                      <td>{l.supplierName || '—'}</td>
                      <td>{l.fileName || '—'}</td>
                      <td><strong>{l.level}</strong></td>
                      <td><code>{l.eventType}</code></td>
                      <td>{l.message}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}

function PriceEvolutionChart({ records }: { records: PriceHistoryRecord[] }) {
  const width = 720;
  const height = 220;
  const pad = 40;

  const prices = records.map((r) => r.currentPrice);
  const minP = Math.min(...prices) * 0.95;
  const maxP = Math.max(...prices) * 1.05 || 1;

  const points = records.map((r, idx) => {
    const x = pad + (idx / Math.max(1, records.length - 1)) * (width - pad * 2);
    const y = height - pad - ((r.currentPrice - minP) / Math.max(0.01, maxP - minP)) * (height - pad * 2);
    return { x, y, price: r.currentPrice, date: new Date(r.recordedAt).toLocaleDateString('pt-BR') };
  });

  const polyline = points.map((p) => `${p.x},${p.y}`).join(' ');

  return (
    <div className="chart-box">
      <svg width={width} height={height} style={{ background: '#f8fafc', borderRadius: 8 }}>
        <polyline fill="none" stroke="#2563eb" strokeWidth="3" points={polyline} />
        {points.map((p, i) => (
          <g key={i}>
            <circle cx={p.x} cy={p.y} r="5" fill="#1e3a8a" />
            <text x={p.x} y={p.y - 10} textAnchor="middle" fontSize="11" fill="#0f172a">
              {formatCurrency(p.price)}
            </text>
            <text x={p.x} y={height - 12} textAnchor="middle" fontSize="10" fill="#64748b">
              {p.date}
            </text>
          </g>
        ))}
      </svg>
    </div>
  );
}
