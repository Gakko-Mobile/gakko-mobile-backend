package com.gakkomobile.security.user;

import com.gakkomobile.security.auth.dto.UserCreatedEvent;
import com.gakkomobile.schedule.academicgroup.GroupMembershipEntity;
import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.AfterDomainEventPublication;
import org.springframework.data.domain.DomainEvents;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UserEntity implements UserDetails {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "role", nullable = false)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Enumerated(EnumType.STRING)
    private Role role;

    @Enumerated(EnumType.STRING)
    @Column(name = "app_language", nullable = false, length = 3)
    private AppLanguage appLanguage = AppLanguage.PL;

    @Column(name = "email", unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "first_name", length = 100, nullable = false)
    private String firstName;

    @Column(name = "last_name", length = 100, nullable = false)
    private String lastName;

    @Column(name = "index_number", unique = true, length = 20)
    private String indexNumber;

    @Column(name = "pesel", unique = true, length = 11)
    private String pesel;

    @Column(name = "biometric_token", columnDefinition = "TEXT")
    private String biometricToken;

    @Column(name = "refresh_token", columnDefinition = "TEXT", unique = true)
    private String refreshToken;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled = false;

    @Column(name = "mfa_secret", length = 100)
    private String mfaSecret;

    @Column(name = "password_changed_at", nullable = false)
    private OffsetDateTime passwordChangedAt;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<GroupMembershipEntity> groupMemberships = new HashSet<>();

    @Transient
    private final List<Object> domainEvents = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (Objects.isNull(this.id)) {
            this.id = UuidCreator.getTimeOrderedEpoch();
        }

        if (Objects.isNull(this.passwordChangedAt)) {
            this.passwordChangedAt = OffsetDateTime.now();
        }

        registerCreatedEvent();
    }

    public void registerCreatedEvent() {

        this.domainEvents.add(new UserCreatedEvent(this.getId()));
    }

    // JPA use this method - DO NOT DELETE
    @DomainEvents
    public Collection<Object> domainEvents() {

        return List.copyOf(this.domainEvents);
    }

    // JPA use this method - DO NOT DELETE
    @AfterDomainEventPublication
    public void clearDomainEvents() {

        this.domainEvents.clear();
    }

    @Override
    public @NullMarked Collection<? extends GrantedAuthority> getAuthorities() {

        return List.of(
                new SimpleGrantedAuthority(role.name()),
                new SimpleGrantedAuthority("ROLE_" + role.name())
        );
    }

    @Override
    public @Nullable String getPassword() {
        return passwordHash;
    }

    @Override
    public @NullMarked String getUsername() {
        return email;
    }
}
