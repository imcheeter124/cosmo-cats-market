package com.cosmocats.market.repository;

import com.cosmocats.market.repository.entity.OrderEntity;
import jakarta.persistence.EntityManager;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.KeyType;

/**
 * Spring Data picks this class up by its name ({@code OrderRepository} + {@code Impl}) and uses it
 * for the {@link NaturalIdRepository} part of {@link OrderRepository}.
 */
@RequiredArgsConstructor
class OrderRepositoryImpl implements NaturalIdRepository<OrderEntity, Long> {

    private final EntityManager entityManager;

    @Override
    public Optional<OrderEntity> findByNaturalId(Long cartId) {
        // KeyType.NATURAL makes Hibernate search by the @NaturalId field (cartId) instead of the primary key
        return Optional.ofNullable(entityManager.find(OrderEntity.class, cartId, KeyType.NATURAL));
    }
}
