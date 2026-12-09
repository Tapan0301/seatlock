CREATE DATABASE IF NOT EXISTS booking_db;
CREATE DATABASE IF NOT EXISTS payment_db;
CREATE DATABASE IF NOT EXISTS notification_db;

CREATE USER IF NOT EXISTS 'booking'@'%' IDENTIFIED BY 'booking';
CREATE USER IF NOT EXISTS 'payment'@'%' IDENTIFIED BY 'payment';
CREATE USER IF NOT EXISTS 'notification'@'%' IDENTIFIED BY 'notification';

GRANT ALL PRIVILEGES ON booking_db.* TO 'booking'@'%';
GRANT ALL PRIVILEGES ON payment_db.* TO 'payment'@'%';
GRANT ALL PRIVILEGES ON notification_db.* TO 'notification'@'%';
FLUSH PRIVILEGES;