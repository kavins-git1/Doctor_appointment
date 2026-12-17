# Prescripto code guide

Start with [App.jsx](frontend/src/App.jsx) to see which screen opens for each URL. Start with [Application.java](backend/src/main/java/app/Application.java) to see how Spring Boot starts. The deployment roots remain `frontend` for Vercel and `backend` for Railway.

## Where to edit a feature

| Feature | React under frontend/src | Spring Boot under backend/src/main/java/app |
|---|---|---|
| Home and clinic information | pages/Home.jsx, pages/ClinicInfo.jsx | doctors/DoctorController.java |
| Doctor search and cards | pages/DoctorDirectory.jsx, components/DoctorCards.jsx | doctors/DoctorService.java |
| Registration and login | pages/Auth.jsx, features/doctor/ApplicationFields.jsx | registration/, auth/ |
| Doctor verification | features/admin/Accounts.jsx, features/doctor/ApplicationStatus.jsx | admin/, registration/ |
| Working hours and open slots | features/doctor/Schedule.jsx, pages/Booking.jsx | scheduling/ScheduleService.java, scheduling/SlotService.java |
| Booking, rescheduling and payment | pages/Booking.jsx, features/appointments/Visits.jsx | appointments/ |
| Dashboard navigation and statistics | pages/Dashboard.jsx, features/dashboard/Overview.jsx | account/AccountService.java |
| Profiles and notifications | features/account/ | account/, shared/Notifications.java |

## Follow a booking request

1. [Booking.jsx](frontend/src/pages/Booking.jsx) loads the doctor's open slots and submits the selected time.
2. [useAppSession.js](frontend/src/hooks/useAppSession.js) sends the request through [client.js](frontend/src/api/client.js) and refreshes the signed-in account after success.
3. [AppointmentController.java](backend/src/main/java/app/appointments/AppointmentController.java) maps POST /api/book to [AppointmentService.java](backend/src/main/java/app/appointments/AppointmentService.java).
4. The service checks the patient's role, locks the relevant records through [AppointmentRepository.java](backend/src/main/java/app/appointments/AppointmentRepository.java), and checks the schedule through [SlotService.java](backend/src/main/java/app/scheduling/SlotService.java).
5. The booking and notifications share one transaction. A failed replacement rolls back the cancellation of the previous visit.

## Shared code

- **frontend/src/layout** contains the header and footer. **components** contains reusable controls and doctor cards. **utils** holds navigation, form reading, formatting and photo selection.
- **frontend/src/styles/index.css** controls stylesheet order. Edit the feature styles first and use responsive.css for narrow screens.
- **backend/src/main/java/app/config** holds the security configuration and first administrator setup. **security** contains role checks and password encoding. **shared** contains validation, API error handling and notifications.
- **backend/src/main/resources/db/migration** holds Flyway SQL. Add a new numbered migration for schema changes to an existing deployment.
- **frontend/vercel.mjs** forwards API requests to RAILWAY_API_ORIGIN. **backend/Dockerfile** builds and runs the Java service.
