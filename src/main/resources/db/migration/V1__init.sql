CREATE TABLE alert_rule (
    id           UUID PRIMARY KEY,
    device_id    UUID             NOT NULL,
    metric_name  VARCHAR(64)      NOT NULL,
    operator     VARCHAR(16)      NOT NULL,
    threshold    DOUBLE PRECISION NOT NULL,
    severity     VARCHAR(16)      NOT NULL,
    enabled      BOOLEAN          NOT NULL,
    version      BIGINT           NOT NULL,
    created_at   TIMESTAMPTZ      NOT NULL,
    updated_at   TIMESTAMPTZ      NOT NULL,
    CONSTRAINT alert_rule_operator_chk CHECK (operator IN ('GREATER_THAN', 'LESS_THAN', 'EQUALS')),
    CONSTRAINT alert_rule_severity_chk CHECK (severity IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL'))
);
CREATE INDEX alert_rule_device_metric_idx ON alert_rule (device_id, metric_name);

-- Device read model (status + access) from device.events, used by common DeviceProjectionStore
CREATE TABLE device_projection (
    device_id       UUID PRIMARY KEY,
    status          VARCHAR(16) NOT NULL,
    customer_org_id UUID,                     -- owning customer organization
    version         BIGINT      NOT NULL
);
CREATE INDEX device_projection_org_idx ON device_projection (customer_org_id);

CREATE TABLE device_projection_technician (
    device_id     UUID NOT NULL REFERENCES device_projection (device_id) ON DELETE CASCADE,
    technician_id UUID NOT NULL,
    PRIMARY KEY (device_id, technician_id)
);
CREATE INDEX device_projection_technician_tech_idx ON device_projection_technician (technician_id);

-- Transactional outbox (see platform-common OutboxWriter / OutboxRelay)
CREATE TABLE outbox_event (
    id           BIGSERIAL PRIMARY KEY,
    topic        VARCHAR(200) NOT NULL,
    message_key  VARCHAR(200) NOT NULL,
    payload      TEXT,
    trace_parent VARCHAR(64),                    -- W3C traceparent of the originating request
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at TIMESTAMPTZ
);
CREATE INDEX outbox_unpublished_idx ON outbox_event (id) WHERE published_at IS NULL;
