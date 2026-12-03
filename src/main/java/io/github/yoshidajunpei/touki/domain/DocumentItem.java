package io.github.yoshidajunpei.touki.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/** 案件ごとの必要書類チェックリストの1行。 */
@Entity
@Table(name = "document_item")
public class DocumentItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "case_file_id")
    private CaseFile caseFile;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean collected;

    @Column(name = "collected_on")
    private LocalDate collectedOn;

    protected DocumentItem() {
    }

    DocumentItem(CaseFile caseFile, String name, int sortOrder) {
        this.caseFile = caseFile;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public void markCollected(LocalDate date) {
        this.collected = true;
        this.collectedOn = date;
    }

    public void markNotCollected() {
        this.collected = false;
        this.collectedOn = null;
    }

    public Long getId() { return id; }
    public CaseFile getCaseFile() { return caseFile; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
    public boolean isCollected() { return collected; }
    public LocalDate getCollectedOn() { return collectedOn; }
}
