package com.cosmocats.market.web;

import com.cosmocats.market.dto.ProductSalesResponse;
import com.cosmocats.market.service.OrderService;
import com.cosmocats.market.web.mapper.CatalogMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final OrderService orderService;
    private final CatalogMapper catalogMapper;

    @GetMapping("/best-selling-products")
    public ResponseEntity<List<ProductSalesResponse>> getBestSellingProducts(
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int limit) {
        return ResponseEntity.ok(orderService.getBestSellingProducts(limit).stream()
                .map(catalogMapper::toResponse)
                .toList());
    }
}
