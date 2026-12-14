package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.academicgroup.AcademicGroupEntity;
import com.gakkomobile.schedule.room.RoomEntity;
import com.gakkomobile.schedule.subject.SubjectEntity;
import com.gakkomobile.security.user.UserEntity;
import com.github.f4b6a3.uuid.UuidCreator;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "group_classes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
class GroupClassEntity {
    @Id
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private SubjectEntity subject;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "academic_groups_group_classes",
            joinColumns = @JoinColumn(name = "class_id"),
            inverseJoinColumns = @JoinColumn(name = "group_id")
    )
    private Set<AcademicGroupEntity> groups;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "group_class_lecturers",
            joinColumns = @JoinColumn(name = "class_id"),
            inverseJoinColumns = @JoinColumn(name = "lecturer_id")
    )
    @Builder.Default
    private Set<UserEntity> lecturers = new HashSet<>();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private RoomEntity room;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "is_one_time", nullable = false)
    private boolean oneTime;

    @OneToMany(mappedBy = "groupClass", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<ClassSlotEntity> slots = new HashSet<>();

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    public void addSlot(ClassSlotEntity slot) {
        slot.setGroupClass(this);
        slots.add(slot);
    }

    public void removeSlot(ClassSlotEntity slot) {
        slots.remove(slot);
    }

    @PrePersist
    protected void onCreate() {
        if (Objects.isNull(this.id)) {
            id = UuidCreator.getTimeOrderedEpoch();
        }
    }
}
