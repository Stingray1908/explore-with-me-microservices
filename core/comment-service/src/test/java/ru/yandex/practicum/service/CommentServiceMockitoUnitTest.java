package ru.yandex.practicum.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import ru.yandex.practicum.dto.comments.NewCommentDto;
import ru.yandex.practicum.dto.comments.UpdateCommentByAuthorRequest;
import ru.yandex.practicum.dto.user.UserShortDto;
import ru.yandex.practicum.entity.Comment;
import ru.yandex.practicum.enums.CommentStatus;
import ru.yandex.practicum.error.exception.NotFoundException;
import ru.yandex.practicum.feigns.event.EventsPublicFeign;
import ru.yandex.practicum.feigns.user.UserAdminFeign;
import ru.yandex.practicum.repo.CommentRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.BDDMockito.*;

@Tag("unit")
@MockitoSettings(strictness = Strictness.STRICT_STUBS)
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
        assertThat(commentCaptor.getValue()).isEqualTo(comment);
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
        verify(commentRepo).findById(comment.getId());
        verify(userFeign).getById(10L);
        verifyNoMoreInteractions(commentRepo, userFeign);
    }


    // BDD Mockito
    @DisplayName("Выбрасывает NotFoundException когда комментарий не обнаружен")
    @Test
    void throwNotFoundException_whenCommentNotFound() {
        willThrow(NotFoundException.class).given(commentRepo).findById(1L);

        assertThrows(NotFoundException.class,
                () -> service.deleteCommentByModerator(10L, 1L));

        verify(commentRepo).findById(1L);
        verify(commentRepo, never()).deleteById(1L);
        verifyNoMoreInteractions(commentRepo);
    }

    @DisplayName("Должен сохранить корректный комментарий")
    @Test
    void shouldSaveComment_whenRequestForAddingIsValid() {

        NewCommentDto cDto = new NewCommentDto();
        cDto.setText("text");

        given(userFeign.getById(1L)).willReturn(new UserShortDto(1L, "Bob"));
        given(eventFeign.getEventByIdInside(1L)).willReturn(new ResponseEntity<>(HttpStatus.OK));
        willAnswer(inv -> {
            Comment comment = inv.getArgument(0);
            comment.setId(99L);
            return comment;
        }).given(commentRepo).save(any());

        var result = service.addComment(1L, 1L, cDto);
        assertThat(result.getAuthorName()).isEqualTo("Bob");


        verify(commentRepo).save(commentCaptor.capture());
        Comment comment = commentCaptor.getValue();
        assertThat(comment.getId    ()).isEqualTo(99L);
        assertThat(comment.getText()).isEqualTo("text");

        InOrder order = inOrder(userFeign, eventFeign, commentRepo);
        order.verify(userFeign).getById(anyLong());
        order.verify(eventFeign).getEventByIdInside(anyLong());
        order.verify(commentRepo).save(any());
    }

}
