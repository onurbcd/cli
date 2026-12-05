package com.onurbcd.cli.exception;

import java.io.Serial;

/**
 * Exception whose cause can be pointed at any other exception, to build a cause chain that loops back on itself.
 */
final class CyclicException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private transient Throwable next;

    void setNext(Throwable next) {
        this.next = next;
    }

    @Override
    public synchronized Throwable getCause() {
        return next;
    }
}
