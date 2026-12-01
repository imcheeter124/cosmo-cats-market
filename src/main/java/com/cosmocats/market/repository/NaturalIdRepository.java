package com.cosmocats.market.repository;

import java.util.Optional;

/**
 * Fragment for looking up an entity by its business key ({@code @NaturalId}) instead of the surrogate id.
 */
public interface NaturalIdRepository<T, N> {

    Optional<T> findByNaturalId(N naturalId);
}
