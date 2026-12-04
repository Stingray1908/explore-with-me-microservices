package ru.yandex.practicum.event.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.events.EventFullDto;
import ru.yandex.practicum.dto.events.UpdateEventAdminRequest;
import ru.yandex.practicum.event.service.EventsService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Административный API для управления событиями.
 * <p>
 * Администратор просматривает события с фильтрацией по инициаторам,
 * статусам, категориям и датам, публикует или отклоняет события,
 * а также обрабатывает очередь модерации.
 */
@Slf4j
@RestController
@RequestMapping("/admin/events")
@RequiredArgsConstructor
public class EventsAdminController {

    private final EventsService adminEventService;

    /**
     * Возвращает список событий с постраничной выборкой и фильтрацией:
     * по инициаторам, статусам, категориям и диапазону дат события.
     * Все фильтры опциональны.
     *
     * @param users      идентификаторы инициаторов (опционально)
     * @param states     статусы событий (опционально)
     * @param categories идентификаторы категорий (опционально)
     * @param rangeStart начало диапазона дат (опционально)
     * @param rangeEnd   конец диапазона дат (опционально)
     * @param from       количество записей, которое нужно пропустить
     * @param size       количество записей на странице
     * @return список событий
     */
    @GetMapping
    public ResponseEntity<List<EventFullDto>> getEvents(
            @RequestParam(required = false) List<Long> users,
            @RequestParam(required = false) List<String> states,
            @RequestParam(required = false) List<Long> categories,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeStart,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime rangeEnd,
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        log.info("Получен запрос на получение списка событий. Параметры: from={}, size={}", from, size);

        List<EventFullDto> events = adminEventService.getEvents(users, states, categories, rangeStart, rangeEnd, from, size);
        log.info("Возвращаю ответ событий. size={}", events.size());
        return ResponseEntity.ok(events);
    }

    /**
     * Обновляет событие от имени администратора: публикует (PUBLISH_EVENT)
     * или отклоняет (REJECT_EVENT), а также редактирует поля события.
     * Публиковать можно только события в статусе PENDING, причём дата
     * события должна быть минимум на час позже текущего момента.
     * К отклонённому событию можно приложить комментарий модерации.
     *
     * @param eventId        идентификатор события
     * @param updateRequest новое состояние и/или поля события
     * @return обновлённое событие
     */
    @PatchMapping("/{eventId}")
    public ResponseEntity<EventFullDto> updateEventByAdmin(
            @PathVariable Long eventId,
            @Valid @RequestBody UpdateEventAdminRequest updateRequest
    ) {
        EventFullDto updatedEvent = adminEventService.updateEventByAdmin(eventId, updateRequest);
        return ResponseEntity.ok(updatedEvent);
    }

    /**
     * Возвращает очередь модерации: события, которые инициатор
     * отправил на проверку и которые ждут решения администратора.
     *
     * @param from количество записей, которое нужно пропустить
     * @param size количество записей на странице
     * @return список событий в статусе PENDING
     */
    @GetMapping("/moderation")
    @ResponseStatus(HttpStatus.OK)
    public List<EventFullDto> getEventsForModeration(
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        log.info("Получен запрос на получение списка событий для модерации. Параметры: from={}, size={}", from, size);

        List<EventFullDto> events = adminEventService.getEventsForModeration(from, size);

        log.info("Получен список событий для модерации. Количество элементов: {}", events.size());

        return events;
    }
}
