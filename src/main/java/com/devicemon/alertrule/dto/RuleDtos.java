package com.devicemon.alertrule.dto;

import com.devicemon.alertrule.entity.AlertRule;
import com.devicemon.events.ComparisonOperator;
import com.devicemon.events.Severity;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.Instant;
import java.util.UUID;

public final class RuleDtos {

    public static final String METRIC_NAME_PATTERN = "^[A-Za-z][A-Za-z0-9_.]{0,63}$";

    private RuleDtos() {
    }

    public record CreateRuleRequest(
            @NotNull UUID deviceId,
            @NotNull @Pattern(regexp = METRIC_NAME_PATTERN) String metricName,
            @NotNull ComparisonOperator operator,
            @NotNull Double threshold,
            @NotNull Severity severity,
            Boolean enabled) {

        public RuleCommand toCommand() {
            return new RuleCommand(metricName, operator, threshold, severity, enabled == null || enabled);
        }
    }

    public record UpdateRuleRequest(
            @NotNull @Pattern(regexp = METRIC_NAME_PATTERN) String metricName,
            @NotNull ComparisonOperator operator,
            @NotNull Double threshold,
            @NotNull Severity severity,
            @NotNull Boolean enabled) {

        public RuleCommand toCommand() {
            return new RuleCommand(metricName, operator, threshold, severity, enabled);
        }
    }

    public record RuleResponse(UUID id, UUID deviceId, String metricName, ComparisonOperator operator,
                               double threshold, Severity severity, boolean enabled, long version,
                               Instant createdAt, Instant updatedAt) {

        public static RuleResponse from(AlertRule r) {
            return new RuleResponse(r.getId(), r.getDeviceId(), r.getMetricName(), r.getOperator(),
                    r.getThreshold(), r.getSeverity(), r.isEnabled(), r.getVersion(), r.getCreatedAt(),
                    r.getUpdatedAt());
        }
    }
}
