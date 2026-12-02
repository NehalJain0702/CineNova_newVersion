# CineNova admin panel

Local database: `book_my_show`. Run the backend with `DB_USER`, `DB_PASSWORD`, `ADMIN_USER`, `ADMIN_PASSWORD` environment variables. Both admin credentials must be nonempty; otherwise all `/api/admin/**` requests are denied. Example: `ADMIN_USER=admin`, `ADMIN_PASSWORD=<your private strong password>`. Do not put admin credentials in Vite environment variables.

Frontend: set `VITE_API_URL=http://localhost:8080/api`, run `npm install && npm run dev` in `frontend`, then open `/admin`.

Use the admin UI in order: theatre -> screen -> physical seats (A1, A2...) -> movie -> show. A new show automatically creates a `ShowSeat` for each physical seat, with the correct real database ID, status `AVAILABLE`, and its configured price. You can then test the customer flow. New records are persisted by Spring Data JPA in MySQL.

This is a local development admin tool, not production-ready authorization. It uses HTTP Basic credentials and must only be used over HTTPS outside localhost. The project already has incomplete general-purpose authentication/security; review that before public deployment. Do not expose the admin URL publicly without a production security review. Movie images are accepted as URLs rather than uploaded to Cloudinary. Concurrent admin edits and show rescheduling are not implemented. Back up the DB before starting Hibernate `ddl-auto=update`.

**Verification:** GET `/api/admin/catalog` with Basic auth. After creating a show, GET `/api/shows?movieId=<movieId>&theatreId=<theatreId>` and `/api/shows/<showId>/seats`; confirm returned show-seat IDs exist in `show_seat`. Check `SELECT COUNT(*) FROM show_seat;`.
