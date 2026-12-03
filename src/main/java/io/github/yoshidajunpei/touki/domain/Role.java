package io.github.yoshidajunpei.touki.domain;

/** 利用者の役割。削除などの操作は司法書士のみ可能。 */
public enum Role {
    SCRIVENER("司法書士"),
    CLERK("事務員");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
