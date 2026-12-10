package br.edu.uniesp.devops.smp.controller;

import br.edu.uniesp.devops.smp.model.PriceHistory;
import br.edu.uniesp.devops.smp.repository.PriceHistoryRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/history")
@CrossOrigin(origins = "*")
public class HistoryController {

    private final PriceHistoryRepository historyRepository;

    public HistoryController(PriceHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public List<PriceHistory> queryHistory(@RequestParam(required = false) Long productId,
                                           @RequestParam(required = false) Long supplierId,
                                           @RequestParam(required = false) Long importId) {
        return historyRepository.findChronologicalHistory(productId, supplierId, importId);
    }
}
