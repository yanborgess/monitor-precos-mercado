package br.edu.uniesp.devops.smp.repository;

import br.edu.uniesp.devops.smp.model.SupplierProductMapping;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SupplierProductMappingRepository extends JpaRepository<SupplierProductMapping, Long> {
    Optional<SupplierProductMapping> findBySupplierIdAndSupplierRefIgnoreCaseAndUnitIgnoreCaseAndPackagingIgnoreCase(
            Long supplierId, String supplierRef, String unit, String packaging);
}
