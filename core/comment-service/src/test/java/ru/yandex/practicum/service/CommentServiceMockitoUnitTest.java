package ru.yandex.practicum.service;


import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.dto.comments.UpdateCommentByAuthorRequest;
import ru.yandex.practicum.dto.user.UserShortDto;
import ru.yandex.practicum.entity.Comment;
import ru.yandex.practicum.enums.CommentStatus;
import ru.yandex.practicum.feigns.event.EventsPublicFeign;
import ru.yandex.practicum.feigns.user.UserAdminFeign;
import ru.yandex.practicum.repo.CommentRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
public class CommentServiceMockitoUnitTest {

    @Captor
    ArgumentCaptor<Comment> commentCaptor;

    @Mock
    CommentRepository commentRepo;

    @Mock
    UserAdminFeign userFeign;

    @Mock
    EventsPublicFeign eventFeign;

    @InjectMocks
    CommentServiceImpl service;

    @BeforeEach
    void setUp() {

    }

    @DisplayName("Должен обновить коммент, если автор отправил валидный запрос")
    @Test
    void shouldUpdateCommentText_whenAuthorUpdatesValidRequest() {
        Comment comment = new Comment();
        comment.setId(1L);
        comment.setAuthorId(10L);
        comment.setStatus(CommentStatus.PENDING);
        UserShortDto userDto = new UserShortDto(comment.getAuthorId(), "Bob");
        UpdateCommentByAuthorRequest request = new UpdateCommentByAuthorRequest();

        when(commentRepo.findById(comment.getId())).thenReturn(Optional.of(comment));
        when(userFeign.getById(10L)).thenReturn(userDto);

        service.updateCommentByAuthor(userDto.getId(), comment.getId(), request);

        verify(commentRepo).save(commentCaptor.capture());
        assertThat(commentCaptor.getValue())
                .isEqualTo(comment);
    }

    @DisplayName("Должен првервать выполнение, если feign клиент выбросил исключение")
    @Test
    void shouldInterruptUpdating_whenFeignThrowException() {
        Comment comment = new Comment();
        comment.setId(1L);
        comment.setAuthorId(10L);
        comment.setStatus(CommentStatus.PENDING);
        UserShortDto userDto = new UserShortDto(comment.getAuthorId(), "Bob");
        UpdateCommentByAuthorRequest request = new UpdateCommentByAuthorRequest();

        when(commentRepo.findById(comment.getId())).thenReturn(Optional.of(comment));
        when(userFeign.getById(10L)).thenThrow(new RuntimeException());

        assertThrows(RuntimeException.class, () ->
                service.updateCommentByAuthor(userDto.getId(), comment.getId(), request));
        verifyNoMoreInteractions(commentRepo, userFeign);
    }
}
