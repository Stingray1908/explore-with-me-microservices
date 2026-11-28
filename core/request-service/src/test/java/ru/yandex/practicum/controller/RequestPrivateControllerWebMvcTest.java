package ru.yandex.practicum.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.dto.request.EventRequestStatusUpdateRequest;
import ru.yandex.practicum.enums.EventState;
import ru.yandex.practicum.service.RequestsService;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("webmvc")
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
@WebMvcTest(controllers = RequestPrivateController.class)

public class RequestPrivateControllerWebMvcTest {
@Autowired
ObjectMapper mapper;

@Autowired
MockMvc mvc;

@MockBean
RequestsService service;

EventRequestStatusUpdateRequest patchRequest = new EventRequestStatusUpdateRequest();
@DisplayName("должен выбрасывать 400 когда запрос имеет некорректный путь")
@Test void throws400_whenQueryParamsIsEmpty() throws Exception {

    patchRequest.setStatus(EventState.CANCELED);

    mvc.perform(patch("/users/{userId}/events/bad/requests", 1)
            .contentType(MediaType.APPLICATION_JSON)
            .content(mapper.writeValueAsBytes(patchRequest)))
            .andExpect(status().is(400));
}

    @DisplayName("должен выбрасывать 500 когда запрос не имеет тело")
    @Test void throws500_whenQueryDoNotHaveBody() throws Exception {

        mvc.perform(patch("/users/{userId}/events/{eventId}/requests", 1, 1))
                .andExpect(status().is(500));
    }

}
