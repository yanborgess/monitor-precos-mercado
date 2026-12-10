package br.edu.uniesp.devops.smp;

import br.edu.uniesp.devops.smp.model.*;
import br.edu.uniesp.devops.smp.repository.*;
import br.edu.uniesp.devops.smp.service.PdfImportService;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PdfImportWorkflowIntegrationTest {

    @Autowired private PdfImportService importService;
    @Autowired private ProductRepository productRepository;
    @Autowired private SupplierRepository supplierRepository;
    @Autowired private PriceHistoryRepository historyRepository;

    private Supplier supplier;
    private Product prodArroz;
    private Product prodFeijao;

    @BeforeEach
    void setup() {
        supplier = new Supplier();
        supplier.setName("Fornecedor Teste Ltda");
        supplier = supplierRepository.save(supplier);

        prodArroz = new Product();
        prodArroz.setCode("PRD-001");
        prodArroz.setName("Arroz Branco Tipo 1 5kg");
        prodArroz.setUnit("PCT");
        prodArroz.setSalePrice(new BigDecimal("30.00"));
        prodArroz = productRepository.save(prodArroz);

        prodFeijao = new Product();
        prodFeijao.setCode("PRD-002");
        prodFeijao.setName("Feijao Carioca 1kg");
        prodFeijao.setUnit("PCT");
        prodFeijao.setSalePrice(new BigDecimal("10.00"));
        prodFeijao = productRepository.save(prodFeijao);
    }

    @Test
    void deveRejeitarArquivoNaoPdf() {
        MockMultipartFile txtFile = new MockMultipartFile(
                "file", "tabela.txt", "text/plain", "PRD-001 | Arroz | PCT | 1 | 20.00".getBytes());

        assertThrows(ResponseStatusException.class, () ->
                importService.uploadAndExtract(supplier.getId(), txtFile));
    }

    @Test
    void deveBloquearReimportacaoDuplicadaPorHashESalvarHistoricoSemSobrescrever() throws Exception {
        byte[] pdfJan = buildSimplePdf(List.of(
                "PRD-001 | Arroz Branco Tipo 1 5kg | PCT | 10 | 20,00",
                "REF-DESC | Item Desconhecido Novo | PCT | 5 | 7,00",
                "PRD-002 | Feijao Carioca 1kg | PCT | 10 | 0,00"
        ));

        MockMultipartFile fileJan = new MockMultipartFile("file", "jan.pdf", "application/pdf", pdfJan);
        PdfImport imp1 = importService.uploadAndExtract(supplier.getId(), fileJan);

        assertEquals(3, imp1.getTotalItems());
        // Antes da confirmação, histórico deve estar vazio (US-07)
        assertEquals(0, historyRepository.count());

        // Bloqueia envio duplicado do mesmo arquivo (US-06)
        assertThrows(ResponseStatusException.class, () ->
                importService.uploadAndExtract(supplier.getId(), fileJan));

        // Associa manualmente o item desconhecido ao Feijão e salva vínculo (US-09)
        ImportedItem unknownItem = imp1.getItems().stream()
                .filter(i -> "REF-DESC".equals(i.getSupplierRef()))
                .findFirst().orElseThrow();
        importService.associateItemManually(imp1.getId(), unknownItem.getId(), prodFeijao.getId(), null, true);

        // Conclui importação 1 (US-11): item com preço 0,00 continua PENDENTE e não vai para o histórico (US-08)
        PdfImport confirmed1 = importService.confirmImport(imp1.getId());
        assertEquals(ImportStatus.CONCLUIDA_COM_PENDENCIAS, confirmed1.getStatus());
        assertEquals(2, historyRepository.count());

        // Segunda importação: Arroz subiu de 20,00 para 24,00 (+20%), Feijão (REF-DESC) auto-associado e caiu de 7,00 para 6,30 (-10%)
        byte[] pdfFev = buildSimplePdf(List.of(
                "PRD-001 | Arroz Branco Tipo 1 5kg | PCT | 10 | 24,00",
                "REF-DESC | Item Desconhecido Novo | PCT | 5 | 6,30"
        ));
        MockMultipartFile fileFev = new MockMultipartFile("file", "fev.pdf", "application/pdf", pdfFev);
        PdfImport imp2 = importService.uploadAndExtract(supplier.getId(), fileFev);
        PdfImport confirmed2 = importService.confirmImport(imp2.getId());

        // Histórico preservado: 2 registros de jan + 2 registros de fev = 4 registros (US-11)
        assertEquals(4, historyRepository.count());

        ImportedItem arrozFev = confirmed2.getItems().stream()
                .filter(i -> "PRD-001".equals(i.getSupplierRef()))
                .findFirst().orElseThrow();
        assertEquals(PriceClassification.AUMENTOU, arrozFev.getClassification());
        assertEquals(new BigDecimal("20.00"), arrozFev.getVariationPercent());

        ImportedItem feijaoFev = confirmed2.getItems().stream()
                .filter(i -> "REF-DESC".equals(i.getSupplierRef()))
                .findFirst().orElseThrow();
        assertEquals(AssociationStatus.ASSOCIADO_AUTO, feijaoFev.getAssociationStatus());
        assertEquals(PriceClassification.DIMINUIU, feijaoFev.getClassification());
        assertEquals(new BigDecimal("-10.00"), feijaoFev.getVariationPercent());
    }

    private byte[] buildSimplePdf(List<String> lines) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 10);
                cs.newLineAtOffset(40, 740);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -16);
                }
                cs.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
