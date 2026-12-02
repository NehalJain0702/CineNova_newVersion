package com.Nehal.BookMyShow.repositories;
import com.Nehal.BookMyShow.models.Screen;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface ScreenRepository extends JpaRepository<Screen,Integer> { List<Screen> findByTheatre_Id(Integer id); }
