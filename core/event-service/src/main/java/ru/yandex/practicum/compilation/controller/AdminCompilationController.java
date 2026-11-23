package ru.yandex.practicum.compilation.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.compilation.service.CompilationService;
import ru.yandex.practicum.dto.compilation.CompilationDto;
import ru.yandex.practicum.dto.compilation.NewCompilationDto;
import ru.yandex.practicum.dto.compilation.UpdateCompilationRequest;

/**
 * Административный API для управления подборками событий.
 * <p>
 * Подборка — тематическая коллекция событий (например, «Концерты недели»),
 * которую администратор собирает вручную и может закрепить на главной
 * странице (pinned). В ответах возвращаются подборки с событиями,
 * обогащёнными статистикой просмотров.
 */
@RestController
@RequestMapping("/admin/compilations")
@RequiredArgsConstructor
@Slf4j
@Validated
public class AdminCompilationController {

    private final CompilationService compilationService;

    /**
     * Создаёт новую подборку из указанных событий.
     *
     * @param dto название подборки, признак закрепления и список идентификаторов событий
     * @return созданная подборка
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompilationDto createCompilation(@Valid @RequestBody NewCompilationDto dto) {
        log.info("API Администратора: Запрос на создание подборки '{}'", dto.getTitle());
        return compilationService.createCompilation(dto);
    }

    /**
     * Обновляет подборку: название, признак закрепления и список событий.
     * Пустой список событий очищает состав подборки.
     *
     * @param compId  идентификатор подборки
     * @param request новые значения полей (обновляются только переданные)
     * @return обновлённая подборка
     */
    @PatchMapping("/{compId}")
    public CompilationDto updateCompilation(
            @Positive @PathVariable Long compId,
            @Valid @RequestBody UpdateCompilationRequest request) {
        log.info("API Администратора: Запрос на обновление подборки с ID={}", compId);
        return compilationService.updateCompilation(compId, request);
    }

    /**
     * Удаляет подборку по её идентификатору.
     * События при этом не удаляются — они остаются в каталоге.
     *
     * @param compId идентификатор подборки
     */
    @DeleteMapping("/{compId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCompilation(@Positive @PathVariable Long compId) {
        log.info("API Администратора: Запрос на удаление подборки с ID={}", compId);
        compilationService.deleteCompilation(compId);
    }
}
