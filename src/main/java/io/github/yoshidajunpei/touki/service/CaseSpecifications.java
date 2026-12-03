package io.github.yoshidajunpei.touki.service;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/** 検索条件を JPA の Specification に変換する。 */
final class CaseSpecifications {

    private CaseSpecifications() {
    }

    static Specification<CaseFile> matching(CaseSearchCriteria c) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (c.keyword() != null && !c.keyword().isBlank()) {
                String like = "%" + c.keyword().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like),
                        cb.like(cb.lower(root.get("clientName")), like),
                        cb.like(cb.lower(root.get("caseNumber")), like)));
            }
            if (c.caseType() != null) {
                predicates.add(cb.equal(root.get("caseType"), c.caseType()));
            }
            if (c.status() != null) {
                predicates.add(cb.equal(root.get("status"), c.status()));
            }
            if (c.assigneeId() != null) {
                predicates.add(cb.equal(root.get("assignee").get("id"), c.assigneeId()));
            }
            if (c.activeOnly()) {
                predicates.add(cb.notEqual(root.get("status"), CaseStatus.COMPLETED));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
