package com.devicemon.alertrule.dto;

import com.devicemon.events.ComparisonOperator;
import com.devicemon.events.Severity;

public record RuleCommand(String metricName, ComparisonOperator operator, double threshold,
                          Severity severity, boolean enabled) {
}
