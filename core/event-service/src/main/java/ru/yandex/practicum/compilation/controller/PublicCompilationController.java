package ru.yandex.practicum.compilation.controller;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.compilation.service.CompilationService;
import ru.yandex.practicum.dto.compilation.CompilationDto;

import java.util.List;

/**
 * Публичный API для просмотра подборок событий.
 * <p>
 * Доступен без авторизации. События в подборках возвращаются
 * с актуальной статистикой: просмотры, подтверждённые заявки, рейтинг.
 */
@RestController
@RequestMapping("/compilations")
@RequiredArgsConstructor
@Slf4j
@Validated
public class PublicCompilationController {

    private final CompilationService compilationService;

    /**
     * Возвращает список подборок с постраничной выборкой.
     * При передаче параметра {@code pinned} фильтрует подборки
     * по признаку закрепления.
     *
     * @param pinned фильтр по закреплению (опционально)
     * @param from   количество записей, которое нужно пропустить
     * @param size   количество записей на странице
     * @return список подборок
     */
    @GetMapping
    public List<CompilationDto> getCompilations(
            @RequestParam(required = false) Boolean pinned,
            @Min(0) @RequestParam(defaultValue = "0") Integer from,
            @Positive @RequestParam(defaultValue = "10") Integer size) {
        log.info("Публичный API: Запрос на получение списка подборок (pinned={}, from={}, size={})", pinned, from, size);
        return compilationService.getCompilations(pinned, from, size);
    }

    /**
     * Возвращает подборку по её идентификатору.
     *
     * @param compId идентификатор подборки
     * @return подборка с событиями и их статистикой
     */
    @GetMapping("/{compId}")
    public CompilationDto getCompilationById(@Positive @PathVariable Long compId) {
        log.info("Публичный API: Запрос на получение подборки с ID={}", compId);
        return compilationService.getCompilationById(compId);
    }
}
