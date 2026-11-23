package ru.yandex.practicum.subscriptions;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.events.EventShortDto;

import java.util.List;

/**
 * Приватный API для работы с подписками.
 * <p>
 * Пользователь подписывается на других пользователей и видит ленту
 * их актуальных событий. Подписаться на себя нельзя; повторная
 * подписка уже существующая — ошибка конфликта.
 */
@RestController
@RequestMapping("/users/{userId}/subscriptions")
@RequiredArgsConstructor
@Slf4j
@Validated
public class PrivateSubscriptionController {
    private final SubscriptionService subscriptionService;

    /**
     * Подписывает пользователя на другого пользователя.
     * Нельзя подписаться на самого себя и на пользователя,
     * на которого подписка уже оформлена.
     *
     * @param userId      идентификатор подписчика
     * @param publisherId идентификатор пользователя, на которого подписываются
     */
    @PostMapping("/{publisherId}")
    @ResponseStatus(HttpStatus.CREATED)
    public void subscribe(
            @PathVariable @Positive Long userId,
            @PathVariable @Positive Long publisherId) {
        log.info("Получен запрос на подписку пользователя {} на пользователя {}", userId, publisherId);
        subscriptionService.subscribe(userId, publisherId);
    }

    /**
     * Отменяет подписку пользователя на другого пользователя.
     * Подписка должна существовать.
     *
     * @param userId      идентификатор подписчика
     * @param publisherId идентификатор пользователя, от которого отписываются
     */
    @DeleteMapping("/{publisherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(
            @PathVariable @Positive Long userId,
            @PathVariable @Positive Long publisherId) {
        log.info("Получен запрос на отписку пользователя {} от пользователя {}", userId, publisherId);
        subscriptionService.unsubscribe(userId, publisherId);
    }

    /**
     * Возвращает ленту актуальных опубликованных событий пользователей,
     * на которых подписан пользователь: только ещё не наступившие события,
     * отсортированные по дате.
     *
     * @param userId идентификатор подписчика
     * @param from   количество записей, которое нужно пропустить
     * @param size   количество записей на странице
     * @return список актуальных событий из подписок
     */
    @GetMapping("/events")
    @ResponseStatus(HttpStatus.OK)
    public List<EventShortDto> getActualEventsFromSubscriptions(
            @PathVariable @Positive Long userId,
            @RequestParam(defaultValue = "0") @Min(0) int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        log.info("Получен запрос на актуальные события подписок пользователя {}", userId);
        return subscriptionService.getActualEventsFromSubscriptions(userId, from, size);
    }
}
