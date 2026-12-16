package ru.kirill98.twitch_led.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.UserRole;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Setter
@Getter
@Entity
@Table(name = "twitch_user")
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class User {

    @Id
    @Column(name = "id")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "twitch_user_id_seq")
    @SequenceGenerator(name = "twitch_user_id_seq", sequenceName = "twitch_user_id_seq", allocationSize = 1)
    private Long id;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "username")
    private String username;

    @Column(name = "role")
    @Enumerated(EnumType.STRING)
    private UserRole userRole;

    @Column(name = "score")
    private BigDecimal score;

    @Column(name = "validation_passed_count")
    private int validationPassedCount;

    @Column(name = "validation_failed_count")
    private int validationFailedCount;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "last_validation_at")
    private LocalDateTime lastValidatedAt;

    @Column(name = "is_active")
    private boolean isActive;
}
