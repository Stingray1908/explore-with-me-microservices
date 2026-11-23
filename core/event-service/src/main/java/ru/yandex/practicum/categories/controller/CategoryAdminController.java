package ru.yandex.practicum.categories.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.categories.service.CategoryService;
import ru.yandex.practicum.dto.categories.CategoryDto;

/**
 * Административный API для управления категориями событий.
 * <p>
 * Позволяет создавать, переименовывать и удалять категории.
 * Удаление запрещено, если категория используется хотя бы одним событием.
 */
@RestController
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
@Slf4j
public class CategoryAdminController {

    private final CategoryService categoryService;

    /**
     * Создаёт новую категорию.
     * Имя должно быть уникальным и не пустым.
     *
     * @param dto данные новой категории (имя)
     * @return созданная категория
     */
    @PostMapping
    public ResponseEntity<CategoryDto> createCategory(@Valid @RequestBody CategoryDto dto) {
        CategoryDto created = categoryService.createCategory(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Обновляет категорию (обычно — переименовывает).
     * Новое имя, если передано, должно быть уникальным.
     *
     * @param catId идентификатор категории
     * @param dto   новые данные категории
     * @return обновлённая категория
     */
    @PatchMapping("/{catId}")
    public ResponseEntity<CategoryDto> updateCategory(
            @PathVariable Long catId,
            @Valid @RequestBody CategoryDto dto
    ) {
        CategoryDto updated = categoryService.updateCategory(catId, dto);
        return ResponseEntity.ok(updated);
    }

    /**
     * Удаляет категорию по идентификатору.
     * Категория, привязанная к событиям, удалить нельзя.
     *
     * @param catId идентификатор категории
     */
    @DeleteMapping("/{catId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable Long catId) {
        log.info("Получен запрос на удаление категории ID:{}", catId);
        categoryService.deleteCategory(catId);
    }
}
