package io.github.yoshidajunpei.touki.service;

import io.github.yoshidajunpei.touki.domain.CaseStatus;
import io.github.yoshidajunpei.touki.domain.CaseType;

/** 案件一覧の検索条件。すべて任意。 */
public record CaseSearchCriteria(String keyword, CaseType caseType, CaseStatus status, Long assigneeId,
                                 boolean activeOnly) {

    public static CaseSearchCriteria empty() {
        return new CaseSearchCriteria(null, null, null, null, false);
    }
}
