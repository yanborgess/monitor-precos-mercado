package br.edu.uniesp.devops.smp.repository;

import br.edu.uniesp.devops.smp.model.PriceHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {

    /**
     * US-12: Busca o último preço válido do mesmo produto, apresentação (unidade + embalagem) e fornecedor.
     */
    Optional<PriceHistory> findFirstByProductIdAndSupplierIdAndUnitIgnoreCaseAndPackagingIgnoreCaseOrderByRecordedAtDescIdDesc(
            Long productId, Long supplierId, String unit, String packaging);

    @Query("SELECT h FROM PriceHistory h WHERE " +
           "(:productId IS NULL OR h.product.id = :productId) AND " +
           "(:supplierId IS NULL OR h.supplier.id = :supplierId) AND " +
           "(:importId IS NULL OR h.pdfImport.id = :importId) " +
           "ORDER BY h.recordedAt ASC, h.id ASC")
    List<PriceHistory> findChronologicalHistory(
            @Param("productId") Long productId,
            @Param("supplierId") Long supplierId,
            @Param("importId") Long importId);
}
