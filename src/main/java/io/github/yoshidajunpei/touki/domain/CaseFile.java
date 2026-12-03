package io.github.yoshidajunpei.touki.domain;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 登記案件。期限の計算やステータス変更のルールはこのクラスに集約する。
 */
@Entity
@Table(name = "case_file")
public class CaseFile {

    /** 相続登記の申請義務期間（相続を知った日から3年。2024年4月1日施行）。 */
    public static final int INHERITANCE_FILING_YEARS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "case_number", nullable = false, unique = true, length = 20)
    private String caseNumber;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "case_type", nullable = false, length = 30)
    private CaseType caseType;

    @Column(name = "client_name", nullable = false, length = 100)
    private String clientName;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private AppUser assignee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CaseStatus status;

    @Column(name = "received_date", nullable = false)
    private LocalDate receivedDate;

    /** 相続の開始および所有権の取得を知った日（相続登記のみ）。 */
    @Column(name = "inheritance_known_date")
    private LocalDate inheritanceKnownDate;

    @Column
    private LocalDate deadline;

    @Column(length = 2000)
    private String notes;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private long version;

    @OneToMany(mappedBy = "caseFile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    private List<DocumentItem> documents = new ArrayList<>();

    @OneToMany(mappedBy = "caseFile", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("changedAt DESC, id DESC")
    private List<StatusHistory> histories = new ArrayList<>();

    protected CaseFile() {
    }

    /**
     * 新規案件を作成する。ステータスは「受任」から始まり、種別に応じた書類チェックリストを生成する。
     */
    public static CaseFile open(String caseNumber, CaseType caseType, String title, String clientName,
                                AppUser assignee, LocalDate receivedDate, LocalDate inheritanceKnownDate,
                                LocalDate deadline, String notes, String createdBy, LocalDateTime now) {
        CaseFile c = new CaseFile();
        c.caseNumber = caseNumber;
        c.caseType = caseType;
        c.status = CaseStatus.RECEIVED;
        c.createdAt = now;
        c.updateDetails(title, clientName, assignee, receivedDate, inheritanceKnownDate, deadline, notes, now);
        List<String> names = caseType.getRequiredDocuments();
        for (int i = 0; i < names.size(); i++) {
            c.documents.add(new DocumentItem(c, names.get(i), i + 1));
        }
        c.histories.add(new StatusHistory(c, null, CaseStatus.RECEIVED, createdBy, now));
        return c;
    }

    /** 基本情報を更新する。種別（＝書類チェックリスト）は登録後に変更しない。 */
    public void updateDetails(String title, String clientName, AppUser assignee, LocalDate receivedDate,
                              LocalDate inheritanceKnownDate, LocalDate deadline, String notes,
                              LocalDateTime now) {
        this.title = title;
        this.clientName = clientName;
        this.assignee = assignee;
        this.receivedDate = receivedDate;
        this.inheritanceKnownDate = caseType == CaseType.INHERITANCE ? inheritanceKnownDate : null;
        this.deadline = deadline != null ? deadline : legalDeadline();
        this.notes = notes;
        this.updatedAt = now;
    }

    /** 法定の申請期限。相続登記の場合のみ「相続を知った日 + 3年」。 */
    public LocalDate legalDeadline() {
        if (caseType == CaseType.INHERITANCE && inheritanceKnownDate != null) {
            return inheritanceKnownDate.plusYears(INHERITANCE_FILING_YEARS);
        }
        return null;
    }

    /**
     * ステータスを変更し、履歴を残す。
     *
     * @throws IllegalStateException 必要書類が揃っていないのに「申請済」以降へ進めようとした場合
     */
    public void changeStatus(CaseStatus newStatus, String changedBy, LocalDateTime now) {
        if (newStatus == status) {
            return;
        }
        if (!newStatus.isBeforeFiling() && status.isBeforeFiling() && !allDocumentsCollected()) {
            throw new IllegalStateException(
                    "必要書類がすべて揃っていないため「" + newStatus.getLabel() + "」にできません（未回収 "
                            + remainingDocumentCount() + " 件）");
        }
        histories.add(0, new StatusHistory(this, status, newStatus, changedBy, now));
        this.status = newStatus;
        this.updatedAt = now;
    }

    public void toggleDocument(Long documentId, LocalDate today, LocalDateTime now) {
        DocumentItem item = documents.stream()
                .filter(d -> d.getId().equals(documentId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("書類が見つかりません: " + documentId));
        if (item.isCollected()) {
            item.markNotCollected();
        } else {
            item.markCollected(today);
        }
        this.updatedAt = now;
    }

    public boolean allDocumentsCollected() {
        return documents.stream().allMatch(DocumentItem::isCollected);
    }

    public long remainingDocumentCount() {
        return documents.stream().filter(d -> !d.isCollected()).count();
    }

    public int collectedPercent() {
        if (documents.isEmpty()) {
            return 100;
        }
        long collected = documents.size() - remainingDocumentCount();
        return (int) (collected * 100 / documents.size());
    }

    /** 期限までの残り日数。期限なしの場合は null。 */
    public Long daysUntilDeadline(LocalDate today) {
        return deadline == null ? null : ChronoUnit.DAYS.between(today, deadline);
    }

    /** 期限の緊急度。申請済・完了の案件は期限管理の対象外。 */
    public DeadlineLevel deadlineLevel(LocalDate today) {
        if (deadline == null || !status.isBeforeFiling()) {
            return DeadlineLevel.NONE;
        }
        long days = daysUntilDeadline(today);
        if (days < 0) {
            return DeadlineLevel.OVERDUE;
        }
        if (days <= DeadlineLevel.URGENT_DAYS) {
            return DeadlineLevel.URGENT;
        }
        if (days <= DeadlineLevel.SOON_DAYS) {
            return DeadlineLevel.SOON;
        }
        return DeadlineLevel.NORMAL;
    }

    public static Comparator<CaseFile> byDeadline() {
        return Comparator.comparing(CaseFile::getDeadline, Comparator.nullsLast(Comparator.naturalOrder()));
    }

    public Long getId() { return id; }
    public String getCaseNumber() { return caseNumber; }
    public String getTitle() { return title; }
    public CaseType getCaseType() { return caseType; }
    public String getClientName() { return clientName; }
    public AppUser getAssignee() { return assignee; }
    public CaseStatus getStatus() { return status; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public LocalDate getInheritanceKnownDate() { return inheritanceKnownDate; }
    public LocalDate getDeadline() { return deadline; }
    public String getNotes() { return notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
    public List<DocumentItem> getDocuments() { return documents; }
    public List<StatusHistory> getHistories() { return histories; }
}
