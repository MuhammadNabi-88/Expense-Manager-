package dev.nabi.expensemanager.web;

import dev.nabi.expensemanager.dto.StatsResponse;
import dev.nabi.expensemanager.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsService service;

    public StatsController(StatsService service) {
        this.service = service;
    }

    /** @param month format {@code yyyy-MM}; defaults to the current month */
    @GetMapping("/stats")
    public StatsResponse stats(@RequestParam(name = "month", required = false) String month) {
        try {
            return service.forMonth(month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Month must use the format yyyy-MM, for example 2026-11");
        }
    }
}
