package com.devicemon.alertrule.entity;

import com.devicemon.events.ComparisonOperator;
import com.devicemon.events.Severity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "alert_rule")
@NoArgsConstructor(access = AccessLevel.PROTECTED) // JPA
@Getter
public class AlertRule {

    @Id
    private UUID id;

    /** Immutable: moving a rule to another device is semantically a new rule. */
    @Column(nullable = false, updatable = false)
    private UUID deviceId;

    @Column(nullable = false, length = 64)
    private String metricName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ComparisonOperator operator;

    @Column(nullable = false)
    private double threshold;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Severity severity;

    @Column(nullable = false)
    private boolean enabled;

    @Version
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    public static AlertRule create(UUID deviceId, String metricName, ComparisonOperator operator,
                                   double threshold, Severity severity, boolean enabled) {
        AlertRule r = new AlertRule();
        r.id = UUID.randomUUID();
        r.deviceId = deviceId;
        r.createdAt = Instant.now();
        r.change(metricName, operator, threshold, severity, enabled);
        return r;
    }

    public void change(String metricName, ComparisonOperator operator, double threshold,
                       Severity severity, boolean enabled) {
        this.metricName = metricName;
        this.operator = operator;
        this.threshold = threshold;
        this.severity = severity;
        this.enabled = enabled;
        this.updatedAt = Instant.now();
    }

    public long getVersion() { return version == null ? 0 : version; }
}
