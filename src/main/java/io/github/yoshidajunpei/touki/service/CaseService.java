package io.github.yoshidajunpei.touki.service;

import io.github.yoshidajunpei.touki.domain.AppUser;
import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import io.github.yoshidajunpei.touki.domain.DeadlineLevel;
import io.github.yoshidajunpei.touki.repository.AppUserRepository;
import io.github.yoshidajunpei.touki.repository.CaseFileRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CaseService {

    private static final List<CaseStatus> BEFORE_FILING =
            Arrays.stream(CaseStatus.values()).filter(CaseStatus::isBeforeFiling).toList();

    private final CaseFileRepository caseRepository;
    private final AppUserRepository userRepository;
    private final Clock clock;

    public CaseService(CaseFileRepository caseRepository, AppUserRepository userRepository, Clock clock) {
        this.caseRepository = caseRepository;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public Page<CaseFile> search(CaseSearchCriteria criteria, Pageable pageable) {
        Page<CaseFile> page = caseRepository.findAll(CaseSpecifications.matching(criteria), pageable);
        loadDocuments(page.getContent());
        return page;
    }

    /** CSV出力用。件数上限なしで期限順に返す。 */
    public List<CaseFile> searchAll(CaseSearchCriteria criteria) {
        List<CaseFile> cases = caseRepository.findAll(CaseSpecifications.matching(criteria),
                Sort.by("deadline", "id"));
        loadDocuments(cases);
        return cases;
    }

    public CaseFile get(Long id) {
        CaseFile c = caseRepository.findWithAssigneeById(id).orElseThrow(() -> new CaseNotFoundException(id));
        // 詳細画面で使うコレクションを読み込んでおく（open-in-view を無効にしているため）
        c.getDocuments().size();
        c.getHistories().size();
        return c;
    }

    public List<AppUser> assignees() {
        return userRepository.findAll(Sort.by("id"));
    }

    @Transactional
    public CaseFile create(CaseCommand cmd, String username) {
        LocalDateTime now = LocalDateTime.now(clock);
        CaseFile c = CaseFile.open(nextCaseNumber(), cmd.caseType(), cmd.title(), cmd.clientName(),
                findAssignee(cmd.assigneeId()), cmd.receivedDate(), cmd.inheritanceKnownDate(),
                cmd.deadline(), cmd.notes(), username, now);
        return caseRepository.save(c);
    }

    @Transactional
    public CaseFile update(Long id, CaseCommand cmd) {
        CaseFile c = get(id);
        c.updateDetails(cmd.title(), cmd.clientName(), findAssignee(cmd.assigneeId()), cmd.receivedDate(),
                cmd.inheritanceKnownDate(), cmd.deadline(), cmd.notes(), LocalDateTime.now(clock));
        return c;
    }

    @Transactional
    public void changeStatus(Long id, CaseStatus status, String username) {
        get(id).changeStatus(status, username, LocalDateTime.now(clock));
    }

    @Transactional
    public void toggleDocument(Long caseId, Long documentId) {
        get(caseId).toggleDocument(documentId, today(), LocalDateTime.now(clock));
    }

    @Transactional
    public void delete(Long id) {
        caseRepository.delete(get(id));
    }

    public DashboardSummary dashboard() {
        LocalDate today = today();
        Map<CaseStatus, Long> counts = new EnumMap<>(CaseStatus.class);
        for (CaseStatus s : CaseStatus.values()) {
            counts.put(s, caseRepository.countByStatus(s));
        }
        List<CaseFile> approaching =
                caseRepository.findDeadlineApproaching(BEFORE_FILING, today.plusDays(DeadlineLevel.SOON_DAYS));
        loadDocuments(approaching);
        long overdue = approaching.stream().filter(c -> c.deadlineLevel(today) == DeadlineLevel.OVERDUE).count();
        long urgent = approaching.stream().filter(c -> c.deadlineLevel(today) == DeadlineLevel.URGENT).count();
        return new DashboardSummary(counts, overdue, urgent, approaching);
    }

    /**
     * 書類回収率の表示に使う書類一覧を読み込む。
     * hibernate.default_batch_fetch_size により、案件ごとではなくまとめて IN 句で取得される。
     */
    private static void loadDocuments(List<CaseFile> cases) {
        cases.forEach(c -> c.getDocuments().size());
    }

    /** 案件番号を「年-連番」形式（例: 2026-0012）で採番する。 */
    private String nextCaseNumber() {
        String prefix = today().getYear() + "-";
        long next = caseRepository.countByCaseNumberStartingWith(prefix) + 1;
        return prefix + String.format("%04d", next);
    }

    private AppUser findAssignee(Long id) {
        if (id == null) {
            return null;
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("担当者が見つかりません: " + id));
    }
}
