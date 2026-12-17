# Prescripto code guide

Start with [App.jsx](frontend/src/App.jsx) to see which screen opens for each URL. Start with [Application.java](backend/src/main/java/app/Application.java) to see how Spring Boot starts. The deployment roots remain `frontend` for Vercel and `backend` for Railway.

## Backend packages

Open [app](backend/src/main/java/app) in IntelliJ. Each feature uses the same request path through the backend.

| Package | Responsibility |
| --- | --- |
| controller | HTTP routes, request binding and responses |
| service | Business rules, transactions, scheduling and payment processing |
| repository | MySQL queries, row mapping and locking with Spring JDBC |
| model | Slot, Visit, Reservation and RefundJob records |
| dto | BookingResponse and CheckoutOrder returned to the frontend |
| integration | Razorpay HTTP client |
| config | Spring Security, administrator bootstrap and payment settings |
| security | Current user and role checks |
| exception | API errors and exception handling |
| util | Common input validation |

## Where to edit a feature

| Feature | React under frontend/src | Spring Boot under backend/src/main/java/app |
|---|---|---|
| Home and clinic information | pages/Home.jsx, pages/ClinicInfo.jsx | controller/DoctorController.java |
| Doctor search and cards | pages/DoctorDirectory.jsx, components/DoctorCards.jsx | service/DoctorService.java |
| Registration and login | pages/Auth.jsx, features/doctor/ApplicationFields.jsx | service/RegistrationService.java, service/AuthService.java |
| Doctor verification | features/admin/Accounts.jsx, features/doctor/ApplicationStatus.jsx | service/AdminService.java, repository/RegistrationRepository.java |
| Working hours and open slots | features/doctor/Schedule.jsx, pages/Booking.jsx | service/ScheduleService.java, service/SlotService.java |
| Booking, rescheduling and payment | pages/Booking.jsx, features/appointments/Visits.jsx | service/AppointmentService.java, service/PaymentService.java, service/RefundWorker.java |
| Dashboard navigation and statistics | pages/Dashboard.jsx, features/dashboard/Overview.jsx | service/AccountService.java |
| Profiles and notifications | features/account/ | service/AccountService.java, service/Notifications.java |

## Follow a booking request

1. [Booking.jsx](frontend/src/pages/Booking.jsx) loads the doctor's open slots and submits the selected time.
2. [useAppSession.js](frontend/src/hooks/useAppSession.js) sends the request through [client.js](frontend/src/api/client.js) and refreshes the signed-in account after success.
3. [AppointmentController.java](backend/src/main/java/app/controller/AppointmentController.java) maps POST /api/book to [AppointmentService.java](backend/src/main/java/app/service/AppointmentService.java).
4. The service checks the patient's role, locks the relevant records through [AppointmentRepository.java](backend/src/main/java/app/repository/AppointmentRepository.java), and checks the schedule through [SlotService.java](backend/src/main/java/app/service/SlotService.java).
5. The booking and notifications share one transaction. A failed replacement rolls back the cancellation of the previous visit.
6. For online bookings, [PaymentService](backend/src/main/java/app/service/PaymentService.java) verifies capture and keeps the appointment pending until the doctor decides. Rejection queues a refund for [RefundWorker](backend/src/main/java/app/service/RefundWorker.java).

## Shared code

- **frontend/src/layout** contains the header and footer. **components** contains reusable controls and doctor cards. **utils** holds navigation, form reading, formatting and photo selection.
- **frontend/src/styles/index.css** controls stylesheet order. Edit the feature styles first and use responsive.css for narrow screens.
- **backend/src/main/java/app/config** holds the security configuration and first administrator setup. **security** checks the signed-in user. **service/PasswordService.java** handles passwords.
- **backend/src/main/resources/db/migration** holds Flyway SQL. Add a new numbered migration for schema changes to an existing deployment.
- **frontend/vercel.mjs** forwards API requests to RAILWAY_API_ORIGIN. **backend/Dockerfile** builds and runs the Java service.
