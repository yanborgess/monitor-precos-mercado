package br.edu.uniesp.devops.smp.service;

import br.edu.uniesp.devops.smp.model.*;
import br.edu.uniesp.devops.smp.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

@Service
public class PdfImportService {

    private final PdfImportRepository importRepository;
    private final ImportedItemRepository itemRepository;
    private final SupplierRepository supplierRepository;
    private final ProductRepository productRepository;
    private final PriceHistoryRepository historyRepository;
    private final ImportLogRepository logRepository;
    private final PdfParserService parserService;
    private final AssociationService associationService;
    private final PriceComparisonService comparisonService;

    public PdfImportService(PdfImportRepository importRepository,
                            ImportedItemRepository itemRepository,
                            SupplierRepository supplierRepository,
                            ProductRepository productRepository,
                            PriceHistoryRepository historyRepository,
                            ImportLogRepository logRepository,
                            PdfParserService parserService,
                            AssociationService associationService,
                            PriceComparisonService comparisonService) {
        this.importRepository = importRepository;
        this.itemRepository = itemRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.historyRepository = historyRepository;
        this.logRepository = logRepository;
        this.parserService = parserService;
        this.associationService = associationService;
        this.comparisonService = comparisonService;
    }

    /**
     * US-05, US-06, US-07, US-08, US-10, US-16, US-17:
     * Recebe o PDF, valida tipo e duplicidade por SHA-256, extrai itens para prévia sem gravar no histórico.
     */
    @Transactional
    public PdfImport uploadAndExtract(Long supplierId, MultipartFile file) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));

        if (file == null || file.isEmpty()) {
            logRepository.save(new ImportLog(null, "N/A", supplier.getName(), "ERROR", "ERRO", "Nenhum arquivo enviado."));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um arquivo PDF para importar.");
        }

        String fileName = file.getOriginalFilename() != null ? file.getOriginalFilename() : "arquivo.pdf";
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            logRepository.save(new ImportLog(null, fileName, supplier.getName(), "ERROR", "ERRO", "Falha ao ler bytes do arquivo."));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler o arquivo enviado.");
        }

        // US-05: Rejeitar arquivos que não são PDF
        boolean isPdfExtension = fileName.toLowerCase().endsWith(".pdf");
        boolean hasPdfMagicHeader = bytes.length >= 4
                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
        if (!isPdfExtension || !hasPdfMagicHeader) {
            logRepository.save(new ImportLog(null, fileName, supplier.getName(), "ERROR", "ERRO",
                    "Arquivo rejeitado: formato inválido (não é PDF)."));
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Arquivo inválido. Apenas arquivos PDF reais (.pdf) são aceitos.");
        }

        // US-06: Impedir reimportação duplicada por hash SHA-256 e fornecedor
        String hash = computeSha256(bytes);
        Optional<PdfImport> duplicate = importRepository.findFirstBySupplierIdAndFileHash(supplier.getId(), hash);
        if (duplicate.isPresent()) {
            logRepository.save(new ImportLog(duplicate.get().getId(), fileName, supplier.getName(), "WARN", "DUPLICIDADE",
                    "Tentativa bloqueada de reimportação duplicada (SHA-256: " + hash.substring(0, 12) + "...)."));
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Este arquivo PDF já foi importado anteriormente para o fornecedor " + supplier.getName()
                            + " (Importação #" + duplicate.get().getId() + ").");
        }

        PdfImport pdfImport = new PdfImport();
        pdfImport.setSupplier(supplier);
        pdfImport.setFileName(fileName);
        pdfImport.setFileHash(hash);
        pdfImport.setImportDate(LocalDateTime.now());
        pdfImport.setStatus(ImportStatus.AGUARDANDO_CONFIRMACAO);
        pdfImport = importRepository.save(pdfImport);

        logRepository.save(new ImportLog(pdfImport.getId(), fileName, supplier.getName(), "INFO", "INICIO",
                "Iniciada extração do PDF para o fornecedor " + supplier.getName() + "."));

        PdfParserService.ParseOutcome outcome;
        try {
            outcome = parserService.parsePdfBytes(bytes);
        } catch (IOException e) {
            pdfImport.setStatus(ImportStatus.ERRO);
            pdfImport.setExtractionErrors("Erro crítico ao abrir PDF: " + e.getMessage());
            importRepository.save(pdfImport);
            logRepository.save(new ImportLog(pdfImport.getId(), fileName, supplier.getName(), "ERROR", "ERRO",
                    "Falha crítica ao processar PDF: " + e.getMessage()));
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Erro ao extrair conteúdo do PDF.");
        }

        int validCount = 0;
        int pendingCount = 0;

        for (ImportedItem item : outcome.items()) {
            item.setPdfImport(pdfImport);
            associationService.tryAutoAssociate(supplier, item);

            boolean isAssociated = item.getProduct() != null;
            boolean isValidPrice = Boolean.TRUE.equals(item.getValidPrice());

            // Calcula prévia de comparação (sem gravar no histórico!)
            BigDecimal lastValidPrice = null;
            if (isAssociated) {
                lastValidPrice = historyRepository
                        .findFirstByProductIdAndSupplierIdAndUnitIgnoreCaseAndPackagingIgnoreCaseOrderByRecordedAtDescIdDesc(
                                item.getProduct().getId(), supplier.getId(), item.getUnit(), item.getPackaging())
                        .map(PriceHistory::getCurrentPrice)
                        .orElse(null);
            }

            PriceComparisonService.ComparisonResult cmp = comparisonService.evaluate(
                    item.getUnitPrice(), lastValidPrice, isAssociated);
            item.setClassification(cmp.classification());
            item.setPreviousPrice(cmp.previousPrice());
            item.setPriceDifference(cmp.priceDifference());
            item.setVariationPercent(cmp.variationPercent());

            if (isAssociated && isValidPrice) {
                validCount++;
            } else {
                pendingCount++;
            }
            pdfImport.getItems().add(item);
        }

        pdfImport.setTotalItems(outcome.items().size());
        pdfImport.setValidItemsCount(validCount);
        pdfImport.setPendingItemsCount(pendingCount);
        pdfImport.setExtractionErrorCount(outcome.errors().size());

        if (!outcome.errors().isEmpty()) {
            pdfImport.setStatus(ImportStatus.FALHA_PARCIAL);
            pdfImport.setExtractionErrors(String.join("\n", outcome.errors()));
            logRepository.save(new ImportLog(pdfImport.getId(), fileName, supplier.getName(), "WARN", "FALHA_PARCIAL",
                    "Extração concluída com " + outcome.errors().size() + " erro(s) de linha e "
                            + outcome.items().size() + " item(ns) extraído(s)."));
        } else {
            pdfImport.setStatus(ImportStatus.AGUARDANDO_CONFIRMACAO);
            logRepository.save(new ImportLog(pdfImport.getId(), fileName, supplier.getName(), "INFO", "EXTRACAO",
                    "Extração concluída com sucesso: " + outcome.items().size() + " item(ns) prontos para conferência."));
        }

        return importRepository.save(pdfImport);
    }

    /**
     * US-09: Associar manualmente item do fornecedor a produto interno e salvar vínculo futuro.
     */
    @Transactional
    public PdfImport associateItemManually(Long importId, Long itemId, Long productId, BigDecimal correctedPrice, boolean saveMapping) {
        PdfImport pdfImport = importRepository.findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Importação não encontrada."));

        ImportedItem item = pdfImport.getItems().stream()
                .filter(i -> i.getId().equals(itemId))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado na importação."));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto interno não encontrado."));

        item.setProduct(product);
        item.setAssociationStatus(AssociationStatus.ASSOCIADO_MANUAL);

        if (correctedPrice != null) {
            item.setUnitPrice(correctedPrice);
            if (correctedPrice.compareTo(BigDecimal.ZERO) > 0) {
                item.setValidPrice(true);
                item.setInvalidReason(null);
            } else {
                item.setValidPrice(false);
                item.setInvalidReason("Preço zerado ou negativo");
            }
        }

        if (saveMapping) {
            associationService.savePersistentMapping(
                    pdfImport.getSupplier(),
                    item.getSupplierRef(),
                    item.getUnit(),
                    item.getPackaging(),
                    product
            );
        }

        // Recalcula prévia de comparação do item
        BigDecimal lastValidPrice = historyRepository
                .findFirstByProductIdAndSupplierIdAndUnitIgnoreCaseAndPackagingIgnoreCaseOrderByRecordedAtDescIdDesc(
                        product.getId(), pdfImport.getSupplier().getId(), item.getUnit(), item.getPackaging())
                .map(PriceHistory::getCurrentPrice)
                .orElse(null);

        PriceComparisonService.ComparisonResult cmp = comparisonService.evaluate(
                item.getUnitPrice(), lastValidPrice, true);
        item.setClassification(cmp.classification());
        item.setPreviousPrice(cmp.previousPrice());
        item.setPriceDifference(cmp.priceDifference());
        item.setVariationPercent(cmp.variationPercent());

        recalculateImportCounters(pdfImport);
        return importRepository.save(pdfImport);
    }

    /**
     * US-11, US-12, US-13, US-14:
     * Conclui a importação preservando todo o histórico anterior e ignorando itens pendentes/inválidos.
     */
    @Transactional
    public PdfImport confirmImport(Long importId) {
        PdfImport pdfImport = importRepository.findById(importId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Importação não encontrada."));

        if (pdfImport.getStatus() == ImportStatus.CONCLUIDA || pdfImport.getStatus() == ImportStatus.CONCLUIDA_COM_PENDENCIAS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Esta importação já foi concluída anteriormente.");
        }

        Supplier supplier = pdfImport.getSupplier();
        LocalDateTime now = LocalDateTime.now();
        int recordedCount = 0;
        int pendingCount = 0;

        for (ImportedItem item : pdfImport.getItems()) {
            boolean isAssociated = item.getProduct() != null;
            boolean isValidPrice = Boolean.TRUE.equals(item.getValidPrice())
                    && item.getUnitPrice() != null
                    && item.getUnitPrice().compareTo(BigDecimal.ZERO) > 0;

            if (!isAssociated || !isValidPrice) {
                item.setClassification(PriceClassification.PENDENTE);
                pendingCount++;
                continue;
            }

            Product product = item.getProduct();
            BigDecimal lastValidPrice = historyRepository
                    .findFirstByProductIdAndSupplierIdAndUnitIgnoreCaseAndPackagingIgnoreCaseOrderByRecordedAtDescIdDesc(
                            product.getId(), supplier.getId(), item.getUnit(), item.getPackaging())
                    .map(PriceHistory::getCurrentPrice)
                    .orElse(null);

            PriceComparisonService.ComparisonResult cmp = comparisonService.evaluate(
                    item.getUnitPrice(), lastValidPrice, true);

            item.setClassification(cmp.classification());
            item.setPreviousPrice(cmp.previousPrice());
            item.setPriceDifference(cmp.priceDifference());
            item.setVariationPercent(cmp.variationPercent());

            // US-11: Nunca sobrescreve histórico anterior; insere novo registro cronológico
            PriceHistory history = new PriceHistory();
            history.setProduct(product);
            history.setSupplier(supplier);
            history.setPdfImport(pdfImport);
            history.setSupplierRef(item.getSupplierRef());
            history.setUnit(item.getUnit());
            history.setPackaging(item.getPackaging());
            history.setPreviousPrice(cmp.previousPrice());
            history.setCurrentPrice(cmp.currentPrice());
            history.setPriceDifference(cmp.priceDifference());
            history.setVariationPercent(cmp.variationPercent());
            history.setClassification(cmp.classification());
            history.setRecordedAt(now);
            historyRepository.save(history);

            // Atualiza preço de compra atual do produto
            product.setPurchasePrice(cmp.currentPrice());
            productRepository.save(product);
            recordedCount++;
        }

        pdfImport.setConfirmedDate(now);
        pdfImport.setValidItemsCount(recordedCount);
        pdfImport.setPendingItemsCount(pendingCount);

        if (pendingCount > 0 || (pdfImport.getExtractionErrorCount() != null && pdfImport.getExtractionErrorCount() > 0)) {
            pdfImport.setStatus(ImportStatus.CONCLUIDA_COM_PENDENCIAS);
        } else {
            pdfImport.setStatus(ImportStatus.CONCLUIDA);
        }

        logRepository.save(new ImportLog(pdfImport.getId(), pdfImport.getFileName(), supplier.getName(), "INFO", "CONCLUIDA",
                "Importação concluída: " + recordedCount + " preço(s) gravado(s) no histórico, "
                        + pendingCount + " item(ns) mantido(s) como PENDENTE."));

        return importRepository.save(pdfImport);
    }

    private void recalculateImportCounters(PdfImport pdfImport) {
        int valid = 0;
        int pending = 0;
        for (ImportedItem item : pdfImport.getItems()) {
            boolean ok = item.getProduct() != null
                    && Boolean.TRUE.equals(item.getValidPrice())
                    && item.getUnitPrice() != null
                    && item.getUnitPrice().compareTo(BigDecimal.ZERO) > 0;
            if (ok) valid++;
            else pending++;
        }
        pdfImport.setValidItemsCount(valid);
        pdfImport.setPendingItemsCount(pending);
    }

    public List<PdfImport> listAll() {
        return importRepository.findAllByOrderByImportDateDesc();
    }

    public PdfImport getById(Long id) {
        return importRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Importação não encontrada."));
    }

    public String computeSha256(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 não disponível", e);
        }
    }
}
