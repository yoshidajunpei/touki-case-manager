package io.github.yoshidajunpei.touki.web;

import io.github.yoshidajunpei.touki.domain.CaseFile;
import java.time.LocalDate;
import java.util.List;

/** 案件一覧をCSVにする。Excelで文字化けしないよう先頭にBOMを付ける。 */
final class CaseCsvWriter {

    private static final String HEADER =
            "案件番号,件名,種別,依頼者,担当者,ステータス,受任日,申請期限,期限状況,書類回収率(%)";

    private CaseCsvWriter() {
    }

    static String write(List<CaseFile> cases, LocalDate today) {
        StringBuilder sb = new StringBuilder("﻿").append(HEADER).append("\r\n");
        for (CaseFile c : cases) {
            sb.append(String.join(",",
                    escape(c.getCaseNumber()),
                    escape(c.getTitle()),
                    escape(c.getCaseType().getLabel()),
                    escape(c.getClientName()),
                    escape(c.getAssignee() != null ? c.getAssignee().getDisplayName() : ""),
                    escape(c.getStatus().getLabel()),
                    escape(String.valueOf(c.getReceivedDate())),
                    escape(c.getDeadline() != null ? c.getDeadline().toString() : ""),
                    escape(c.deadlineLevel(today).getLabel()),
                    String.valueOf(c.collectedPercent())))
                    .append("\r\n");
        }
        return sb.toString();
    }

    static String escape(String value) {
        if (value == null) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
