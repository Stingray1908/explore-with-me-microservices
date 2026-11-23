package ru.yandex.practicum.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.dto.request.EventRequestStatusUpdateRequest;
import ru.yandex.practicum.dto.request.EventRequestStatusUpdateResult;
import ru.yandex.practicum.dto.request.ParticipationRequestDto;
import ru.yandex.practicum.service.RequestsService;

import java.util.List;

/**
 * Приватный API для управления заявками на событие его инициатором.
 * <p>
 * Инициатор события просматривает входящие заявки на участие
 * и подтверждает или отклоняет их пакетно.
 */
@RestController
@RequestMapping("/users/{userId}/events/{eventId}/requests")
@RequiredArgsConstructor
@Slf4j
public class RequestPrivateController {

    private final RequestsService requestsService;

    /**
     * Изменяет статус заявок на событие: подтверждает или отклоняет
     * пакет заявок. Доступно только инициатору события и только для
     * событий с ручной модерацией заявок.
     *
     * @param userId  идентификатор инициатора события
     * @param eventId идентификатор события
     * @param request список идентификаторов заявок и целевой статус
     * @return результат: списки подтверждённых и отклонённых заявок
     */
    @PatchMapping
    @ResponseStatus(HttpStatus.OK)
    public EventRequestStatusUpdateResult updateRequestStatus(
            @PathVariable Long userId,
            @PathVariable Long eventId,
            @RequestBody EventRequestStatusUpdateRequest request) {

        log.info("Получен запрос на изменение статуса заявок для пользователя {} события {}", userId, eventId);
        log.debug("Данные запроса: {}", request);

        EventRequestStatusUpdateResult result = requestsService.updateRequestStatuses(userId, eventId, request);

        log.info("Статус заявок успешно изменён для пользователя {} события {}", userId, eventId);
        log.debug("Результат операции: {}", result);

        return result;
    }

    /**
     * Возвращает все заявки на участие в событии. Доступно только
     * инициатору события.
     *
     * @param userId  идентификатор инициатора события
     * @param eventId идентификатор события
     * @return список заявок на событие
     */
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<ParticipationRequestDto> getEventRequests(
            @PathVariable Long userId,
            @PathVariable Long eventId) {

        log.info("Получен запрос на получение заявок для пользователя {} события {}", userId, eventId);

        List<ParticipationRequestDto> requests = requestsService.getEventRequests(userId, eventId);

        log.info("Найдено {} заявок для пользователя {} события {}", requests.size(), userId, eventId);
        return requests;
    }
}
