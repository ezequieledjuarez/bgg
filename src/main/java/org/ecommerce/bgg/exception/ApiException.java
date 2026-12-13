package org.ecommerce.bgg.exception;

import java.util.List;
import org.ecommerce.bgg.dto.FieldViolation;

public class ApiException extends RuntimeException {

    private final int status;
    private final String title;
    private final String detail;
    private final List<FieldViolation> errors;

    public ApiException(int status, String title, String detail, List<FieldViolation> errors) {
        super(detail);
        this.status = status;
        this.title = title;
        this.detail = detail;
        this.errors = List.copyOf(errors);
    }

    public int status() {
        return status;
    }

    public String title() {
        return title;
    }

    public String detail() {
        return detail;
    }

    public List<FieldViolation> errors() {
        return errors;
    }
}
