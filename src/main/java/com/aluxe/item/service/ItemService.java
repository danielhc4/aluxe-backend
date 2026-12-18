package com.aluxe.item.service;

import com.aluxe.common.exception.ResourceNotFoundException;
import com.aluxe.item.dto.ItemRequest;
import com.aluxe.item.dto.ItemResponse;
import com.aluxe.item.model.Item;
import com.aluxe.item.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItemService {

    private final ItemRepository repository;

    public Page<ItemResponse> findAll(Pageable pageable) {
        return repository.findAll(pageable).map(ItemResponse::from);
    }

    public ItemResponse findById(Long id) {
        return ItemResponse.from(getOrThrow(id));
    }

    @Transactional
    public ItemResponse create(ItemRequest request) {
        Item item = new Item();
        apply(item, request);
        return ItemResponse.from(repository.save(item));
    }

    @Transactional
    public ItemResponse update(Long id, ItemRequest request) {
        Item item = getOrThrow(id);
        apply(item, request);
        return ItemResponse.from(repository.saveAndFlush(item));
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(getOrThrow(id));
    }

    private Item getOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Item", id));
    }

    private static void apply(Item item, ItemRequest request) {
        item.setName(request.name());
        item.setDescription(request.description());
    }
}
