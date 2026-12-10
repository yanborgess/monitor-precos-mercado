package br.edu.uniesp.devops.smp.service;

import br.edu.uniesp.devops.smp.model.ImportedItem;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * US-05, US-07, US-08, US-16, US-21:
 * Extrai itens de PDFs de fornecedores com suporte a múltiplos layouts (delimitado por |, ; ou colunas tabulares)
 * e registra falhas parciais de linha sem abortar o processamento válido.
 */
@Service
public class PdfParserService {

    public record ParseOutcome(
            List<ImportedItem> items,
            List<String> errors
    ) {}

    private static final Pattern PIPE_OR_SEMICOLON_PATTERN = Pattern.compile(
            "^\\s*([^|;]+?)\\s*[|;]\\s*([^|;]+?)\\s*[|;]\\s*([^|;]+?)\\s*[|;]\\s*([^|;]*?)\\s*[|;]\\s*([^|;]*?)\\s*$"
    );

    private static final Pattern COMPACT_PIPE_PATTERN = Pattern.compile(
            "^\\s*([^|;]+?)\\s*[|;]\\s*([^|;]+?)\\s*[|;]\\s*([^|;]+?)\\s*[|;]\\s*([^|;]*?)\\s*$"
    );

    public ParseOutcome parsePdfBytes(byte[] pdfBytes) throws IOException {
        String rawText;
        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            rawText = stripper.getText(document);
        }

        return parseExtractedText(rawText);
    }

    public ParseOutcome parseExtractedText(String rawText) {
        List<ImportedItem> items = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        if (rawText == null || rawText.isBlank()) {
            errors.add("O PDF não contém texto legível extraível.");
            return new ParseOutcome(items, errors);
        }

        String[] lines = rawText.split("\\r?\\n");
        int lineNum = 0;

        for (String rawLine : lines) {
            lineNum++;
            String line = rawLine.trim();
            if (line.isEmpty() || isHeaderOrFooter(line)) {
                continue;
            }

            // Layout 1: REF | DESCRICAO | UN/EMB | QTD | PRECO (5 colunas)
            Matcher m5 = PIPE_OR_SEMICOLON_PATTERN.matcher(line);
            if (m5.matches()) {
                parseStructuredMatch(lineNum, m5.group(1), m5.group(2), m5.group(3), m5.group(4), m5.group(5), items, errors);
                continue;
            }

            // Layout 2: REF | DESCRICAO | UN | PRECO (4 colunas)
            Matcher m4 = COMPACT_PIPE_PATTERN.matcher(line);
            if (m4.matches()) {
                parseStructuredMatch(lineNum, m4.group(1), m4.group(2), m4.group(3), "1", m4.group(4), items, errors);
                continue;
            }

            // Layout 3: Colunas separadas por 2+ espaços ou tabulação: REF   DESCRICAO   UN   QTD   PRECO
            String[] cols = line.split("\\s{2,}|\\t+");
            if (cols.length >= 4) {
                if (cols.length >= 5) {
                    parseStructuredMatch(lineNum, cols[0], cols[1], cols[2], cols[3], cols[4], items, errors);
                } else {
                    parseStructuredMatch(lineNum, cols[0], cols[1], cols[2], "1", cols[3], items, errors);
                }
                continue;
            }

            // Linha suspeita que parece item (começa com código ou contém R$) mas falhou no layout -> Falha parcial (US-16)
            if (line.matches("^[A-Za-z0-9-]{2,15}\\s+.*") || line.contains("R$") || line.contains("ERRO")) {
                errors.add("Linha " + lineNum + ": formato não reconhecido -> '" + line + "'");
            }
        }

        return new ParseOutcome(items, errors);
    }

    private void parseStructuredMatch(int lineNum, String ref, String desc, String unitPkg, String qtyStr, String priceStr,
                                      List<ImportedItem> items, List<String> errors) {
        String cleanRef = ref.trim();
        String cleanDesc = desc.trim();

        if (cleanDesc.isEmpty()) {
            errors.add("Linha " + lineNum + ": descrição vazia para referência '" + cleanRef + "'");
            return;
        }

        String unit = "UN";
        String packaging = "UN";
        String cleanUnitPkg = unitPkg.trim().toUpperCase();
        if (cleanUnitPkg.contains("/")) {
            String[] parts = cleanUnitPkg.split("/", 2);
            unit = parts[0].trim();
            packaging = parts[1].trim();
        } else if (cleanUnitPkg.contains(" ")) {
            String[] parts = cleanUnitPkg.split("\\s+", 2);
            unit = parts[0].trim();
            packaging = cleanUnitPkg;
        } else if (!cleanUnitPkg.isEmpty()) {
            unit = cleanUnitPkg;
            packaging = cleanUnitPkg;
        }

        BigDecimal qty = parseDecimal(qtyStr);
        if (qty == null) {
            qty = BigDecimal.ONE;
        }

        BigDecimal price = parseDecimal(priceStr);

        ImportedItem item = new ImportedItem();
        item.setLineNumber(lineNum);
        item.setSupplierRef(cleanRef);
        item.setDescription(cleanDesc);
        item.setUnit(unit);
        item.setPackaging(packaging);
        item.setQuantity(qty);
        item.setUnitPrice(price);

        // US-08: Preço zero ou ausente vira PENDENTE/INVÁLIDO
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            item.setValidPrice(false);
            item.setInvalidReason(price == null ? "Preço ausente ou ilegível" : "Preço zerado ou negativo");
        } else {
            item.setValidPrice(true);
        }

        items.add(item);
    }

    public BigDecimal parseDecimal(String raw) {
        if (raw == null) return null;
        String cleaned = raw.replace("R$", "")
                .replace("BRL", "")
                .trim();
        if (cleaned.isEmpty() || cleaned.equals("-") || cleaned.equalsIgnoreCase("N/A")) {
            return null;
        }
        // Formato brasileiro: 1.250,50 -> 1250.50
        if (cleaned.contains(",") && cleaned.contains(".")) {
            cleaned = cleaned.replace(".", "").replace(",", ".");
        } else if (cleaned.contains(",")) {
            cleaned = cleaned.replace(",", ".");
        }
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isHeaderOrFooter(String line) {
        String lower = line.toLowerCase();
        return lower.startsWith("tabela de pre")
                || lower.startsWith("fornecedor:")
                || lower.startsWith("cnpj:")
                || lower.startsWith("data:")
                || lower.startsWith("ref ")
                || lower.startsWith("ref|")
                || lower.startsWith("código")
                || lower.startsWith("codigo")
                || lower.startsWith("página ")
                || lower.startsWith("pagina ")
                || lower.matches("^[-=_]{4,}$");
    }
}
