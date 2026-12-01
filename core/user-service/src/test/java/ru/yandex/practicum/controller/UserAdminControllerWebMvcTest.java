package ru.yandex.practicum.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.dto.user.NewUserRequest;
import ru.yandex.practicum.dto.user.UserDto;
import ru.yandex.practicum.error.exception.ConflictException;
import ru.yandex.practicum.service.UserService;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(controllers = UserAdminController.class)
public class UserAdminControllerWebMvcTest {

    @Autowired
    ObjectMapper mapper;

    @Autowired
    MockMvc mvc;

    @MockBean
    UserService service;

    private final String url = "/admin/users";

    Long id = 1L;
    String name = "Bob";
    String email = "email@mail.ru";
    NewUserRequest requestUser;

    UserDto dtoUser;

    @BeforeEach
    void setUp() {
        requestUser = new NewUserRequest(name, email);
        dtoUser = new UserDto(id, name, email);
    }

    @Test
    void returnBadRequest_whenUserHaveEmptyName() throws Exception {
        given(service.save(any())).willReturn(dtoUser);

        requestUser.setName("");
        mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());

        verify(service, never()).save(any());
    }

    @Test
    void returnBadRequest_whenUserHaveNameLengthOneSign() throws Exception {
        given(service.save(any())).willReturn(dtoUser);

        requestUser.setName("A");
        mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());

        verify(service, never()).save(any());
    }

    @Test
    void returnBadRequest_whenUserHaveEmptyEmail() throws Exception {
        given(service.save(any())).willReturn(dtoUser);

        requestUser.setEmail("");

        mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestUser)))
                .andExpect(status().isBadRequest());

        verify(service, never()).save(any());
    }

    @Test
    void throwsConflictException_whenServiceThrowsConflict() throws Exception {
        given(service.save(any())).willThrow(new ConflictException("conflict"));

        mvc.perform(post(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(requestUser)))
                .andExpect(status().isConflict());

        then(service).should().save(any());
        then(service).shouldHaveNoMoreInteractions();
    }
}
