package com.devicemon.alertrule.listener;

import com.devicemon.common.access.DeviceProjectionStore;
import com.devicemon.common.kafka.EventJson;
import com.devicemon.events.DeviceSnapshotEvent;
import com.devicemon.events.Topics;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DeviceEventsListener {

    private final EventJson json;
    private final DeviceProjectionStore devices;

    @KafkaListener(topics = Topics.DEVICE_EVENTS, groupId = "alert-rule-service.device-projection")
    public void on(ConsumerRecord<String, String> record) {
        if (record.value() == null) {
            return; // tombstone
        }
        var e = json.read(record.value(), DeviceSnapshotEvent.class);
        devices.apply(e.deviceId(), e.status().name(), e.customerOrgId(), e.technicianIds(), e.version());
    }
}
