package com.vms.joining;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface JoiningRepository extends JpaRepository<Joining, Long> {
    List<Joining> findByStatus(JoiningStatus status);
}
