package io.github.yoshidajunpei.touki.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.NOT_FOUND)
public class CaseNotFoundException extends RuntimeException {

    public CaseNotFoundException(Long id) {
        super("案件が見つかりません: " + id);
    }
}
