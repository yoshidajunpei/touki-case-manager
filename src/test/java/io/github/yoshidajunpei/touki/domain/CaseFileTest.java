package io.github.yoshidajunpei.touki.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CaseFileTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 4);
    private static final LocalDateTime NOW = TODAY.atTime(10, 0);

    private CaseFile inheritance(LocalDate knownDate, LocalDate deadline) {
    return CaseFile.open("2026-0001", CaseType.INHERITANCE, "相続登記", "青木 健一", null,
            TODAY, knownDate, deadline, null, "tester", NOW);
    }

    private CaseFile sale(LocalDate deadline) {
    return CaseFile.open("2026-0002", CaseType.SALE, "売買", "斎藤 翔太", null,
            TODAY, null, deadline, null, "tester", NOW);
    }


    @Test
    void 相続登記は相続を知った日から3年後が期限になる() {
        CaseFile c = inheritance(LocalDate.of(2024, 5, 10), null);
        assertThat(c.getDeadline()).isEqualTo(LocalDate.of(2027, 5, 10));
    }

    @Test
    void 期限を手入力した場合はそちらを優先する() {
        CaseFile c = inheritance(LocalDate.of(2024, 5, 10), LocalDate.of(2027, 1, 31));
        assertThat(c.getDeadline()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void 相続登記以外は相続を知った日を保持せず自動計算もしない() {
        CaseFile c = CaseFile.open("2026-0003", CaseType.SALE, "売買", "x", null,
                TODAY, LocalDate.of(2024, 1, 1), null, null, "tester", NOW);
        assertThat(c.getInheritanceKnownDate()).isNull();
        assertThat(c.getDeadline()).isNull();
    }

    @Test
    void 残り日数に応じて緊急度が決まる() {
        assertThat(sale(TODAY.minusDays(1)).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.OVERDUE);
        assertThat(sale(TODAY).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.URGENT);
        assertThat(sale(TODAY.plusDays(14)).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.URGENT);
        assertThat(sale(TODAY.plusDays(15)).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.SOON);
        assertThat(sale(TODAY.plusDays(30)).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.SOON);
        assertThat(sale(TODAY.plusDays(31)).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.NORMAL);
        assertThat(sale(null).deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.NONE);
    }

    @Test
    void 申請済の案件は期限超過でも期限管理の対象外になる() {
        CaseFile c = sale(TODAY.minusDays(10));
        c.getDocuments().forEach(d -> d.markCollected(TODAY));
        c.changeStatus(CaseStatus.FILED, "tester", NOW);
        assertThat(c.deadlineLevel(TODAY)).isEqualTo(DeadlineLevel.NONE);
    }


    @Test
    void 登録時に種別ごとの必要書類チェックリストが作られる() {
        CaseFile c = inheritance(LocalDate.of(2025, 1, 1), null);
        assertThat(c.getDocuments()).extracting(DocumentItem::getName)
                .containsExactlyElementsOf(CaseType.INHERITANCE.getRequiredDocuments());
        assertThat(c.getStatus()).isEqualTo(CaseStatus.RECEIVED);
        assertThat(c.getHistories()).hasSize(1);
    }

    @Test
    void 書類が揃っていないと申請済にできない() {
        CaseFile c = sale(null);
        c.getDocuments().get(0).markCollected(TODAY);

        assertThatThrownBy(() -> c.changeStatus(CaseStatus.FILED, "tester", NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("未回収 5 件");
        assertThat(c.getStatus()).isEqualTo(CaseStatus.RECEIVED);
    }

    @Test
    void 書類が揃えば申請済にでき履歴が残る() {
        CaseFile c = sale(null);
        c.getDocuments().forEach(d -> d.markCollected(TODAY));
        c.changeStatus(CaseStatus.FILED, "jimuin", NOW.plusHours(1));

        assertThat(c.getStatus()).isEqualTo(CaseStatus.FILED);
        assertThat(c.collectedPercent()).isEqualTo(100);
        StatusHistory latest = c.getHistories().get(0);
        assertThat(latest.getFromStatus()).isEqualTo(CaseStatus.RECEIVED);
        assertThat(latest.getToStatus()).isEqualTo(CaseStatus.FILED);
        assertThat(latest.getChangedBy()).isEqualTo("jimuin");
    }

    @Test
    void 申請前のステータス同士は書類が揃っていなくても変更できる() {
        CaseFile c = sale(null);
        c.changeStatus(CaseStatus.COLLECTING, "tester", NOW);
        c.changeStatus(CaseStatus.PREPARING, "tester", NOW);
        assertThat(c.getStatus()).isEqualTo(CaseStatus.PREPARING);
        assertThat(c.getHistories()).hasSize(3);
    }
}
