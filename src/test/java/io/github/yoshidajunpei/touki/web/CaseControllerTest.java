package io.github.yoshidajunpei.touki.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import io.github.yoshidajunpei.touki.TestcontainersConfiguration;
import io.github.yoshidajunpei.touki.domain.CaseFile;
import io.github.yoshidajunpei.touki.repository.CaseFileRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** docs/db の DDL・DML で初期化した PostgreSQL（Testcontainers）で、画面とAPIの振る舞いを確認する。 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class CaseControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    CaseFileRepository caseRepository;

    @Test
    void 未ログインではログイン画面へリダイレクトされる() throws Exception {
        mvc.perform(get("/cases"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void ダッシュボードに期限が近い案件が表示される() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("期限が30日以内の案件")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("中古戸建の売買による所有権移転")));
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 一覧をキーワードで絞り込める() throws Exception {
        mvc.perform(get("/cases").param("keyword", "抵当権抹消"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("住宅ローン完済による抵当権抹消")))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("合同会社の設立登記"))));
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 相続登記で相続を知った日が未入力なら登録できない() throws Exception {
        mvc.perform(post("/cases").with(csrf())
                        .param("caseType", "INHERITANCE")
                        .param("title", "テスト案件")
                        .param("clientName", "テスト依頼者")
                        .param("receivedDate", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("cases/form"))
                .andExpect(model().attributeHasFieldErrors("form", "inheritanceKnownDate"));
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 相続登記を登録すると期限と書類チェックリストが自動で作られる() throws Exception {
        long before = caseRepository.count();
        mvc.perform(post("/cases").with(csrf())
                        .param("caseType", "INHERITANCE")
                        .param("title", "テスト案件")
                        .param("clientName", "テスト依頼者")
                        .param("receivedDate", "2026-12-01")
                        .param("inheritanceKnownDate", "2026-03-15"))
                .andExpect(status().is3xxRedirection());

        assertThat(caseRepository.count()).isEqualTo(before + 1);
        CaseFile created = caseRepository.findAll().stream()
                .filter(c -> c.getTitle().equals("テスト案件")).findFirst().orElseThrow();
        assertThat(created.getDeadline()).isEqualTo(java.time.LocalDate.of(2029, 3, 15));
        assertThat(created.getDocuments()).isNotEmpty();
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 編集では種別が送信されなくても更新できる() throws Exception {
        // 編集画面の種別プルダウンは disabled のため、ブラウザは caseType を送信しない
        CaseFile target = caseRepository.findAll().stream()
                .filter(c -> c.getCaseType() == io.github.yoshidajunpei.touki.domain.CaseType.SALE)
                .findFirst().orElseThrow();
        mvc.perform(post("/cases/{id}", target.getId()).with(csrf())
                        .param("title", "件名を変更")
                        .param("clientName", target.getClientName())
                        .param("receivedDate", target.getReceivedDate().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cases/" + target.getId()));

        CaseFile updated = caseRepository.findById(target.getId()).orElseThrow();
        assertThat(updated.getTitle()).isEqualTo("件名を変更");
        assertThat(updated.getCaseType()).isEqualTo(io.github.yoshidajunpei.touki.domain.CaseType.SALE);
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 編集で種別を書き換えて送信しても種別は変わらない() throws Exception {
        CaseFile target = caseRepository.findAll().stream()
                .filter(c -> c.getCaseType() == io.github.yoshidajunpei.touki.domain.CaseType.SALE)
                .findFirst().orElseThrow();
        mvc.perform(post("/cases/{id}", target.getId()).with(csrf())
                        .param("caseType", "MORTGAGE_SET")
                        .param("title", target.getTitle())
                        .param("clientName", target.getClientName())
                        .param("receivedDate", target.getReceivedDate().toString()))
                .andExpect(status().is3xxRedirection());

        assertThat(caseRepository.findById(target.getId()).orElseThrow().getCaseType())
                .isEqualTo(io.github.yoshidajunpei.touki.domain.CaseType.SALE);
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 事務員は案件を削除できない() throws Exception {
        Long id = caseRepository.findAll().get(0).getId();
        mvc.perform(post("/cases/{id}/delete", id).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(caseRepository.existsById(id)).isTrue();
    }

    @Test
    @WithMockUser(username = "shihoshoshi", roles = "SCRIVENER")
    void 司法書士は案件を削除できる() throws Exception {
        Long id = caseRepository.findAll().get(0).getId();
        mvc.perform(post("/cases/{id}/delete", id).with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertThat(caseRepository.existsById(id)).isFalse();
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 案件詳細を表示できる() throws Exception {
        Long id = caseRepository.findAll().get(0).getId();
        mvc.perform(get("/cases/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("必要書類チェックリスト")));
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void 存在しない案件は404になる() throws Exception {
        mvc.perform(get("/cases/{id}", 999999)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "jimuin", roles = "CLERK")
    void CSVはExcel向けにBOM付きで出力される() throws Exception {
        byte[] body = mvc.perform(get("/cases/export.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("cases.csv")))
                .andReturn().getResponse().getContentAsByteArray();
        String csv = new String(body, java.nio.charset.StandardCharsets.UTF_8);
        assertThat(csv).startsWith("﻿案件番号,件名");
        assertThat(csv.lines().count()).isGreaterThan(20);
    }
}
