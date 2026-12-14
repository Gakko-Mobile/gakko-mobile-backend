package com.gakkomobile.user;

import com.gakkomobile.exception.ExceptionErrorConstants;
import com.gakkomobile.exception.ResourceNotFoundException;
import com.gakkomobile.user.dto.UserEntryResponseDTO;
import com.gakkomobile.user.exception.NotALecturerException;
import com.gakkomobile.user.exception.UserNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private UserService userService;

    @Test
    void searchUsers_WhenSearchingStudents_ShouldIncludeIndexAndFilterByStudentRole() {
        // given
        String searchQuery = "danisa";
        Pageable pageable = PageRequest.of(0, 10);

        UserEntity student = new UserEntity();
        student.setId(UUID.randomUUID());
        student.setEmail("danisa@gmail.com");
        student.setFirstName("Danisa");
        student.setLastName("Novikova");
        student.setIndexNumber("s12345");

        UserEntryResponseDTO expectedDto = new UserEntryResponseDTO(
                student.getId(), "danisa@gmail.com", "Novikova Danisa", "s12345"
        );

        when(userRepository.search(eq(searchQuery), eq(true), any(), eq(true), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(student)));
        when(userMapper.toDto(student)).thenReturn(expectedDto);

        // when
        Page<UserEntryResponseDTO> result = userService.searchUsers(
                Role.STUDENT, searchQuery, Role.STUDENT, pageable
        );

        // then
        assertThat(result.getContent()).containsExactly(expectedDto);
        ArgumentCaptor<Collection<Role>> rolesCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(userRepository).search(eq(searchQuery), eq(true), rolesCaptor.capture(), eq(true), eq(pageable));
        assertThat(rolesCaptor.getValue()).containsExactly(Role.STUDENT);
        verify(userMapper).toDto(student);
        verifyNoMoreInteractions(userRepository);
    }

    @Test
    void searchUsers_WhenSearchingLecturers_ShouldNotIncludeIndex() {
        // given
        String searchQuery = "kowalski";
        Pageable pageable = PageRequest.of(0, 10);

        UserEntity lecturer = new UserEntity();
        UserEntryResponseDTO expectedDto = new UserEntryResponseDTO(
                UUID.randomUUID(), "jan@pjatk.edu.pl", "Kowalski Jan", "emp123"
        );

        when(userRepository.search(eq(searchQuery), eq(true), any(), eq(false), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(lecturer)));
        when(userMapper.toDto(lecturer)).thenReturn(expectedDto);

        // when
        Page<UserEntryResponseDTO> result = userService.searchUsers(
                Role.STUDENT, searchQuery, Role.LECTURER, pageable
        );

        // then
        assertThat(result.getContent()).containsExactly(expectedDto);
        verify(userRepository).search(eq(searchQuery), eq(true), eq(List.of(Role.LECTURER)), eq(false), eq(pageable));
    }

    @Test
    void searchUsers_WhenSearchingOtherRolesAsAdmin_ShouldAllowFilter() {
        // given
        String searchQuery = "admin";
        Pageable pageable = PageRequest.of(0, 10);
        UserEntity employee = new UserEntity();
        UserEntryResponseDTO expectedDto = new UserEntryResponseDTO(
                UUID.randomUUID(), "emp@pjatk.edu.pl", "Nowak Anna", null
        );

        when(userRepository.search(eq(searchQuery), eq(true), any(), eq(false), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(employee)));
        when(userMapper.toDto(employee)).thenReturn(expectedDto);

        // when
        Page<UserEntryResponseDTO> result = userService.searchUsers(
                Role.ADMIN, searchQuery, Role.EMPLOYEE, pageable
        );

        // then
        assertThat(result.getContent()).containsExactly(expectedDto);
        verify(userRepository).search(eq(searchQuery), eq(true), eq(List.of(Role.EMPLOYEE)), eq(false), eq(pageable));
    }

    @Test
    void searchUsers_WhenSearchingOtherRolesAsNonAdmin_ShouldThrowForbidden() {
        // given
        Pageable pageable = PageRequest.of(0, 10);

        // when and then
        assertThatThrownBy(() -> userService.searchUsers(
                Role.STUDENT, "admin", Role.EMPLOYEE, pageable
        ))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining(ExceptionErrorConstants.FORBIDDEN)
                .satisfies(exception -> {
                    ResponseStatusException ex = (ResponseStatusException) exception;
                    assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
                });

        verifyNoInteractions(userRepository, userMapper);
    }

    @Test
    void searchUsers_WhenNoRoleAndNonAdmin_ShouldRestrictToStudentAndLecturer() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.search(isNull(), eq(true), any(), eq(true), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        // when
        userService.searchUsers(Role.EMPLOYEE, null, null, pageable);

        // then
        ArgumentCaptor<Collection<Role>> rolesCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(userRepository).search(isNull(), eq(true), rolesCaptor.capture(), eq(true), eq(pageable));
        assertThat(rolesCaptor.getValue()).containsExactlyInAnyOrderElementsOf(EnumSet.of(Role.STUDENT, Role.LECTURER));
    }

    @Test
    void searchUsers_WhenNoRoleAndAdmin_ShouldNotFilterByRole() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.search(isNull(), eq(false), any(), eq(true), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        // when
        userService.searchUsers(Role.ADMIN, null, null, pageable);

        // then
        verify(userRepository).search(isNull(), eq(false), any(), eq(true), eq(pageable));
    }

    @Test
    void searchUsers_ShouldReturnEmptyPage_WhenNoUsersFound() {
        // given
        Pageable pageable = PageRequest.of(0, 10);
        when(userRepository.search(eq("unknown"), eq(true), any(), eq(true), eq(pageable)))
                .thenReturn(Page.empty(pageable));

        // when
        Page<UserEntryResponseDTO> result = userService.searchUsers(
                Role.STUDENT, "unknown", Role.STUDENT, pageable
        );

        // then
        assertThat(result).isEmpty();
        verifyNoInteractions(userMapper);
    }

    @Test
    void existsByEmail_ShouldNotThrow_WhenUserExists() {
        // given
        when(userRepository.existsByEmail("jan@pjatk.edu.pl")).thenReturn(true);

        // when and then
        assertThatCode(() -> userService.existsByEmail("jan@pjatk.edu.pl")).doesNotThrowAnyException();
    }

    @Test
    void existsByEmail_ShouldThrowUserNotFound_WhenUserDoesNotExist() {
        // given
        when(userRepository.existsByEmail("unknown@pjatk.edu.pl")).thenReturn(false);

        // when and then
        assertThatThrownBy(() -> userService.existsByEmail("unknown@pjatk.edu.pl"))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void getLecturersByIds_ShouldReturnAllLecturers() {
        // given
        UserEntity first = userWithRole(Role.LECTURER);
        UserEntity second = userWithRole(Role.LECTURER);
        Set<UUID> ids = Set.of(first.getId(), second.getId());

        when(userRepository.findAllById(ids)).thenReturn(List.of(first, second));

        // when
        Set<UserEntity> result = userService.getLecturersByIds(ids);

        // then
        assertThat(result).containsExactlyInAnyOrder(first, second);
    }

    @Test
    void getLecturersByIds_ShouldThrowResourceNotFound_WhenAnyIdIsUnknown() {
        // given
        UserEntity known = userWithRole(Role.LECTURER);
        UUID unknownId = UUID.randomUUID();
        Set<UUID> ids = Set.of(known.getId(), unknownId);

        when(userRepository.findAllById(ids)).thenReturn(List.of(known));

        // when and then
        assertThatThrownBy(() -> userService.getLecturersByIds(ids))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage(ExceptionErrorConstants.LECTURER_NOT_FOUND.formatted(unknownId));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"STUDENT", "EMPLOYEE", "USER", "ADMIN"})
    void getLecturersByIds_ShouldThrowNotALecturer_WhenUserHasAnotherRole(Role role) {
        // given
        UserEntity lecturer = userWithRole(Role.LECTURER);
        UserEntity other = userWithRole(role);
        Set<UUID> ids = Set.of(lecturer.getId(), other.getId());

        when(userRepository.findAllById(ids)).thenReturn(List.of(lecturer, other));

        // when and then
        assertThatThrownBy(() -> userService.getLecturersByIds(ids))
                .isInstanceOf(NotALecturerException.class)
                .hasMessage(ExceptionErrorConstants.USER_IS_NOT_A_LECTURER.formatted(other.getId()));
    }

    private UserEntity userWithRole(Role role) {
        UserEntity user = new UserEntity();
        user.setId(UUID.randomUUID());
        user.setRole(role);
        return user;
    }

    @Test
    void updateAppLanguage_shouldPersistPolishAndEnglish() {
        UUID userId = UUID.randomUUID();
        UserEntity user = new UserEntity();
        user.setId(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        userService.updateAppLanguage(userId, AppLanguage.EN);
        assertThat(user.getAppLanguage()).isEqualTo(AppLanguage.EN);

        userService.updateAppLanguage(userId, AppLanguage.PL);
        assertThat(user.getAppLanguage()).isEqualTo(AppLanguage.PL);
        verify(userRepository, org.mockito.Mockito.times(2)).save(user);
    }

    @Test
    void updateAppLanguage_shouldRejectAMissingUser() {
        UUID userId = UUID.randomUUID();
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.updateAppLanguage(userId, AppLanguage.EN))
                .isInstanceOf(UserNotFoundException.class);
    }
}
