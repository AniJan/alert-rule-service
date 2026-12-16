package com.devicemon.alertrule.service;

import com.devicemon.alertrule.dto.RuleCommand;
import com.devicemon.alertrule.entity.AlertRule;
import com.devicemon.alertrule.repository.AlertRuleRepository;
import com.devicemon.common.access.DeviceProjectionStore;
import com.devicemon.common.outbox.OutboxWriter;
import com.devicemon.common.security.CurrentUser;
import com.devicemon.common.security.Roles;
import com.devicemon.common.web.BusinessRuleException;
import com.devicemon.common.web.NotFoundException;
import com.devicemon.events.DeviceStatus;
import com.devicemon.events.RuleSnapshotEvent;
import com.devicemon.events.Topics;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * ADMIN manages all rules; CUSTOMER users manage rules of their organization's devices; a TECHNICIAN can read
 * rules of devices assigned to him (to understand why an alert fired) but cannot change them.
 */
@Service
@RequiredArgsConstructor
public class RuleService {

    private final AlertRuleRepository repository;
    private final DeviceProjectionStore devices;
    private final OutboxWriter outbox;

    @Transactional
    public AlertRule create(CurrentUser user, UUID deviceId, RuleCommand cmd) {
        String status = devices.findStatus(deviceId).orElseThrow(() -> new BusinessRuleException(
                "device-unknown",
                "Device %s is unknown (it may have been registered a moment ago, retry shortly)".formatted(deviceId)));
        requireManage(user, deviceId);
        if (DeviceStatus.valueOf(status) == DeviceStatus.INACTIVE) {
            throw new BusinessRuleException("device-inactive", "Cannot add a rule to inactive device " + deviceId);
        }
        AlertRule rule = repository.saveAndFlush(AlertRule.create(deviceId, normalize(cmd.metricName()),
                cmd.operator(), cmd.threshold(), cmd.severity(), cmd.enabled()));
        publish(rule, false);
        return rule;
    }

    @Transactional(readOnly = true)
    public AlertRule get(CurrentUser user, UUID id) {
        AlertRule rule = load(id);
        if (!devices.canAccess(user, rule.getDeviceId())) {
            throw new NotFoundException("Rule", id);
        }
        return rule;
    }

    @Transactional(readOnly = true)
    public Page<AlertRule> search(CurrentUser user, UUID deviceId, String metricName, Pageable pageable) {
        // Fixed ORDER BY in the native query: client sort parameters are ignored.
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        return repository.searchVisible(deviceId, metricName == null ? null : normalize(metricName),
                user.isAdmin(), callerOrgId(user), user.id(), unsorted);
    }

    @Transactional
    public AlertRule update(CurrentUser user, UUID id, Long expectedVersion, RuleCommand cmd) {
        AlertRule rule = get(user, id);
        requireManage(user, rule.getDeviceId());
        if (expectedVersion != null && expectedVersion != rule.getVersion()) {
            throw new ObjectOptimisticLockingFailureException(AlertRule.class, id);
        }
        rule.change(normalize(cmd.metricName()), cmd.operator(), cmd.threshold(), cmd.severity(), cmd.enabled());
        repository.flush();
        publish(rule, false);
        return rule;
    }

    @Transactional
    public void delete(CurrentUser user, UUID id) {
        AlertRule rule = get(user, id);
        requireManage(user, rule.getDeviceId());
        repository.delete(rule);
        publish(rule, true);
        // Null value after the "deleted" snapshot lets compaction drop the key eventually.
        outbox.appendTombstone(Topics.RULE_EVENTS, id.toString());
    }

    private static UUID callerOrgId(CurrentUser user) {
        return user.hasRole(Roles.CUSTOMER) ? user.customerOrgId() : null;
    }

    private AlertRule load(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException("Rule", id));
    }

    private void requireManage(CurrentUser user, UUID deviceId) {
        if (devices.canManage(user, deviceId)) {
            return;
        }
        if (devices.canAccess(user, deviceId)) {
            throw new AccessDeniedException("Read-only access to rules of device " + deviceId);
        }
        throw new NotFoundException("Device", deviceId);
    }

    private void publish(AlertRule r, boolean deleted) {
        long version = deleted ? r.getVersion() + 1 : r.getVersion();
        var event = new RuleSnapshotEvent(UUID.randomUUID(), r.getId(), version, r.getDeviceId(),
                r.getMetricName(), r.getOperator(), r.getThreshold(), r.getSeverity(), r.isEnabled(), deleted,
                Instant.now());
        outbox.append(Topics.RULE_EVENTS, r.getId().toString(), event);
    }

    static String normalize(String metricName) {
        return metricName.trim().toLowerCase(Locale.ROOT);
    }
}
