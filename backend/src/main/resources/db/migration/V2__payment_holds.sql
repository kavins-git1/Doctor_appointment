ALTER TABLE appointments
  MODIFY status ENUM('PENDING','CONFIRMED','CANCELLED','REJECTED','COMPLETED','NO_SHOW','EXPIRED') DEFAULT 'PENDING',
  ADD payment_status ENUM('CLINIC','PENDING','FAILED','AUTHORIZED','CAPTURED','EXPIRED','CANCELLED','REVIEW') NOT NULL DEFAULT 'CLINIC',
  ADD hold_until DATETIME(6),
  ADD amount_paise BIGINT,
  ADD checkout_patient BIGINT,
  ADD order_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin UNIQUE,
  ADD payment_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin UNIQUE,
  ADD INDEX expiring_holds(status,hold_until);

-- No gateway payload, clinical information or card data is retained.
CREATE TABLE razorpay_events(
 event_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
 received_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE payment_reviews(
 payment_id VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
 appointment_id BIGINT NOT NULL,
 reason VARCHAR(100) NOT NULL,
 created TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(appointment_id) REFERENCES appointments(id)
);
