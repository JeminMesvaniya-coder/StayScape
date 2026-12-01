package com.example.hotelmanagement.repository;

import com.example.hotelmanagement.entity.HotelOwnerApplication;
import com.example.hotelmanagement.entity.OwnerApplicationStatus;
import com.example.hotelmanagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
import java.util.Optional;

public interface HotelOwnerApplicationRepository extends JpaRepository<HotelOwnerApplication, Integer>{

    List<HotelOwnerApplication> findByStatus(OwnerApplicationStatus status);

    Optional<HotelOwnerApplication> findFirstByUserOrderBySubmittedAtDesc(User user);

    boolean existsByUserAndStatus(User user, OwnerApplicationStatus status);

    @EntityGraph(attributePaths = {"user"})
    Optional<HotelOwnerApplication> findWithUserById(Integer id);

    @Query("""
    SELECT a
    FROM HotelOwnerApplication a
    LEFT JOIN FETCH a.user
    WHERE a.id = :id
""")
    Optional<HotelOwnerApplication> debugFindByIdWithUser(@Param("id") Integer id);


}
