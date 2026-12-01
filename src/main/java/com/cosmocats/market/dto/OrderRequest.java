package com.cosmocats.market.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

public record OrderRequest(
        @NotNull
        @Positive
        Long cartId,

        @NotEmpty
        @Size(max = 100)
        List<@Valid @NotNull OrderItemRequest> items
) {
}
