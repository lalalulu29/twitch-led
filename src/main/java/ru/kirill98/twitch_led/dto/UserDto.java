package ru.kirill98.twitch_led.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.kirill98.twitch_led.enums.UserRole;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class UserDto {

    private String userId;
    private String username;

    @Builder.Default
    @JsonProperty("user_role")
    private UserRole userRole = UserRole.USER;

    @Builder.Default
    private BigDecimal score = BigDecimal.ONE;

    @JsonProperty("validation_passed_count")
    private int validationPassedCount;

    @JsonProperty("validation_failed_count")
    private int validationFailedCount;

    @Builder.Default
    @JsonProperty("created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonProperty("last_validation_at")
    private LocalDateTime lastValidatedAt;

    @Builder.Default
    @JsonProperty("is_active")
    private Boolean isActive = true;
}
