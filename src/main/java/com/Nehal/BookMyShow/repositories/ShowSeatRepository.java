package com.Nehal.BookMyShow.repositories;
import com.Nehal.BookMyShow.models.ShowSeat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface ShowSeatRepository extends JpaRepository<ShowSeat,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select s from ShowSeat s where s.id = :seatId")
 Optional<ShowSeat> findByIdForUpdate(@Param("seatId") Long seatId);
 List<ShowSeat> findByShow_Id(Integer showId);
}
