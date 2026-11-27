package ru.yandex.practicum.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.Tag;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import ru.yandex.practicum.dto.user.NewUserRequest;
import ru.yandex.practicum.error.exception.ConflictException;
import ru.yandex.practicum.error.exception.NotFoundException;
import ru.yandex.practicum.mapper.UserMapper;
import ru.yandex.practicum.repo.UserRepository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@Tag("unit")
@MockitoSettings(strictness = Strictness.WARN)
@ExtendWith(MockitoExtension.class)
public class UserServiceMockitoUnitTest {

    @Mock
    UserRepository repo;

    @Spy
    final UserMapper mapper = new UserMapper();

    @InjectMocks
    UserServiceImp service;

    final NewUserRequest request = new NewUserRequest("Bill", "Bill@Email.en");


    @DisplayName("Выбрасывет ConflictException, при регистрации пользователя с занятым Email")
    @Test
    void throwConflictException_whenEmailAlreadyExists() {
        when(repo.existsByEmail(request.getEmail())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.save(request));

        verify(repo, never()).save(any());
        verify(mapper, never()).toEntity(any());
    }

    @DisplayName("Выбрасывает NotFoundException, при удалении с несуществующим id")
    @Test
    void throwNotFoundException_whenIdNotExists() {
        when(repo.deleteByIdAndReturnRow(anyLong())).thenReturn(0);

        assertThrows(NotFoundException.class, () -> service.deleteById(1L));

        verify(repo).deleteByIdAndReturnRow(anyLong());
    }
}
