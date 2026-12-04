package com.cosmocats.market.web;

import com.cosmocats.market.dto.CosmoCatResponse;
import com.cosmocats.market.service.CosmoCatService;
import com.cosmocats.market.web.mapper.CosmoCatMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/cosmo-cats")
@RequiredArgsConstructor
public class CosmoCatController {

    private final CosmoCatService cosmoCatService;
    private final CosmoCatMapper cosmoCatMapper;

    @GetMapping
    public ResponseEntity<List<CosmoCatResponse>> getCosmoCats() {
        return ResponseEntity.ok(cosmoCatService.getCosmoCats().stream()
                .map(cosmoCatMapper::toResponse)
                .toList());
    }
}
