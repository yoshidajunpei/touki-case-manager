package io.github.yoshidajunpei.touki.domain;

import java.util.List;

/**
 * 登記の種別と、種別ごとに必要となる代表的な書類。
 * 案件登録時にこの一覧から書類チェックリストを自動生成する。
 */
public enum CaseType {
    INHERITANCE("相続登記", List.of(
            "被相続人の出生から死亡までの戸籍謄本",
            "被相続人の住民票の除票",
            "相続人全員の戸籍謄本",
            "遺産分割協議書",
            "相続人全員の印鑑証明書",
            "不動産を取得する相続人の住民票",
            "固定資産評価証明書",
            "委任状")),
    SALE("売買による所有権移転", List.of(
            "登記識別情報（権利証）",
            "売主の印鑑証明書",
            "買主の住民票",
            "固定資産評価証明書",
            "登記原因証明情報（売買契約書）",
            "委任状")),
    MORTGAGE_CANCEL("抵当権抹消", List.of(
            "解除証書",
            "抵当権者の登記識別情報",
            "抵当権者の資格証明書",
            "委任状")),
    MORTGAGE_SET("抵当権設定", List.of(
            "抵当権設定契約書",
            "設定者の登記識別情報",
            "設定者の印鑑証明書",
            "抵当権者の資格証明書",
            "委任状")),
    COMPANY_FORMATION("会社設立", List.of(
            "定款",
            "発起人の印鑑証明書",
            "役員の就任承諾書",
            "払込みがあったことを証する書面",
            "印鑑届書")),
    OFFICER_CHANGE("役員変更", List.of(
            "株主総会議事録",
            "株主リスト",
            "就任承諾書",
            "本人確認証明書",
            "辞任届"));

    private final String label;
    private final List<String> requiredDocuments;

    CaseType(String label, List<String> requiredDocuments) {
        this.label = label;
        this.requiredDocuments = requiredDocuments;
    }

    public String getLabel() {
        return label;
    }

    public List<String> getRequiredDocuments() {
        return requiredDocuments;
    }
}
