package com.interview.orderservice.service;

import com.interview.orderservice.dto.response.TopSellingProductResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ReportService {

    private final JdbcTemplate jdbc;

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<TopSellingProductResponse> topSelling(LocalDate startDate, LocalDate endDate, int limit) {
        if (endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "endDate (" + endDate + ") must not be before startDate (" + startDate + ")");
        }

        LocalDateTime from = startDate.atStartOfDay();
        LocalDateTime to   = endDate.plusDays(1).atStartOfDay(); // exclusive upper bound

        String sql = """
                SELECT p.id             AS product_id,
                       p.name           AS name,
                       SUM(oi.quantity) AS total_quantity_sold
                FROM order_items oi
                JOIN products p ON oi.product_id = p.id
                JOIN orders   o ON oi.order_id   = o.id
                WHERE o.status     = 'PLACED'
                  AND o.created_at >= ?
                  AND o.created_at <  ?
                GROUP BY p.id, p.name
                ORDER BY total_quantity_sold DESC
                LIMIT ?
                """;

        return jdbc.query(sql,
                (rs, rowNum) -> new TopSellingProductResponse(
                        rs.getLong("product_id"),
                        rs.getString("name"),
                        rs.getLong("total_quantity_sold")
                ),
                from, to, limit
        );
    }
}
