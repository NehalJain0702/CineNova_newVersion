package com.Nehal.BookMyShow.repositories;
import com.Nehal.BookMyShow.models.Shows;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
public interface ShowRepository extends JpaRepository<Shows,Long> {
 @Query("select s from Shows s join s.screen sc where s.movie.id = :movieId and sc.theatre.id = :theatreId order by s.startTime")
 List<Shows> findForMovieAndTheatre(@Param("movieId") Long movieId,@Param("theatreId") Long theatreId);
 @Query("select distinct sc.theatre.id from Shows s join s.screen sc where s.movie.id = :movieId")
 List<Integer> theatreIdsForMovie(@Param("movieId") Long movieId);
}
