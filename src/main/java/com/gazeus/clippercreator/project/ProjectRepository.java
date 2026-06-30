package com.gazeus.clippercreator.project;

import com.gazeus.clippercreator.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByUserOrderByCreatedAtDesc(User user);

    List<Project> findBySourceFileDeleteEligibleTrue();

    Optional<Project> findByIdAndUser(Long id, User user);
}
