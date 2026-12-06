package com.onurbcd.cli.exception;

import com.onurbcd.cli.enums.DbConstraint;
import com.onurbcd.cli.enums.DbOperation;
import com.onurbcd.cli.enums.ErrorCode;
import com.onurbcd.cli.enums.ForeignKeySide;
import org.hibernate.JDBCException;
import org.hibernate.exception.ConstraintViolationException;
import org.jspecify.annotations.Nullable;
import org.postgresql.util.PSQLException;
import org.postgresql.util.ServerErrorMessage;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Turns a PostgreSQL integrity error into an {@link ApiException} with a domain message.
 *
 * <p>The same constraint can fail for different reasons, so the message is built from three signals: the SQLSTATE and
 * server message (what kind of rule failed and, for a foreign key, on which side), the statement that was running
 * (create, update or delete) and the {@link DbConstraint} catalog (the wording). Anything that cannot be classified
 * with certainty falls back to a generic message; the raw database text is never exposed because it carries the
 * offending values.
 */
@Component
public class DatabaseErrorTranslator {

    private static final String UNIQUE_VIOLATION = "23505";
    private static final String FOREIGN_KEY_VIOLATION = "23503";
    private static final String NOT_NULL_VIOLATION = "23502";
    private static final String CHECK_VIOLATION = "23514";
    private static final String STRING_TOO_LONG = "22001";

    private static final String CHILD_SIDE_PREFIX = "insert or update on table";
    private static final String PARENT_SIDE_PREFIX = "update or delete on table";
    private static final Pattern CONSTRAINT_IN_MESSAGE = Pattern.compile("constraint \"([^\"]+)\"");
    private static final Pattern MAX_LENGTH = Pattern.compile("value too long for type character varying\\((\\d+)\\)");

    private static final String UNKNOWN_SUBJECT = "the record";

    public Optional<ApiException> translate(Throwable error) {
        var chain = causeChain(error);
        var psql = chain.stream().filter(PSQLException.class::isInstance).map(PSQLException.class::cast).findFirst();

        if (psql.isEmpty()) {
            return Optional.empty();
        }

        var sqlState = psql.get().getSQLState();

        if (sqlState == null || !isIntegrityError(sqlState)) {
            return Optional.empty();
        }

        var server = psql.get().getServerErrorMessage();
        var hibernate = chain.stream().filter(JDBCException.class::isInstance).map(JDBCException.class::cast).findFirst();
        var operation = DbOperation.of(hibernate.map(JDBCException::getSQL).orElse(null));
        var constraint = DbConstraint.find(constraintName(server, chain));

        return Optional.of(switch (sqlState) {
            case FOREIGN_KEY_VIOLATION -> foreignKey(operation, constraint.orElse(null), server);
            case NOT_NULL_VIOLATION -> notNull(operation, server);
            case STRING_TOO_LONG -> tooLong(operation, server);
            case UNIQUE_VIOLATION, CHECK_VIOLATION -> constraint
                    .map(c -> new ApiException(ErrorCode.DB_CONSTRAINT_VIOLATION, operation.getVerb(),
                            subject(c.getTable()), c.getDescription()))
                    .orElseGet(() -> unknown(operation, server));
            default -> unknown(operation, server);
        });
    }

    private static boolean isIntegrityError(String sqlState) {
        return sqlState.startsWith("23") || STRING_TOO_LONG.equals(sqlState);
    }

    private static ApiException foreignKey(DbOperation operation, @Nullable DbConstraint constraint,
                                           @Nullable ServerErrorMessage server) {

        if (constraint == null || constraint.getReferencedTable() == null) {
            return unknown(operation, server);
        }

        var child = constraint.getTable();
        var parent = constraint.getReferencedTable();
        var role = constraint.getDescription();

        return switch (side(constraint, server)) {
            case CHILD -> new ApiException(ErrorCode.DB_REFERENCE_MISSING, operation.getVerb(), subject(child), role);
            case PARENT -> new ApiException(ErrorCode.DB_REFERENCE_IN_USE, operation.getVerb(), subject(parent), role,
                    DbConstraint.tableLabel(child));
            case UNKNOWN -> new ApiException(ErrorCode.DB_REFERENCE_LINKED, operation.getVerb(), subject(parent), role,
                    DbConstraint.tableLabel(child));
        };
    }

    /**
     * The server message tells which side of the foreign key was being written: the referencing row on insert/update,
     * or the referenced row on update/delete. When the message is not recognizable, the table that raised the error
     * decides, unless the key references its own table, in which case it cannot be known.
     */
    private static ForeignKeySide side(DbConstraint constraint, @Nullable ServerErrorMessage server) {
        var message = messageOf(server);

        if (message.startsWith(CHILD_SIDE_PREFIX)) {
            return ForeignKeySide.CHILD;
        }

        if (message.startsWith(PARENT_SIDE_PREFIX)) {
            return ForeignKeySide.PARENT;
        }

        var table = tableOf(server);

        if (table == null || constraint.getTable().equals(constraint.getReferencedTable())) {
            return ForeignKeySide.UNKNOWN;
        }

        if (table.equals(constraint.getTable())) {
            return ForeignKeySide.CHILD;
        }

        return table.equals(constraint.getReferencedTable()) ? ForeignKeySide.PARENT : ForeignKeySide.UNKNOWN;
    }

    private static ApiException notNull(DbOperation operation, @Nullable ServerErrorMessage server) {
        var column = server == null ? null : server.getColumn();

        if (column == null) {
            return unknown(operation, server);
        }

        return new ApiException(ErrorCode.DB_NOT_NULL, operation.getVerb(), subject(tableOf(server)),
                column.replace('_', ' '));
    }

    private static ApiException tooLong(DbOperation operation, @Nullable ServerErrorMessage server) {
        var matcher = MAX_LENGTH.matcher(messageOf(server));

        if (!matcher.find()) {
            return unknown(operation, server);
        }

        return new ApiException(ErrorCode.DB_VALUE_TOO_LONG, operation.getVerb(), subject(tableOf(server)),
                matcher.group(1));
    }

    private static ApiException unknown(DbOperation operation, @Nullable ServerErrorMessage server) {
        return new ApiException(ErrorCode.DB_CONSTRAINT_UNKNOWN, operation.getVerb(),
                subject(tableOf(server)));
    }

    @Nullable
    private static String tableOf(@Nullable ServerErrorMessage server) {
        return server == null ? null : server.getTable();
    }

    private static String messageOf(@Nullable ServerErrorMessage server) {
        var message = server == null ? null : server.getMessage();
        return message == null ? "" : message;
    }

    private static String subject(@Nullable String table) {
        return table == null ? UNKNOWN_SUBJECT : "the " + DbConstraint.tableLabel(table);
    }

    @Nullable
    private static String constraintName(@Nullable ServerErrorMessage server, Iterable<Throwable> chain) {
        if (server != null && server.getConstraint() != null) {
            return server.getConstraint();
        }

        for (var cause : chain) {
            if (cause instanceof ConstraintViolationException violation && violation.getConstraintName() != null) {
                return violation.getConstraintName();
            }
        }

        var matcher = CONSTRAINT_IN_MESSAGE.matcher(messageOf(server));
        return matcher.find() ? matcher.group(1) : null;
    }

    private static List<Throwable> causeChain(Throwable error) {
        Set<Throwable> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        var chain = new ArrayList<Throwable>();

        for (var current = error; current != null && seen.add(current); current = current.getCause()) {
            chain.add(current);
        }

        return chain;
    }
}
