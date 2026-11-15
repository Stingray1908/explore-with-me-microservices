package ru.yandex.practicum.rating.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.rating.service.RateService;

/**
 * Приватный API для оценки событий пользователями.
 * <p>
 * Пользователь ставит событию лайк или дизлайк, может изменить
 * или удалить свою оценку. Оценки формируют рейтинг события,
 * который участвует в публичной выдаче и сортировке событий.
 */
@RestController
@RequestMapping("/users/{userId}/events/{eventId}/rate")
@RequiredArgsConstructor
public class RatePrivateController {

    private final RateService rateService;

    /**
     * Ставит событию лайк или дизлайк. Повторный вызов меняет
     * существующую оценку: у пользователя ровно одна оценка на событие.
     * Оценивать можно только опубликованные события, а инициатору
     * запрещено оценивать своё событие.
     *
     * @param userId  идентификатор пользователя
     * @param eventId идентификатор события
     * @param isLike  true — лайк, false — дизлайк
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void addRate(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @RequestParam Boolean isLike) {
        rateService.addRate(userId, eventId, isLike);
    }

    /**
     * Удаляет оценку пользователя для события.
     * Оценка должна существовать.
     *
     * @param userId  идентификатор пользователя
     * @param eventId идентификатор события
     */
    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRate(
            @PathVariable Long userId,
            @PathVariable Long eventId) {
        rateService.deleteRate(userId, eventId);
    }
}
