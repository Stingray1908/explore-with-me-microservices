package ru.yandex.practicum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.comments.CommentDto;
import ru.yandex.practicum.dto.comments.NewCommentDto;
import ru.yandex.practicum.dto.comments.UpdateCommentByAuthorRequest;
import ru.yandex.practicum.service.CommentService;

import java.util.List;

/**
 * API для работы с комментариями от имени авторизованного пользователя.
 * <p>
 * Пользователь может оставлять комментарии к событиям, читать комментарии
 * своего и чужих событий, а также редактировать и удалять только свои
 * комментарии. Принадлежность комментария автору проверяется в сервисе.
 */
@RestController
@RequestMapping("/users/{userId}/events/{eventId}/comments")
@RequiredArgsConstructor
@Slf4j
public class PrivateCommentController {

    private final CommentService commentService;

    /**
     * Создаёт новый комментарий к событию.
     * Существование пользователя и события проверяется в сервисе.
     *
     * @param userId  идентификатор автора комментария
     * @param eventId идентификатор события
     * @param dto     текст нового комментария
     * @return созданный комментарий
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommentDto addComment(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @Valid @RequestBody NewCommentDto dto) {

        log.info("Пользователь {} добавляет комментарий к событию {}", userId, eventId);
        CommentDto comment = commentService.addComment(userId, eventId, dto);
        log.info("Комментарий создан: {}", comment.getId());
        return comment;
    }

    /**
     * Возвращает комментарий по его идентификатору.
     *
     * @param commentId идентификатор комментария
     * @return комментарий
     */
    @GetMapping("/{commentId}")
    public CommentDto getComment(@PathVariable Long commentId) {
        log.info("Запрос на получение комментария: {}", commentId);
        return commentService.getCommentById(commentId);
    }

    /**
     * Возвращает список комментариев к событию с постраничной выборкой.
     * Показываются только одобренные модерацией комментарии.
     *
     * @param eventId идентификатор события
     * @param from    количество записей, которое нужно пропустить
     * @param size    количество записей на странице
     * @return список комментариев
     */
    @GetMapping
    public List<CommentDto> getComments(
            @PathVariable Long eventId,
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size) {

        log.info("Запрос на комментарии события {}: from={}, size={}", eventId, from, size);
        return commentService.getCommentsByEventId(eventId, from, size);
    }

    /**
     * Редактирует комментарий. Менять текст может только автор;
     * отклонённые модератором комментарии редактировать нельзя.
     *
     * @param userId    идентификатор автора комментария
     * @param commentId идентификатор комментария
     * @param request   новый текст комментария
     * @return обновлённый комментарий
     */
    @PatchMapping("/{commentId}")
    public CommentDto updateComment(
            @PathVariable Long userId,
            @PathVariable Long commentId,
            @Valid @RequestBody UpdateCommentByAuthorRequest request) {

        log.info("Пользователь {} обновляет комментарий {}", userId, commentId);
        return commentService.updateCommentByAuthor(userId, commentId, request);
    }

    /**
     * Удаляет комментарий. Удалить можно только свой комментарий.
     *
     * @param userId    идентификатор автора комментария
     * @param commentId идентификатор комментария
     */
    @DeleteMapping("/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteComment(
            @PathVariable Long userId,
            @PathVariable Long commentId) {

        log.info("Пользователь {} удаляет свой комментарий {}", userId, commentId);
        commentService.deleteCommentByAuthor(userId, commentId);
    }
}
