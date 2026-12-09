--liquibase formatted sql

--changeset rishi:005-create-outbox
CREATE TABLE outbox_event (
                              id            BIGINT        NOT NULL AUTO_INCREMENT,
                              event_uid     VARCHAR(36)   NOT NULL,
                              event_type    VARCHAR(40)   NOT NULL,
                              booking_id    BIGINT        NOT NULL,
                              payload       VARCHAR(2000) NOT NULL,
                              created_at    DATETIME(6)   NOT NULL,
                              published_at  DATETIME(6)   NULL,
                              CONSTRAINT pk_outbox_event PRIMARY KEY (id),
                              CONSTRAINT uk_outbox_event_uid UNIQUE (event_uid)
);
CREATE INDEX ix_outbox_unpublished ON outbox_event (published_at, id);
--rollback DROP TABLE outbox_event;
