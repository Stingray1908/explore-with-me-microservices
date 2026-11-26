package ru.yandex.practicum.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.dto.user.NewUserRequest;
import ru.yandex.practicum.error.exception.ConflictException;
import ru.yandex.practicum.error.exception.NotFoundException;
import ru.yandex.practicum.mapper.UserMapper;
import ru.yandex.practicum.repo.UserRepository;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class UserServiceMockitoUnitTest {

    @Mock
    private UserRepository repo;

    @Spy
    private final UserMapper mapper = new UserMapper();

    @InjectMocks
    private UserServiceImp service;

    private final NewUserRequest request = new NewUserRequest("Bill", "Bill@Email.en");


    @Test
    void throwConflictException_whenSaveUserWithEmailAlreadyExists() {
        when(repo.existsByEmail(request.getEmail())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.save(request));

        verify(repo, never()).save(any());
        verify(mapper, never()).toEntity(any());
    }

    @Test
    void throwNotFoundException_whenDeleteByIdNotExists() {
        when(repo.deleteByIdAndReturnRow(anyLong())).thenReturn(0);

        assertThrows(NotFoundException.class, () -> service.deleteById(1L));

        verify(repo).deleteByIdAndReturnRow(anyLong());
    }
}
