package io.github.yoshidajunpei.touki.domain;

/** 期限までの残り日数による緊急度。画面の色分けに使う。 */
public enum DeadlineLevel {
    OVERDUE("期限超過"),
    URGENT("14日以内"),
    SOON("30日以内"),
    NORMAL("余裕あり"),
    NONE("期限なし");

    public static final int URGENT_DAYS = 14;
    public static final int SOON_DAYS = 30;

    private final String label;

    DeadlineLevel(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
