package com.example.hotelmanagement.repository;

import com.example.hotelmanagement.entity.AccountStatus;
import com.example.hotelmanagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import com.example.hotelmanagement.entity.Role;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User , Integer> {

    boolean existsByEmail(String email);

    Optional<User> findByEmail(String email);

    long countByRole(Role role);

    long countByStatus(AccountStatus status);

    List<User> findByNameContainingIgnoreCase(String name);

    List<User> findByEmailContainingIgnoreCase(String email);

    List<User> findByRoleAndStatus(Role role, AccountStatus status);

}
