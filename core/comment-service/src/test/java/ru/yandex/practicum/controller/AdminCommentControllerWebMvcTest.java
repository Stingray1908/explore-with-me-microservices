package ru.yandex.practicum.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.dto.comments.CommentDto;
import ru.yandex.practicum.dto.comments.UpdateCommentByModeratorRequest;
import ru.yandex.practicum.enums.CommentStatus;
import ru.yandex.practicum.service.CommentService;

import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminCommentController.class)

public class AdminCommentControllerWebMvcTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    CommentService service;

    @Autowired
    ObjectMapper mapper;
    long commentId = 1;
    long eventId = 1;
    long authorId = 1;
    String authorName = "Name";
    String text = "text";
    CommentStatus pending = CommentStatus.PENDING;
    LocalDateTime createOn = LocalDateTime.of(1990, Month.MARCH, 4, 20, 20);
    LocalDateTime updateOn = LocalDateTime.of(1990, Month.MARCH, 4, 20, 20);

    CommentDto dto = CommentDto.builder()
            .text(text)
            .eventId(eventId)
            .authorId(authorId)
            .authorName(authorName)
            .status(pending)
            .createdOn(createOn)
            .updatedOn(updateOn).build();

    UpdateCommentByModeratorRequest moderatorRequest = new UpdateCommentByModeratorRequest(text, pending);

    @Test
    void returnListComments_whenRequestParamsIsEmpty() throws Exception {
        given(service.getCommentsByEventId(any(), anyInt(), anyInt())).willReturn(List.of(dto));

        mvc.perform(get("/admin/comments?"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].authorName").value(authorName));
    }

    @Test
    void returnUpdatedComment_whenCommentExists() throws Exception {
        given(service.updateCommentByModerator(any(), anyLong(), any())).willReturn(dto);

        mvc.perform(patch("/admin/comments/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsBytes(moderatorRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value(text));
    }

    @Test
    void returnStatusOk_whenDeleteAndCommentDoNotExists() throws Exception{

        mvc.perform(delete("/admin/comments/1"))
                        .andExpect(status().is(204));

        verify(service).deleteCommentByModerator(isNull(),eq(1L));
    }
}
