package ru.yandex.practicum.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Tag;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.yandex.practicum.dto.events.EventFullDto;
import ru.yandex.practicum.dto.request.EventRequestStatusUpdateRequest;
import ru.yandex.practicum.dto.user.UserShortDto;
import ru.yandex.practicum.entity.ParticipationRequest;
import ru.yandex.practicum.error.exception.ForbiddenActionException;
import ru.yandex.practicum.error.exception.NotFoundException;
import ru.yandex.practicum.feigns.event.EventsPublicFeign;
import ru.yandex.practicum.repo.RequestRepository;
import org.junit.jupiter.api.DisplayName;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@Tag("unit")
@MockitoSettings(strictness = Strictness.WARN)
@ExtendWith(MockitoExtension.class)
public class RequestsServiceMockitoUnitTest {

    @Captor
    ArgumentCaptor<List<ParticipationRequest>> requestCaptor;

    @Mock
    private RequestRepository repo;

    @Mock
    EventsPublicFeign feign;

    @InjectMocks
    RequestsServiceImpl service;

    EventRequestStatusUpdateRequest request;
    ResponseEntity<EventFullDto> response;
    EventFullDto eventDto;
    UserShortDto userDto;

    @BeforeEach
    void beforeEach() {
        request = new EventRequestStatusUpdateRequest();
        eventDto = new EventFullDto();
        userDto = new UserShortDto(1L, "Bill");
    }

    @DisplayName("Выбрасывает NotFoundException, когда UserFeign возвращает ответ со статусом != 2хх")
    @Test
    void throwNotFoundException_whenEventsAdminFeignReturnStatusCodeNot2xx() {
        response = new ResponseEntity<>(HttpStatus.NOT_FOUND);

        when(feign.getEventByIdInside(1L)).thenReturn(response);

        assertThrows(NotFoundException.class, () -> service.updateRequestStatuses(1L, 1L, request));
        verify(feign).getEventByIdInside(1L);
        verifyNoInteractions(repo);
    }

    @DisplayName("Выбрасывает ForbiddenActionException, если когда отправитель запроса не инициатор события")
    @Test
    void throwForbiddenActionException_whenEventUpdaterIsNotEventInitiator() {
        eventDto.setInitiator(new UserShortDto(2L, "Bill"));
        response = new ResponseEntity<>(eventDto, HttpStatus.OK);

        when(feign.getEventByIdInside(1L)).thenReturn(response);

        assertThrows(ForbiddenActionException.class, () -> service.updateRequestStatuses(1L, 1L, request));
        verify(feign).getEventByIdInside(1L);
        verifyNoInteractions(repo);
    }

    @DisplayName("Выбрасывет NptFoundException, если запросы на участие не найдены")
    @Test
    void throwNotFoundException_whenRequestsWereNotFound() {
        eventDto.setInitiator(userDto);
        eventDto.setParticipantLimit(5);
        eventDto.setRequestModeration(true);
        request.setRequestIds(List.of(999L));
        response = new ResponseEntity<>(eventDto, HttpStatus.OK);

        when(feign.getEventByIdInside(1L)).thenReturn(response);
        when(repo.findAllById(request.getRequestIds())).thenReturn(Collections.emptyList());

        assertThrows(NotFoundException.class, () -> service.updateRequestStatuses(1L, 1L, request));

        InOrder inOrder = inOrder(feign, repo);
        inOrder.verify(feign).getEventByIdInside(1L);
        inOrder.verify(repo).findAllById(request.getRequestIds());
    }

    @DisplayName("Выбрасывает ForbiddenActionException, если отправитель запроса не инициатор события")
    @Test
    void throwForbiddenActionException_whenRequesterIsNotInitiator() {
        eventDto.setInitiator(new UserShortDto(2L, "Bill"));
        response = new ResponseEntity<>(eventDto, HttpStatus.OK);

        when(feign.getEventByIdInside(1L)).thenReturn(response);

        assertThrows(ForbiddenActionException.class, () -> service.getEventRequests(1L, 1L));
        verifyNoInteractions(repo);
    }


}
