package dev.nabi.expensemanager.service;

import dev.nabi.expensemanager.dto.TransactionFilter;
import dev.nabi.expensemanager.dto.TransactionRequest;
import dev.nabi.expensemanager.dto.TransactionResponse;
import dev.nabi.expensemanager.model.Transaction;
import dev.nabi.expensemanager.repository.TransactionRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class TransactionService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "date", "id");

    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    public List<TransactionResponse> search(TransactionFilter filter) {
        return repository.findAll(toSpecification(filter), NEWEST_FIRST).stream()
                .map(TransactionResponse::from)
                .toList();
    }

    public TransactionResponse get(Long id) {
        return TransactionResponse.from(find(id));
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction();
        apply(transaction, request);
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = find(id);
        apply(transaction, request);
        return TransactionResponse.from(repository.save(transaction));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Transaction find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction " + id + " does not exist"));
    }

    private void apply(Transaction target, TransactionRequest request) {
        if (request.category().getType() != request.type()) {
            throw new IllegalArgumentException("The category \"" + request.category().getLabel()
                    + "\" cannot be used for " + request.type().name().toLowerCase(Locale.ROOT) + " transactions");
        }
        target.setTitle(request.title().trim());
        target.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP));
        target.setType(request.type());
        target.setCategory(request.category());
        target.setDate(request.date());
        target.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
    }

    private Specification<Transaction> toSpecification(TransactionFilter filter) {
        Specification<Transaction> spec = (root, query, cb) -> cb.conjunction();
        if (filter.type() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("type"), filter.type()));
        }
        if (filter.category() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("category"), filter.category()));
        }
        if (filter.query() != null && !filter.query().isBlank()) {
            String pattern = "%" + filter.query().trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.like(cb.lower(root.get("title")), pattern));
        }
        if (filter.from() != null) {
            spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("date"), filter.from()));
        }
        if (filter.to() != null) {
            spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("date"), filter.to()));
        }
        return spec;
    }
}
