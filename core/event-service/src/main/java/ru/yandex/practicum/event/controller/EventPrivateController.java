package ru.yandex.practicum.event.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.events.EventFullDto;
import ru.yandex.practicum.dto.events.NewEventDto;
import ru.yandex.practicum.dto.events.UpdateEventUserRequest;
import ru.yandex.practicum.event.service.EventsService;

import java.util.List;

/**
 * Приватный API для работы пользователя со своими событиями.
 * <p>
 * Пользователь создаёт события, редактирует свои неопубликованные события,
 * смотрит свои события и историю модерации. Доступ к чужим событиям
 * запрещён: принадлежность проверяется в сервисе.
 * Дата события должна быть не раньше чем через 2 часа от текущего момента.
 */
@RestController
@RequestMapping("/users/{userId}/events")
@RequiredArgsConstructor
@Slf4j
public class EventPrivateController {

    private final EventsService eventsService;

    /**
     * Создаёт новое событие от имени пользователя.
     *
     * @param newEventDto данные события (заголовок, описание, дата, категория и др.)
     * @param userId      идентификатор инициатора события
     * @return созданное событие
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventFullDto addEvent(
            @Valid @RequestBody NewEventDto newEventDto,
            @PathVariable @Positive Long userId) {

        log.info("Получен запрос на создание нового события для пользователя с ID: {}. Заголовок события: '{}'", userId, newEventDto.getTitle());
        log.debug("Полные данные события, полученные от клиента: {}", newEventDto);

        EventFullDto savedEvent = eventsService.saveEvent(newEventDto, userId);

        log.info("Событие успешно создано с ID: {} для пользователя с ID: {}", savedEvent.getId(), userId);
        log.debug("Полные данные сохранённого события: {}", savedEvent);

        return savedEvent;
    }

    /**
     * Обновляет событие пользователя. Редактировать можно только свои
     * события в статусе ожидания модерации (PENDING) или отменённые
     * (CANCELED). Дополнительно можно отправить событие на повторный
     * отзыв (SEND_TO_REVIEW) или отменить его (CANCEL_REVIEW).
     *
     * @param userId                  идентификатор инициатора события
     * @param eventId                 идентификатор события
     * @param updateEventUserRequest новые значения полей (обновляются только переданные)
     * @return обновлённое событие
     */
    @PatchMapping("/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public EventFullDto updateEvent(
            @PathVariable @Positive Long userId,
            @PathVariable @Positive Long eventId,
            @Valid @RequestBody UpdateEventUserRequest updateEventUserRequest) {

        log.info("Получен запрос на обновление события с ID: {} для пользователя с ID: {}", eventId, userId);
        log.debug("Данные для обновления события: {}", updateEventUserRequest);

        EventFullDto updatedEvent = eventsService.updateInactiveEvent(userId, eventId, updateEventUserRequest);

        log.info("Событие с ID: {} успешно обновлено для пользователя с ID: {}", eventId, userId);
        log.debug("Полные данные обновлённого события: {}", updatedEvent);

        return updatedEvent;
    }

    /**
     * Возвращает список событий текущего пользователя с постраничной выборкой.
     *
     * @param userId идентификатор пользователя
     * @param from   количество записей, которое нужно пропустить
     * @param size   количество записей на странице
     * @return список событий пользователя
     */
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<EventFullDto> getUserEvents(
            @PathVariable @Positive Long userId,
            @RequestParam(defaultValue = "0") @Min(0) Integer from,
            @RequestParam(defaultValue = "10") @Positive Integer size) {

        log.info("Получен запрос на получение событий пользователя с ID: {}, from: {}, size: {}", userId, from, size);

        List<EventFullDto> userEvents = eventsService.getUserEvents(userId, from, size);

        log.info("Для пользователя с ID {} найдено {} событий", userId, userEvents.size());
        return userEvents;
    }

    /**
     * Возвращает историю модерации пользователя: его события,
     * отклонённые модератором, вместе с комментариями модерации.
     *
     * @param userId идентификатор пользователя
     * @param from   количество записей, которое нужно пропустить
     * @param size   количество записей на странице
     * @return список отклонённых событий с комментариями модерации
     */
    @GetMapping("/moderation")
    @ResponseStatus(HttpStatus.OK)
    public List<EventFullDto> getUserModerationHistory(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") Integer from,
            @RequestParam(defaultValue = "10") Integer size
    ) {
        List<EventFullDto> events = eventsService.getUserModerationHistory(userId, from, size);
        return events;
    }

    /**
     * Возвращает событие пользователя по его идентификатору.
     * Событие должно принадлежать пользователю.
     *
     * @param userId  идентификатор пользователя
     * @param eventId идентификатор события
     * @return событие
     */
    @GetMapping("/{eventId}")
    @ResponseStatus(HttpStatus.OK)
    public EventFullDto getUserEventById(
            @PathVariable @Positive Long userId,
            @PathVariable @Positive Long eventId) {


        log.info("Получен запрос на получение события с ID: {} для пользователя с ID: {}", eventId, userId);

        EventFullDto event = eventsService.getUserEventById(userId, eventId);

        log.info("Событие с ID: {} успешно найдено для пользователя с ID: {}", eventId, userId);
        log.debug("Полные данные найденного события: {}", event);

        return event;
    }


}
