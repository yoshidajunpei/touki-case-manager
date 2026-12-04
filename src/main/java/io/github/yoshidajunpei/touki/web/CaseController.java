package io.github.yoshidajunpei.touki.web;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.domain.CaseStatus;
import io.github.yoshidajunpei.touki.domain.CaseType;
import io.github.yoshidajunpei.touki.service.CaseSearchCriteria;
import io.github.yoshidajunpei.touki.service.CaseService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cases")
public class CaseController {

    private static final int PAGE_SIZE = 20;

    private final CaseService caseService;
    private final SpringValidatorAdapter validator;

    public CaseController(CaseService caseService, jakarta.validation.Validator validator) {
        this.caseService = caseService;
        this.validator = new SpringValidatorAdapter(validator);
    }

    @ModelAttribute("caseTypes")
    public CaseType[] caseTypes() {
        return CaseType.values();
    }

    @ModelAttribute("statuses")
    public CaseStatus[] statuses() {
        return CaseStatus.values();
    }

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) CaseType caseType,
                       @RequestParam(required = false) CaseStatus status,
                       @RequestParam(required = false) Long assigneeId,
                       @RequestParam(defaultValue = "false") boolean activeOnly,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        CaseSearchCriteria criteria = new CaseSearchCriteria(keyword, caseType, status, assigneeId, activeOnly);
        Page<CaseFile> result = caseService.search(criteria,
                PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by("deadline", "id")));
        model.addAttribute("page", result);
        model.addAttribute("criteria", criteria);
        model.addAttribute("assignees", caseService.assignees());
        model.addAttribute("today", caseService.today());
        return "cases/list";
    }

    @GetMapping(value = "/export.csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) String keyword,
                                            @RequestParam(required = false) CaseType caseType,
                                            @RequestParam(required = false) CaseStatus status,
                                            @RequestParam(required = false) Long assigneeId,
                                            @RequestParam(defaultValue = "false") boolean activeOnly) {
        List<CaseFile> cases = caseService.searchAll(
                new CaseSearchCriteria(keyword, caseType, status, assigneeId, activeOnly));
        byte[] body = CaseCsvWriter.write(cases, caseService.today()).getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"cases.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(body);
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        CaseForm form = new CaseForm();
        form.setReceivedDate(caseService.today());
        return showForm(model, form, null);
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") CaseForm form, BindingResult result,
                         Principal principal, Model model, RedirectAttributes ra) {
        validateInheritance(form, result);
        if (result.hasErrors()) {
            return showForm(model, form, null);
        }
        CaseFile created = caseService.create(form.toCommand(), principal.getName());
        ra.addFlashAttribute("message", "案件 " + created.getCaseNumber() + " を登録しました");
        return "redirect:/cases/" + created.getId();
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("c", caseService.get(id));
        model.addAttribute("today", caseService.today());
        return "cases/detail";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        CaseFile c = caseService.get(id);
        return showForm(model, CaseForm.from(c), c);
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @ModelAttribute("form") CaseForm form,
                         BindingResult result, Model model, RedirectAttributes ra) {
        CaseFile existing = caseService.get(id);
        // 種別は登録後に変更できない。画面の種別プルダウンは disabled で送信されないため、
        // 登録済みの種別を補ってから入力チェックする（@Valid だと補う前にチェックされてしまう）
        form.setCaseType(existing.getCaseType());
        validator.validate(form, result);
        validateInheritance(form, result);
        if (result.hasErrors()) {
            return showForm(model, form, existing);
        }
        caseService.update(id, form.toCommand());
        ra.addFlashAttribute("message", "案件を更新しました");
        return "redirect:/cases/" + id;
    }

    @PostMapping("/{id}/status")
    public String changeStatus(@PathVariable Long id, @RequestParam CaseStatus status, Principal principal,
                               RedirectAttributes ra) {
        try {
            caseService.changeStatus(id, status, principal.getName());
            ra.addFlashAttribute("message", "ステータスを「" + status.getLabel() + "」に変更しました");
        } catch (IllegalStateException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cases/" + id;
    }

    @PostMapping("/{id}/documents/{documentId}/toggle")
    public String toggleDocument(@PathVariable Long id, @PathVariable Long documentId) {
        caseService.toggleDocument(id, documentId);
        return "redirect:/cases/" + id + "#documents";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        caseService.delete(id);
        ra.addFlashAttribute("message", "案件を削除しました");
        return "redirect:/cases";
    }

    private String showForm(Model model, CaseForm form, CaseFile existing) {
        model.addAttribute("form", form);
        model.addAttribute("existing", existing);
        model.addAttribute("assignees", caseService.assignees());
        return "cases/form";
    }

    private void validateInheritance(CaseForm form, BindingResult result) {
        if (form.getCaseType() == CaseType.INHERITANCE && form.getInheritanceKnownDate() == null) {
            result.rejectValue("inheritanceKnownDate", "required",
                    "相続登記の場合は「相続を知った日」を入力してください（申請期限の計算に使います）");
        }
    }
}
