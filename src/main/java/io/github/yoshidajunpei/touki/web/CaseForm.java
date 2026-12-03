package io.github.yoshidajunpei.touki.web;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseType;
import io.github.yoshidajunpei.touki.service.CaseCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

/** 案件の登録・編集フォーム。 */
public class CaseForm {

    @NotBlank(message = "件名を入力してください")
    @Size(max = 100, message = "件名は100文字以内で入力してください")
    private String title;

    @NotNull(message = "登記の種別を選択してください")
    private CaseType caseType;

    @NotBlank(message = "依頼者名を入力してください")
    @Size(max = 100, message = "依頼者名は100文字以内で入力してください")
    private String clientName;

    private Long assigneeId;

    @NotNull(message = "受任日を入力してください")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate receivedDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate inheritanceKnownDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate deadline;

    @Size(max = 2000, message = "メモは2000文字以内で入力してください")
    private String notes;

    public static CaseForm from(CaseFile c) {
        CaseForm f = new CaseForm();
        f.title = c.getTitle();
        f.caseType = c.getCaseType();
        f.clientName = c.getClientName();
        f.assigneeId = c.getAssignee() != null ? c.getAssignee().getId() : null;
        f.receivedDate = c.getReceivedDate();
        f.inheritanceKnownDate = c.getInheritanceKnownDate();
        // 法定期限と同じなら空欄にしておく（相続を知った日を直したときに自動で再計算されるように）
        f.deadline = c.getDeadline() != null && c.getDeadline().equals(c.legalDeadline()) ? null : c.getDeadline();
        f.notes = c.getNotes();
        return f;
    }

    public CaseCommand toCommand() {
        return new CaseCommand(title.trim(), caseType, clientName.trim(), assigneeId, receivedDate,
                inheritanceKnownDate, deadline, notes);
    }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public CaseType getCaseType() { return caseType; }
    public void setCaseType(CaseType caseType) { this.caseType = caseType; }
    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public LocalDate getReceivedDate() { return receivedDate; }
    public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
    public LocalDate getInheritanceKnownDate() { return inheritanceKnownDate; }
    public void setInheritanceKnownDate(LocalDate d) { this.inheritanceKnownDate = d; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
