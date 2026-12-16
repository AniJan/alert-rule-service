package com.devicemon.alertrule.repository;

import com.devicemon.alertrule.entity.AlertRule;
import com.devicemon.common.access.DeviceAccessSql;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AlertRuleRepository extends JpaRepository<AlertRule, UUID> {

    String VISIBLE_RULES = """
            FROM alert_rule r
             WHERE (CAST(:deviceId AS uuid) IS NULL OR r.device_id = CAST(:deviceId AS uuid))
               AND (CAST(:metricName AS varchar) IS NULL OR r.metric_name = CAST(:metricName AS varchar))
               AND (:admin = TRUE OR r.device_id IN (""" + DeviceAccessSql.ACCESSIBLE_DEVICE_IDS + "))";

    /** Native: the access filter joins the local device projection (not a JPA entity). */
    @Query(nativeQuery = true,
            value = "SELECT r.* " + VISIBLE_RULES + " ORDER BY r.created_at DESC",
            countQuery = "SELECT count(*) " + VISIBLE_RULES)
    Page<AlertRule> searchVisible(@Param("deviceId") UUID deviceId,
                                  @Param("metricName") String metricName,
                                  @Param("admin") boolean admin,
                                  @Param("orgId") UUID orgId,
                                  @Param("userId") UUID userId,
                                  Pageable pageable);
}
