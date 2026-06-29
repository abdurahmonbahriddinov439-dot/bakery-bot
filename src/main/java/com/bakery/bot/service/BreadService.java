package com.bakery.bot.service;

import com.bakery.bot.entity.Bread;
import com.bakery.bot.repository.BreadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BreadService {

    private final BreadRepository repo;

    public List<Bread> findAll() {
        return repo.findAll();
    }

    public Optional<Bread> findById(Long id) {
        return repo.findById(id);
    }

    public Optional<Bread> findByName(String name) {
        return repo.findByName(name);
    }

    @Transactional
    public Bread add(String name, String description, BigDecimal price, String photoFileId) {
        if (repo.existsByName(name)) {
            throw new IllegalArgumentException("Bu nomli non allaqachon mavjud: " + name);
        }
        return repo.save(Bread.builder()
                .name(name)
                .description(description)
                .price(price)
                .photoFileId(photoFileId)
                .build());
    }

    @Transactional
    public Bread updatePrice(Long id, BigDecimal newPrice) {
        Bread bread = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Non topilmadi: " + id));
        bread.setPrice(newPrice);
        return repo.save(bread);
    }

    @Transactional
    public void delete(Long id) {
        repo.deleteById(id);
    }

    @Transactional
    public void updateName(Long updatingBreadId, String text) {
        repo.findById(updatingBreadId).ifPresent(bread -> {
            bread.setName(text);
            repo.save(bread);
        });
    }
    @Transactional
    public void updatePhoto(Long id, String fileId) {
        repo.findById(id).ifPresent(bread -> {
            bread.setPhotoFileId(fileId);
        });
    }

    @Transactional
    public void updateDescription(Long id, String description) {
        repo.findById(id).ifPresent(bread -> {
            bread.setDescription(description);
        });
    }
}
