package ru.yandex.practicum.repo;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import ru.yandex.practicum.entity.Comment;
import ru.yandex.practicum.enums.CommentStatus;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class CommentRepositoryTest {

    @Autowired
    CommentRepository repo;

    Pageable pageable = PageRequest.of(0, 10);

    Comment comment(long authorId, long eventId, CommentStatus status) {
        Comment c = new Comment();
        c.setAuthorId(authorId);
        c.setEventId(eventId);
        c.setText("text from author %d for event %d".formatted(authorId, eventId));
        c.setStatus(status);
        c.setCreatedOn(LocalDateTime.now());
        return c;
    }

    @Nested
    class Save {

        @Test
        void save_generatesIdForNewComment() {
            Comment saved = repo.save(comment(1L, 1L, CommentStatus.PENDING));

            assertThat(saved.getId()).isNotNull();
        }

        @Test
        void save_updatesExistingComment() {
            Comment saved = repo.save(comment(3L, 1L, CommentStatus.PENDING));

            saved.setStatus(CommentStatus.REJECTED);
            repo.save(saved);

            assertThat(repo.findById(saved.getId()))
                    .isPresent()
                    .get()
                    .extracting(Comment::getStatus)
                    .isEqualTo(CommentStatus.REJECTED);
        }
    }

    @Nested
    class FindByEventIdAndStatus {

        @Test
        void findByEventIdAndStatus_returnsOnlyPendingOfEvent() {
            repo.save(comment(1L, 1L, CommentStatus.PENDING));
            repo.save(comment(2L, 1L, CommentStatus.PENDING));
            repo.save(comment(3L, 1L, CommentStatus.APPROVED)); // ловушка: не должен попасть

            List<Comment> comments = repo.findByEventIdAndStatus(1L, CommentStatus.PENDING, pageable);

            assertThat(comments).hasSize(2);
            assertThat(comments)
                    .extracting(Comment::getStatus)
                    .containsOnly(CommentStatus.PENDING);
        }
    }
}
