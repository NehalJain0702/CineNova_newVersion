package com.Nehal.BookMyShow.repositories;
import com.Nehal.BookMyShow.models.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SeatRepository extends JpaRepository<Seat,Integer> { List<Seat> findByScreen_Id(Integer id); }
