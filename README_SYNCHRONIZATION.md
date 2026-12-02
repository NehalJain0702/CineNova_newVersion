# CineNova synchronized build

- Run the nested Spring Boot project (this directory), not the duplicate outer project.
- Create a MySQL database `book_my_show`. Configure `DB_USER`, `DB_PASSWORD`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` as environment variables. Never commit secrets.
- Frontend: `cd frontend && npm install && npm run dev`; set `VITE_API_URL=http://localhost:8080/api` in frontend/.env.local.
- Theatres, shows, seats and booking details now read from the database. **No sample theatres/shows/seats are inserted**: populate Theatre, Screen, Shows, Seat, ShowSeat records in MySQL first.
- Seat locking uses database PESSIMISTIC_WRITE locks and a 5-minute hold. Expired holds appear available; claiming them replaces ownership under the row lock. Cancellation only releases owned holds.
- Payment order amount is taken from the stored booking, not the browser. Server verifies Razorpay HMAC and captured payment before confirmation. An expired hold after captured payment requires manual refund handling (not implemented).
- **Not production-ready:** authentication currently uses insecure random tokens, booking creation trusts browser userId, hold cleanup is not scheduled, and payment reconciliation/refunds are not implemented. Protect these routes before public deployment.
- Schema changes: Booking adds `razorpay_order_id`, `verified_payment_id`; ShowSeat adds `held_by_booking_id`. Back up the database before Hibernate schema update.
- Test: create real theatre/screen/show/seat/show-seat rows; GET /api/theatres?movieId=..., GET /api/shows?movieId=...&theatreId=..., GET /api/shows/{id}/seats, then book with returned IDs. Check a second booking receives HTTP 409.
