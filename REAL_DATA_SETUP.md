# Real data synchronization

The React app uses the backend API, which reads from MySQL `book_my_show`. No example theatres, shows, or seats are fabricated by the API.

## Required database records

1. Add a Movie with a real posterURL through the backend movie endpoint.
2. Add a Theatre and a Screen linked to it.
3. Add physical Seat rows linked to the Screen.
4. Add a Shows row linked to the Movie and Screen, with a future start time.
5. Add a ShowSeat row for every seat in that show, with price and AVAILABLE status.

Without these records, the theatre/show/seat lists will be empty by design. Do not fabricate seat IDs in React.

## Check the data flow

- `GET http://localhost:8080/api/movies`
- `GET http://localhost:8080/api/theatres?movieId=REAL_MOVIE_ID`
- `GET http://localhost:8080/api/shows?movieId=REAL_MOVIE_ID&theatreId=REAL_THEATRE_ID`
- `GET http://localhost:8080/api/shows/REAL_SHOW_ID/seats`

Configure `VITE_API_URL=http://localhost:8080/api` and ensure the backend uses `jdbc:mysql://localhost:3306/book_my_show`.

Payment inputs in the previous UI were misleading decorative fields. Razorpay checkout collects real payment details. Movie posters now come only from database URLs; missing posters display an unavailable state.

This package is a source update, not a verified end-to-end build. Existing security and payment reconciliation limitations described in README_SYNCHRONIZATION.md remain.
