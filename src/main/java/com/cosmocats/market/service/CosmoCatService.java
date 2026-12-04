package com.cosmocats.market.service;

import com.cosmocats.market.domain.CosmoCat;
import com.cosmocats.market.featuretoggle.FeatureToggles;
import com.cosmocats.market.featuretoggle.annotation.FeatureToggle;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class CosmoCatService {

    private static final List<CosmoCat> COSMO_CATS = List.of(
            CosmoCat.builder().id(1L).name("Luna").homePlanet("Moon").build(),
            CosmoCat.builder().id(2L).name("Orion").homePlanet("Mars").build(),
            CosmoCat.builder().id(3L).name("Nebula").homePlanet("Europa").build());

    @FeatureToggle(FeatureToggles.COSMO_CATS)
    public List<CosmoCat> getCosmoCats() {
        return COSMO_CATS;
    }
}
