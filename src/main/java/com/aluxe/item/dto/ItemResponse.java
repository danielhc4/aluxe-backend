package com.aluxe.item.dto;

import java.time.Instant;

import com.aluxe.item.model.Item;

public record ItemResponse(Long id, String name, String description, Instant createdAt, Instant updatedAt) {

    public static ItemResponse from(Item item) {
        return new ItemResponse(item.getId(), item.getName(), item.getDescription(),
                item.getCreatedAt(), item.getUpdatedAt());
    }
}
