# Prescripto

See the [project structure and booking flow](STRUCTURE.md).

React JSX, Spring Boot 3 and MySQL. Patients book appointments, doctors manage schedules and visits, and administrators verify doctors. Fees are in INR and schedules use India time.

## Run locally

1. Install Java 21, Maven, MySQL 8 and Node.js 24. Create a MySQL database and give the application user permission to run Flyway migrations on it. Back up existing data before upgrading. Spring applies V2 and V3 automatically at startup.
2. Set the backend environment variables below in your shell or IntelliJ run configuration. Keep credentials outside Git. Restart the backend after changes.
3. Open backend/pom.xml in IntelliJ and run app.Application, or run `mvn -f backend/pom.xml spring-boot:run` from the project root.
4. In another terminal run `cd frontend`, `npm ci`, then `npm run dev`. Open http://localhost:5173. Vite proxies /api to port 8080.

## Local and deployment settings

| Backend variable | Value |
| --- | --- |
| DB_URL | MySQL JDBC URL, for example `jdbc:mysql://localhost:3306/prescripto` |
| DB_USER, DB_PASSWORD | Application database credentials |
| JWT_SECRET | A strong random secret of at least 32 bytes |
| ADMIN_EMAIL, ADMIN_PASSWORD | Initial administrator credentials |
| PORT | Defaults to 8080 |
| RAZORPAY_KEY_ID | Test Mode key starting with `rzp_test_` |
| RAZORPAY_KEY_SECRET | Matching Test Mode secret |
| RAZORPAY_WEBHOOK_SECRET | Separate secret shared with the Test Mode webhook |
| PAYMENT_HOLD_MINUTES | Integer from 1 to 60, default 10. The hold ends by the appointment start. |

Use backend/ as the Docker service root and frontend/ as the Vercel root. Set RAILWAY_API_ORIGIN on Vercel to the backend HTTPS origin without /api. Keep all payment variables on the backend. Only the public key ID goes to Checkout. Use the same Test Mode account across restarts for outstanding orders.

Missing payment credentials or a live key disable Checkout. Patients see an availability message and can request a pay-at-clinic appointment for doctor approval. Existing online holds still expire.

## Try a test payment

1. In Razorpay Test Mode, generate test keys and enable automatic capture. Configure a webhook at `POST https://<api-host>/api/public/razorpay/webhook` using the separate webhook secret. For local testing use a reachable HTTPS forwarding URL to the same path on port 8080. Razorpay cannot reach localhost directly.
2. Subscribe to payment.authorized, payment.captured, payment.failed and order.paid. Preserve the raw request body, X-Razorpay-Signature and X-Razorpay-Event-Id through any proxy.
3. Sign in as a patient, choose an approved doctor with available hours and select a future slot. Start Checkout. Use only a [Razorpay test card](https://razorpay.com/docs/payments/payments/test-card-details/) such as Visa `4100 2800 0000 1007`, a future expiry and a dummy three-digit CVV. Select Success on the test page or enter a test OTP if prompted.
4. Check My appointments for PENDING and CAPTURED. Sign in as the doctor and accept to confirm, or select Reject and refund to release the slot and request a full test refund. Return to the patient dashboard, then check the Test Mode dashboard for the matching amount, captured payment and successful webhook delivery. No real funds move.
5. Try another slot and close Checkout or select failure. Retry from My appointments before the timer ends. The original order and fee are reused. After expiry, select a new slot.

## Payment rules

The booking transaction checks schedule and overlap, locks the doctor and patient, and reserves the slot. The stored consultation fee in rupees is multiplied by 100 for the [order](https://razorpay.com/docs/api/orders/create/). Only amount, currency and a random receipt are sent for order creation.

The backend validates the [Checkout signature](https://razorpay.com/docs/payments/payment-gateway/web-integration/standard/integration-steps/) or [signed webhook](https://razorpay.com/docs/webhooks/validate-test/) and [fetches the payment](https://razorpay.com/docs/api/payments/fetch-with-id/). Authorization alone leaves the appointment pending. A matching capture during the hold keeps the slot reserved until the doctor decides. Only doctor acceptance confirms it. Repeated deliveries are safe.

To change an online appointment, cancel and book again. Paid cancellations, extra captures and captures after release go to the admin review list. Review the payment ID in Razorpay before handling any refund manually. Doctor rejection of a paid request automatically queues a [full refund](https://razorpay.com/docs/api/refunds/create-normal/) with a stable idempotency key. Keep the backend running. It checks [refund status](https://razorpay.com/docs/api/refunds/fetch-with-id/) every minute while pending. Only processed refunds show REFUNDED. Failure or repeated gateway errors trigger administrator review.

## Local tests

Run `node --test frontend/test/checkout.test.mjs` and `npm run build --prefix frontend`. For the backend run `mvn -f backend/pom.xml package` with Java 21. The gateway tests use simulated responses.

To include the nine MySQL integration tests, create a **disposable** local schema named prescripto_payment_test and use test-only database and application credentials. Set PAYMENT_TEST_DB_URL to `jdbc:mysql://127.0.0.1:3306/prescripto_payment_test` (adjust port as needed) before running Maven. These tests write fixtures and skip without the dedicated URL. They use a mock gateway and require no Razorpay account.
