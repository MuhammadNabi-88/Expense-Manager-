package dev.nabi.expensemanager.web;

import dev.nabi.expensemanager.dto.CategoryInfo;
import dev.nabi.expensemanager.dto.TransactionFilter;
import dev.nabi.expensemanager.dto.TransactionRequest;
import dev.nabi.expensemanager.dto.TransactionResponse;
import dev.nabi.expensemanager.model.Category;
import dev.nabi.expensemanager.model.TransactionType;
import dev.nabi.expensemanager.service.TransactionService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @GetMapping("/transactions")
    public List<TransactionResponse> list(
            @RequestParam(name = "type", required = false) TransactionType type,
            @RequestParam(name = "category", required = false) Category category,
            @RequestParam(name = "q", required = false) String query,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.search(new TransactionFilter(type, category, query, from, to));
    }

    @GetMapping("/transactions/{id}")
    public TransactionResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/transactions/" + created.id())).body(created);
    }

    @PutMapping("/transactions/{id}")
    public TransactionResponse update(@PathVariable Long id, @Valid @RequestBody TransactionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categories")
    public List<CategoryInfo> categories() {
        return Arrays.stream(Category.values())
                .map(c -> new CategoryInfo(c.name(), c.getLabel(), c.getType()))
                .toList();
    }
}
