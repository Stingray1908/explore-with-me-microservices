package ru.yandex.practicum.event.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.CollectorClient;
import ru.yandex.practicum.StatsClient;
import ru.yandex.practicum.dto.EndpointHit;
import ru.yandex.practicum.dto.events.EventFullDto;
import ru.yandex.practicum.dto.events.EventShortDto;
import ru.yandex.practicum.enums.EventsSortType;
import ru.yandex.practicum.event.service.EventsService;
import ru.yandex.practicum.feigns.event.EventsPublicFeign;
import stats.service.collector.UserActionProtoOuterClass;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import static ru.yandex.practicum.RequestHeaders.X_EWM_USER_ID;

/**
 * Публичный API для просмотра событий.
 * <p>
 * Доступен без авторизации: поиск и фильтрация опубликованных событий,
 * карточка события, лайки и персональные рекомендации. Действия
 * пользователя (просмотр, лайк) отправляются в сервис сбора статистики
 * через gRPC-клиент. Также реализует внутренний Feign-эндпоинт
 * для остальных сервисов.
 */
@RestController
@RequestMapping("/events")
public class EventsPublicController implements EventsPublicFeign {

    private final EventsService eventService;
    private final StatsClient statsClient;
    private final CollectorClient collectorClient;

    @Value("${spring.application.name}")
    private String appName;

    public EventsPublicController(
            EventsService eventService,
            @Qualifier("StatsClientDiscovery") StatsClient statsClient, CollectorClient collectorClient
    ) {
        this.eventService = eventService;
        this.statsClient = statsClient;
        this.collectorClient = collectorClient;
    }

    /**
     * Отмечает лайк события от имени пользователя.
     * Событие должно быть опубликовано и уже состояться,
     * а у пользователя должна быть подтверждённая заявка на него.
     *
     * @param userId  идентификатор пользователя (из заголовка)
     * @param eventId идентификатор события
     */
    @PutMapping("/{eventId}/like")
    public ResponseEntity<Void> likeEvent(
            @RequestHeader(X_EWM_USER_ID) long userId,
            @PathVariable Long eventId
    ) {
        eventService.likeEvent(userId, eventId);
        sendUserAction(userId, eventId, UserActionProtoOuterClass.ActionTypeProto.ACTION_LIKE);
        return ResponseEntity.ok().build();
    }

    /**
     * Возвращает список опубликованных событий с фильтрацией
     * и постраничной выборкой: по тексту в аннотации и описании,
     * категориям, платности и диапазону дат. Параметр onlyAvailable
     * оставляет только события со свободными местами. Поддерживается
     * сортировка по дате, количеству просмотров и рейтингу.
     *
     * @param text          текст для поиска (опционально)
     * @param categories    идентификаторы категорий (опционально)
     * @param paid          фильтр по платности (опционально)
     * @param rangeStart    начало диапазона дат (опционально)
     * @param rangeEnd      конец диапазона дат (опционально)
     * @param onlyAvailable только события со свободными местами
     * @param sort          сортировка: EVENT_DATE, VIEWS или RATING
     * @param from          количество записей, которое нужно пропустить
     * @param size          количество записей на странице
     * @return список событий
     */
    @GetMapping
    public ResponseEntity<List<EventShortDto>> getEvents(
            @RequestParam(required = false)
            @Size(max = 1000, message = "Text length must be less than or equal to 1000 characters")
            String text,

            @RequestParam(required = false)
            List<@Positive(message = "Category IDs must be positive numbers") Long> categories,

            @RequestParam(required = false) Boolean paid,

            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime rangeStart,

            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
            LocalDateTime rangeEnd,

            @RequestParam(defaultValue = "false") Boolean onlyAvailable,

            @RequestParam(defaultValue = "EVENT_DATE")
            @Pattern(regexp = "EVENT_DATE|VIEWS|RATING", message = "Sort must be either 'EVENT_DATE', 'VIEWS' or 'RATING'")
            String sort,

            @RequestParam(defaultValue = "0")
            @Min(value = 0, message = "From must be greater than or equal to 0")
            Integer from,

            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be greater than 0")
            @Max(value = 1000, message = "Size must be less than or equal to 1000")
            Integer size,

            HttpServletRequest request
    ) {

        List<EventShortDto> events = eventService.getPublishedEvents(
                text, categories, paid, rangeStart, rangeEnd, onlyAvailable,
                EventsSortType.valueOf(sort), from, size
        );

        return ResponseEntity.ok(events);
    }

    /**
     * Внутренний эндпоинт для смежных сервисов: возвращает событие
     * по идентификатору в любом статусе, без проверки публикации.
     *
     * @param id идентификатор события
     * @return событие
     */
    @Override
    public ResponseEntity<EventFullDto> getEventByIdInside(
            @PathVariable Long id) {

        EventFullDto event = eventService.findEventById(id);
        return ResponseEntity.ok(event);
    }


    /**
     * Возвращает карточку опубликованного события. Просмотр фиксируется:
     * в сервис статистики отправляется хит (учитывается в поле {@code views}),
     * а для зарегистрированного пользователя — действие ACTION_VIEW в коллектор
     * (используется сервисом рекомендаций).
     *
     * <p>Заголовок {@code X-EWM-USER-ID} не является обязательным для публичного
     * эндпоинта: если он не передан, запрос считается анонимным и обрабатывается
     * с userId = 0. Идентификатор 0 зарезервирован как маркер анонимного запроса —
     * действия такого пользователя в коллектор не отправляются. Хит в статистику
     * при этом фиксируется независимо от заголовка, поэтому просмотры от
     * неавторизованных пользователей учитываются в поле {@code views}.</p>
     *
     * @param userId  идентификатор пользователя из заголовка X-EWM-USER-ID;
     *                0 — если заголовок отсутствует (анонимный запрос)
     * @param eventId идентификатор события
     * @return событие с рейтингом и статистикой просмотров
     */
    @GetMapping("/{eventId}")
    public ResponseEntity<EventFullDto> getEventById(
            @RequestHeader(value = X_EWM_USER_ID, defaultValue = "0") long userId,
            @PathVariable Long eventId,
            HttpServletRequest request
    ) {

        sendUserAction(userId, eventId, UserActionProtoOuterClass.ActionTypeProto.ACTION_VIEW);

        statsClient.hit(EndpointHit.builder()
                .app("ewm-main-service")
                .uri("/events/" + eventId)
                .ip(request.getRemoteAddr())
                .timestamp(LocalDateTime.now())
                .build());

        EventFullDto event = eventService.getPublishedEventById(eventId);
        return ResponseEntity.ok(event);
    }

    /**
     * Возвращает персональные рекомендации событий для пользователя.
     * Оценка релевантности событий рассчитывается аналитическим сервисом
     * на основе действий пользователя (просмотры, лайки, заявки).
     *
     * @param userId     идентификатор пользователя (из заголовка)
     * @param maxResults максимальное количество рекомендаций
     * @return список рекомендованных событий
     */
    @GetMapping("/recommendations")
    public ResponseEntity<List<EventShortDto>> getRecommendations(
            @RequestHeader(X_EWM_USER_ID) long userId,
            @RequestParam(defaultValue = "10") Integer maxResults
    ) {
        List<EventShortDto> recommendations = eventService.getRecommendations(userId, maxResults);
        return ResponseEntity.ok(recommendations);
    }

    private void sendUserAction(long userId, long eventId, UserActionProtoOuterClass.ActionTypeProto actionType) {
        if (userId == 0) {   // анонимный запрос: действия в коллектор не отправляем
            return;
        }
        collectorClient.sendUserAction(
                userId,
                eventId,
                actionType,
                Instant.now());
    }
}
