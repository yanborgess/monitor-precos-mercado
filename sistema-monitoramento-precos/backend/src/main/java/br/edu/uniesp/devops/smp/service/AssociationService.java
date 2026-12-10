package br.edu.uniesp.devops.smp.service;

import br.edu.uniesp.devops.smp.model.AssociationStatus;
import br.edu.uniesp.devops.smp.model.ImportedItem;
import br.edu.uniesp.devops.smp.model.Product;
import br.edu.uniesp.devops.smp.model.Supplier;
import br.edu.uniesp.devops.smp.model.SupplierProductMapping;
import br.edu.uniesp.devops.smp.repository.ProductRepository;
import br.edu.uniesp.devops.smp.repository.SupplierProductMappingRepository;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.*;

@Service
public class AssociationService {

    private final SupplierProductMappingRepository mappingRepository;
    private final ProductRepository productRepository;

    public AssociationService(SupplierProductMappingRepository mappingRepository,
                              ProductRepository productRepository) {
        this.mappingRepository = mappingRepository;
        this.productRepository = productRepository;
    }

    /**
     * US-09 & US-10:
     * 1. Verifica vínculo salvo por (fornecedor + referência + unidade + embalagem).
     * 2. Caso não exista vínculo salvo, só associa automaticamente se houver alta segurança
     *    (código interno == referência do fornecedor, mesma unidade, e similaridade alta na descrição).
     * 3. Havendo dúvida ou descrição divergente, deixa como PENDENTE_ASSOCIACAO.
     */
    public void tryAutoAssociate(Supplier supplier, ImportedItem item) {
        String ref = safeTrim(item.getSupplierRef());
        String unit = normalizeUnit(item.getUnit());
        String pkg = normalizePackaging(item.getPackaging(), unit);

        item.setUnit(unit);
        item.setPackaging(pkg);

        if (!ref.isEmpty()) {
            Optional<SupplierProductMapping> existing = mappingRepository
                    .findBySupplierIdAndSupplierRefIgnoreCaseAndUnitIgnoreCaseAndPackagingIgnoreCase(
                            supplier.getId(), ref, unit, pkg);
            if (existing.isPresent()) {
                item.setProduct(existing.get().getProduct());
                item.setAssociationStatus(AssociationStatus.ASSOCIADO_AUTO);
                return;
            }
        }

        List<Product> products = productRepository.findAll();
        Product bestCandidate = null;
        double bestScore = 0.0;

        for (Product p : products) {
            if (Boolean.FALSE.equals(p.getActive())) continue;

            boolean codeMatches = !ref.isEmpty() && p.getCode() != null && p.getCode().trim().equalsIgnoreCase(ref);
            boolean unitMatches = normalizeUnit(p.getUnit()).equalsIgnoreCase(unit);
            double descSim = tokenSimilarity(item.getDescription(), p.getName());

            // Alta segurança: código bate + unidade bate + descrição similar (>= 0.65)
            // OU descrição quase idêntica (>= 0.90) + unidade bate
            if ((codeMatches && unitMatches && descSim >= 0.65) || (unitMatches && descSim >= 0.90)) {
                double score = descSim + (codeMatches ? 0.5 : 0.0);
                if (score > bestScore) {
                    bestScore = score;
                    bestCandidate = p;
                }
            }
        }

        if (bestCandidate != null) {
            item.setProduct(bestCandidate);
            item.setAssociationStatus(AssociationStatus.ASSOCIADO_AUTO);
        } else {
            item.setProduct(null);
            item.setAssociationStatus(AssociationStatus.PENDENTE_ASSOCIACAO);
        }
    }

    public void savePersistentMapping(Supplier supplier, String supplierRef, String unit, String packaging, Product product) {
        String ref = safeTrim(supplierRef);
        if (ref.isEmpty()) {
            ref = "DESC:" + normalizeText(product.getName());
        }
        String normUnit = normalizeUnit(unit);
        String normPkg = normalizePackaging(packaging, normUnit);

        SupplierProductMapping mapping = mappingRepository
                .findBySupplierIdAndSupplierRefIgnoreCaseAndUnitIgnoreCaseAndPackagingIgnoreCase(
                        supplier.getId(), ref, normUnit, normPkg)
                .orElseGet(SupplierProductMapping::new);

        mapping.setSupplier(supplier);
        mapping.setSupplierRef(ref);
        mapping.setUnit(normUnit);
        mapping.setPackaging(normPkg);
        mapping.setProduct(product);
        mappingRepository.save(mapping);
    }

    public String normalizeUnit(String unit) {
        if (unit == null || unit.isBlank()) return "UN";
        return unit.trim().toUpperCase(Locale.ROOT);
    }

    public String normalizePackaging(String packaging, String fallbackUnit) {
        if (packaging == null || packaging.isBlank()) {
            return normalizeUnit(fallbackUnit);
        }
        return packaging.trim().toUpperCase(Locale.ROOT);
    }

    private String safeTrim(String s) {
        return s == null ? "" : s.trim();
    }

    public double tokenSimilarity(String a, String b) {
        Set<String> tokensA = tokenize(a);
        Set<String> tokensB = tokenize(b);
        if (tokensA.isEmpty() || tokensB.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(tokensA);
        intersection.retainAll(tokensB);

        Set<String> union = new HashSet<>(tokensA);
        union.addAll(tokensB);

        return (double) intersection.size() / union.size();
    }

    private Set<String> tokenize(String text) {
        String norm = normalizeText(text);
        if (norm.isEmpty()) return Collections.emptySet();
        Set<String> set = new HashSet<>();
        for (String part : norm.split("\\s+")) {
            if (part.length() >= 2) {
                set.add(part);
            }
        }
        return set;
    }

    private String normalizeText(String input) {
        if (input == null) return "";
        String noAccents = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        return noAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9\\s]", " ")
                .trim();
    }
}
