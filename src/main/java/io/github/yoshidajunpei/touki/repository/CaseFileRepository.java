package io.github.yoshidajunpei.touki.repository;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CaseFileRepository extends JpaRepository<CaseFile, Long>, JpaSpecificationExecutor<CaseFile> {

    /** 一覧表示用。担当者を同時に取得して N+1 問題を避ける。 */
    @Override
    @EntityGraph(attributePaths = "assignee")
    Page<CaseFile> findAll(Specification<CaseFile> spec, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "assignee")
    List<CaseFile> findAll(Specification<CaseFile> spec, Sort sort);

    long countByCaseNumberStartingWith(String prefix);

    long countByStatus(CaseStatus status);

    @EntityGraph(attributePaths = "assignee")
    Optional<CaseFile> findWithAssigneeById(Long id);

    /** 申請前で、指定日までに期限が来る案件（期限超過を含む）。 */
    @EntityGraph(attributePaths = "assignee")
    @Query("""
            select c from CaseFile c
            where c.status in :statuses and c.deadline is not null and c.deadline <= :until
            order by c.deadline asc
            """)
    List<CaseFile> findDeadlineApproaching(@Param("statuses") Collection<CaseStatus> statuses,
                                           @Param("until") LocalDate until);
}
