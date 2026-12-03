package io.github.yoshidajunpei.touki.service;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import java.util.List;
import java.util.Map;

public record DashboardSummary(Map<CaseStatus, Long> countsByStatus, long overdueCount, long urgentCount,
                               List<CaseFile> approaching) {

    public long activeCount() {
        return countsByStatus.entrySet().stream()
                .filter(e -> e.getKey() != CaseStatus.COMPLETED)
                .mapToLong(Map.Entry::getValue)
                .sum();
    }
}
