package io.github.yoshidajunpei.touki.service;

import io.github.yoshidajunpei.touki.domain.CaseType;
import java.time.LocalDate;

/** 案件の登録・更新に使う入力値。 */
public record CaseCommand(String title, CaseType caseType, String clientName, Long assigneeId,
                          LocalDate receivedDate, LocalDate inheritanceKnownDate, LocalDate deadline,
                          String notes) {
}
