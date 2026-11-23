package ru.yandex.practicum.categories.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.categories.service.CategoryService;
import ru.yandex.practicum.dto.categories.CategoryDto;

import java.util.List;

/**
 * Публичный API для просмотра категорий событий.
 * <p>
 * Доступен без авторизации: любой пользователь может посмотреть
 * список категорий или отдельную категорию.
 */
@RestController
@RequestMapping("/categories")
@RequiredArgsConstructor
public class CategoryPublicController {

    private final CategoryService categoryService;

    /**
     * Возвращает список всех категорий с постраничной выборкой.
     *
     * @param from количество записей, которое нужно пропустить
     * @param size количество записей на странице
     * @return список категорий
     */
    @GetMapping
    public ResponseEntity<List<CategoryDto>> getCategories(
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        List<CategoryDto> categories = categoryService.getCategories(from, size);
        return ResponseEntity.ok(categories);
    }

    /**
     * Возвращает категорию по её идентификатору.
     *
     * @param catId идентификатор категории
     * @return категория
     */
    @GetMapping("/{catId}")
    public ResponseEntity<CategoryDto> getCategoryById(@PathVariable Long catId) {
        CategoryDto category = categoryService.getCategoryById(catId);
        return ResponseEntity.ok(category);
    }
}
