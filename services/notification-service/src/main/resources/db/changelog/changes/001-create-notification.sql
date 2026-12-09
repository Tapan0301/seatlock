--liquibase formatted sql

--changeset rishi:001-create-notification
CREATE TABLE notification (
      id          BIGINT       NOT NULL AUTO_INCREMENT,
      event_uid   VARCHAR(36)  NOT NULL,
      event_type  VARCHAR(40)  NOT NULL,
      booking_id  BIGINT       NOT NULL,
      user_id     VARCHAR(64)  NOT NULL,
      message     VARCHAR(500) NOT NULL,
      created_at  DATETIME(6)  NOT NULL,
      CONSTRAINT pk_notification PRIMARY KEY (id),
      CONSTRAINT uk_notification_event UNIQUE (event_uid)
);
CREATE INDEX ix_notification_user ON notification (user_id, created_at);
--rollback DROP TABLE notification;
