package io.github.yoshidajunpei.touki.domain;

/** 案件の進捗ステータス。 */
public enum CaseStatus {
    RECEIVED("受任"),
    COLLECTING("書類収集中"),
    PREPARING("申請準備中"),
    FILED("申請済"),
    COMPLETED("完了");

    private final String label;

    CaseStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** 申請前（期限管理の対象）かどうか。 */
    public boolean isBeforeFiling() {
        return this == RECEIVED || this == COLLECTING || this == PREPARING;
    }
}
