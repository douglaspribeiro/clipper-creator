package com.gazeus.clippercreator.project;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface GenerationJobRepository extends JpaRepository<GenerationJob, Long> {

    Optional<GenerationJob> findFirstByProjectIdAndStatusInOrderByCreatedAtAscIdAsc(
            Long projectId, Collection<GenerationJobStatus> statuses);

    Optional<GenerationJob> findFirstByProjectIdOrderByCreatedAtDescIdDesc(Long projectId);

    List<GenerationJob> findByStatusInOrderByCreatedAtAscIdAsc(Collection<GenerationJobStatus> statuses);

    List<GenerationJob> findByStatusOrderByCreatedAtAscIdAsc(GenerationJobStatus status);
}
