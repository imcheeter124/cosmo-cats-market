package com.cosmocats.market.web.mapper;

import com.cosmocats.market.domain.CosmoCat;
import com.cosmocats.market.domain.KittyProduct;
import com.cosmocats.market.dto.CosmoCatResponse;
import com.cosmocats.market.dto.KittyProductResponse;
import org.springframework.stereotype.Component;

@Component
public class CosmoCatMapper {

    public CosmoCatResponse toResponse(CosmoCat cat) {
        return new CosmoCatResponse(cat.getId(), cat.getName(), cat.getHomePlanet());
    }

    public KittyProductResponse toResponse(KittyProduct product) {
        return new KittyProductResponse(product.getName(), product.getPrice());
    }
}
