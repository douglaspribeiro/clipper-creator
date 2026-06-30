package com.gazeus.clippercreator.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClipRepository extends JpaRepository<Clip, Long> {

    List<Clip> findByProjectOrderByCreatedAtAsc(Project project);

    List<Clip> findByProjectAndClipTypeOrderByCreatedAtAsc(Project project, ClipType clipType);

    List<Clip> findByCollectionOrderByCollectionOrderAscCreatedAtAsc(ClipCollection collection);

    Optional<Clip> findByIdAndProject(Long id, Project project);
}
