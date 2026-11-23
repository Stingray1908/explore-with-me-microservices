package ru.yandex.practicum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.comments.CommentDto;
import ru.yandex.practicum.dto.comments.UpdateCommentByModeratorRequest;
import ru.yandex.practicum.service.CommentService;

import java.util.List;

/**
 * Административный API для управления комментариями.
 * <p>
 * Предназначен для модераторов и администраторов сервиса:
 * просмотр комментариев к событиям, модерация и удаление.
 */
@RestController
@RequestMapping("/admin/comments")
@RequiredArgsConstructor
@Slf4j
public class AdminCommentController {

    private final CommentService commentService;

    /**
     * Возвращает список комментариев с постраничной выборкой.
     * Если {@code eventId} не указан — комментарии по всем событиям.
     *
     * @param eventId идентификатор события (опциональный фильтр)
     * @param from    количество записей, которое нужно пропустить
     * @param size    количество записей на странице
     * @return список комментариев
     */
    @GetMapping
    public List<CommentDto> getAllComments(
            @RequestParam(required = false) Long eventId,
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size) {
        log.info("Админ запрашивает комментарии");
        return commentService.getCommentsByEventId(eventId, from, size);
    }

    /**
     * Модерирует комментарий: изменяет его статус (одобрить/отклонить)
     * и при необходимости текст.
     *
     * @param commentId идентификатор комментария
     * @param request   новый статус и (опционально) новый текст комментария
     * @return обновлённый комментарий
     */
    @PatchMapping("/{commentId}")
    public CommentDto moderateComment(
            @PathVariable Long commentId,
            @Valid @RequestBody UpdateCommentByModeratorRequest request) {

        log.info("Модерация комментария {}: статус={}", commentId, request.getStatus());
        return commentService.updateCommentByModerator(null, commentId, request);
    }

    /**
     * Удаляет комментарий по его идентификатору.
     * Применяется к контенту, нарушающему правила сервиса.
     *
     * @param commentId идентификатор комментария
     */
    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCommentByAdmin(@PathVariable Long commentId) {
        log.info("Админ удаляет комментарий: {}", commentId);
        commentService.deleteCommentByModerator(null, commentId);
    }
}
