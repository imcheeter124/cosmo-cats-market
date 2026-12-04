package com.cosmocats.market.web;

import com.cosmocats.market.dto.KittyProductResponse;
import com.cosmocats.market.service.KittyProductService;
import com.cosmocats.market.web.mapper.CosmoCatMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/kitty-products")
@RequiredArgsConstructor
public class KittyProductController {

    private final KittyProductService kittyProductService;
    private final CosmoCatMapper cosmoCatMapper;

    @GetMapping
    public ResponseEntity<List<KittyProductResponse>> getKittyProducts() {
        return ResponseEntity.ok(kittyProductService.getKittyProducts().stream()
                .map(cosmoCatMapper::toResponse)
                .toList());
    }
}
