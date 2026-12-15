package com.gakkomobile.security.user;

import static com.gakkomobile.common.exception.ExceptionErrorConstants.USER_NOT_FOUND;
import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.common.exception.ResourceNotFoundException;
import com.gakkomobile.security.user.dto.UserEntryResponseDTO;
import com.gakkomobile.security.user.exception.NotALecturerException;
import com.gakkomobile.security.user.exception.UserNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserService {
    private static final Set<Role> PUBLIC_ROLES = EnumSet.of(Role.STUDENT, Role.LECTURER);

    private final UserRepository repository;
    private final UserMapper userMapper;

    public void existsByEmail(String email) {
        if (!repository.existsByEmail(email)) {
            throw new UserNotFoundException(email);
        }
    }

    public Set<UserEntity> getLecturersByIds(Set<UUID> ids) {
        Set<UserEntity> users = new HashSet<>(repository.findAllById(ids));

        Set<UUID> foundIds = users.stream()
                .map(UserEntity::getId)
                .collect(Collectors.toSet());

        ids.stream()
                .filter(id -> !foundIds.contains(id))
                .findFirst()
                .ifPresent(id -> {
                    throw new ResourceNotFoundException(ExceptionErrorConstants.LECTURER_NOT_FOUND.formatted(id));
                });

        users.stream()
                .filter(user -> user.getRole() != Role.LECTURER)
                .findFirst()
                .ifPresent(user -> {
                    throw new NotALecturerException(
                            ExceptionErrorConstants.USER_IS_NOT_A_LECTURER.formatted(user.getId())
                    );
                });

        return users;
    }

    @Transactional(readOnly = true)
    public Page<UserEntryResponseDTO> searchUsers(
            Role callerRole,
            String nameIndexSearch,
            Role selectedRole,
            Pageable pageable
    ) {
        Collection<Role> roles = resolveVisibleRoles(callerRole, selectedRole);
        boolean filterByRole = Objects.nonNull(roles);
        boolean includeIndex = !filterByRole || roles.contains(Role.STUDENT);

        return repository.search(
                        nameIndexSearch,
                        filterByRole,
                        filterByRole ? roles : List.of(Role.STUDENT),
                        includeIndex,
                        pageable
                )
                .map(userMapper::toDto);
    }

    private Collection<Role> resolveVisibleRoles(Role callerRole, Role selectedRole) {
        if (Objects.nonNull(selectedRole)) {
            if (!PUBLIC_ROLES.contains(selectedRole) && callerRole != Role.ADMIN) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        ExceptionErrorConstants.FORBIDDEN
                );
            }
            return List.of(selectedRole);
        }

        if (callerRole == Role.ADMIN) {
            return null;
        }

        return PUBLIC_ROLES;
    }

    public void updateAppLanguage(UUID userId, AppLanguage language) {

        UserEntity user = repository.findById(userId)
                .orElseThrow(UserNotFoundException::new);
        user.setAppLanguage(language);
        repository.save(user);
    }

    public Map<UUID, UserEntity> getUsersDictionaryByIds(Set<UUID> ids) {

        return repository.findAllById(ids).stream()
                .collect(Collectors.toMap(UserEntity::getId, Function.identity()));
    }

    public UserEntity requireUser(UUID userId) {

        return repository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(String.format(USER_NOT_FOUND, userId)));
    }
}
