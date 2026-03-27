package com.example.course.coursemanagement.repository;

import com.example.course.coursemanagement.entity.UserXP;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserXPRepository extends JpaRepository<UserXP, Long> {

    Optional<UserXP> findByUserId(Long userId);
}