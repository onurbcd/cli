package com.onurbcd.cli.enums;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * The kind of SQL statement that was running when the database rejected a write; {@code verb} is how messages name it.
 */
@Getter
public enum DbOperation {

    INSERT("create"), UPDATE("update"), DELETE("delete"), UNKNOWN("save");

    private final String verb;

    DbOperation(String verb) {
        this.verb = verb;
    }

    /**
     * Derives the operation from the first word of the statement, {@link #UNKNOWN} when it is absent or not a write.
     */
    public static DbOperation of(@Nullable String sql) {
        if (sql == null) {
            return UNKNOWN;
        }

        var statement = sql.stripLeading().toLowerCase(Locale.ROOT);

        if (statement.startsWith("insert")) {
            return INSERT;
        }

        if (statement.startsWith("update")) {
            return UPDATE;
        }

        return statement.startsWith("delete") ? DELETE : UNKNOWN;
    }
}
