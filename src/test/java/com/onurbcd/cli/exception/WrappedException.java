package com.onurbcd.cli.exception;

import java.io.Serial;

/**
 * Plain exception that only wraps a cause, to put an unrelated link in the middle of a cause chain.
 */
final class WrappedException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    WrappedException(Throwable cause) {
        super("wrapper", cause);
    }
}
