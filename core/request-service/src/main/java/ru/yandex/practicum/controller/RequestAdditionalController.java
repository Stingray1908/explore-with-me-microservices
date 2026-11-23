package ru.yandex.practicum.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.enums.EventState;
import ru.yandex.practicum.feigns.request.RequestAdditionalFeign;
import ru.yandex.practicum.service.RequestsServiceImpl;

import java.util.List;

/**
 * Внутренний API для смежных сервисов.
 * <p>
 * Реализует Feign-интерфейс: сервисы обращаются сюда за агрегированными
 * данными о заявках — количества подтверждённых заявок по событиям
 * и проверки конкретной заявки пользователя.
 */
@RestController
@RequestMapping("/users/requests")
@RequiredArgsConstructor

public class RequestAdditionalController implements RequestAdditionalFeign {

    private final RequestsServiceImpl requestsService;

    /**
     * Возвращает количество заявок в заданном статусе для каждого события
     * из списка. Используется для пакетного наполнения событий статистикой.
     *
     * @param eventIds идентификаторы событий
     * @param status   статус заявки (например, CONFIRMED)
     * @return пары «идентификатор события — количество заявок»
     */
    @Override
    public List<Object[]> countRequestsByEventIdsAndStatus(List<Long> eventIds, EventState status) {
        return requestsService.countRequestsByEventIdsAndStatus(eventIds, status);
    }

    /**
     * Проверяет, есть ли у пользователя подтверждённая заявка на событие.
     *
     * @param userId  идентификатор пользователя
     * @param eventId идентификатор события
     * @return true, если подтверждённая заявка существует
     */
    @Override
    public boolean hasConfirmedRequest(long userId, long eventId) {
        return requestsService.hasConfirmedRequest(userId, eventId);
    }

}
