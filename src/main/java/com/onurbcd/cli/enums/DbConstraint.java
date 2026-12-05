package com.onurbcd.cli.enums;

import lombok.Getter;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.onurbcd.cli.util.Constant.*;

/**
 * Catalog of every named constraint created by the Flyway migrations, with the domain wording used when the database
 * rejects a write. A new migration that adds a constraint must add its entry here; {@code DbConstraintTest} compares
 * this catalog with the constraints of a real migrated database and fails when one is missing.
 */
public enum DbConstraint {

    // PRIMARY KEYS
    SECRET_PKEY(SECRET_PKEY_CONSTRAINT, ConstraintKind.PRIMARY_KEY, SECRET_TABLE, null, ID_COLUMN, SECRET_PKEY_DESCRIPTION),
    PK_CATEGORY(PK_CATEGORY_CONSTRAINT, ConstraintKind.PRIMARY_KEY, CATEGORY_TABLE, null, ID_COLUMN, PK_CATEGORY_DESCRIPTION),
    BILL_TYPE_PKEY(BILL_TYPE_PKEY_CONSTRAINT, ConstraintKind.PRIMARY_KEY, BILL_TYPE_TABLE, null, ID_COLUMN, BILL_TYPE_PKEY_DESCRIPTION),
    BUDGET_PKEY(BUDGET_PKEY_CONSTRAINT, ConstraintKind.PRIMARY_KEY, BUDGET_TABLE, null, ID_COLUMN, BUDGET_PKEY_DESCRIPTION),
    PK_DAY(PK_DAY_CONSTRAINT, ConstraintKind.PRIMARY_KEY, DAY_TABLE, null, ID_COLUMN, PK_DAY_DESCRIPTION),
    PK_INCOME_SOURCE(PK_INCOME_SOURCE_CONSTRAINT, ConstraintKind.PRIMARY_KEY, INCOME_SOURCE_TABLE, null, ID_COLUMN, PK_INCOME_SOURCE_DESCRIPTION),
    PK_SOURCE(PK_SOURCE_CONSTRAINT, ConstraintKind.PRIMARY_KEY, SOURCE_TABLE, null, ID_COLUMN, PK_SOURCE_DESCRIPTION),
    PK_DOCUMENT(PK_DOCUMENT_CONSTRAINT, ConstraintKind.PRIMARY_KEY, DOCUMENT_TABLE, null, ID_COLUMN, PK_DOCUMENT_DESCRIPTION),
    PK_BALANCE(PK_BALANCE_CONSTRAINT, ConstraintKind.PRIMARY_KEY, BALANCE_TABLE, null, ID_COLUMN, PK_BALANCE_DESCRIPTION),
    PK_BALANCE_DOCUMENT(PK_BALANCE_DOCUMENT_CONSTRAINT, ConstraintKind.PRIMARY_KEY, BALANCE_DOCUMENT_TABLE, null, BALANCE_ID_DOCUMENT_ID_COLUMNS, PK_BALANCE_DOCUMENT_DESCRIPTION),
    PK_BILL(PK_BILL_CONSTRAINT, ConstraintKind.PRIMARY_KEY, BILL_TABLE, null, ID_COLUMN, PK_BILL_DESCRIPTION),

    // UNIQUE
    UK_SECRET_NAME(UK_SECRET_NAME_CONSTRAINT, ConstraintKind.UNIQUE, SECRET_TABLE, null, NAME_COLUMN, UK_SECRET_NAME_DESCRIPTION),
    UC_CATEGORY_NAME(UC_CATEGORY_NAME_CONSTRAINT, ConstraintKind.UNIQUE, CATEGORY_TABLE, null, NAME_COLUMN, UC_CATEGORY_NAME_DESCRIPTION),
    UK_BILL_TYPE_NAME(UK_BILL_TYPE_NAME_CONSTRAINT, ConstraintKind.UNIQUE, BILL_TYPE_TABLE, null, NAME_COLUMN, UK_BILL_TYPE_NAME_DESCRIPTION),
    UK_BUDGET_NAME_REF_YEAR_REF_MONTH(UK_BUDGET_NAME_REF_YEAR_REF_MONTH_CONSTRAINT, ConstraintKind.UNIQUE, BUDGET_TABLE, null, NAME_REF_YEAR_REF_MONTH_COLUMNS, UK_BUDGET_NAME_REF_YEAR_REF_MONTH_DESCRIPTION),
    UK_BUDGET_SEQUENCE_REF_YEAR_REF_MONTH(UK_BUDGET_SEQUENCE_REF_YEAR_REF_MONTH_CONSTRAINT, ConstraintKind.UNIQUE, BUDGET_TABLE, null, SEQUENCE_REF_YEAR_REF_MONTH_COLUMNS, UK_BUDGET_SEQUENCE_REF_YEAR_REF_MONTH_DESCRIPTION),
    UC_DAY_CALENDAR_DATE(UC_DAY_CALENDAR_DATE_CONSTRAINT, ConstraintKind.UNIQUE, DAY_TABLE, null, CALENDAR_DATE_COLUMN, UC_DAY_CALENDAR_DATE_DESCRIPTION),
    UC_INCOME_SOURCE_NAME(UC_INCOME_SOURCE_NAME_CONSTRAINT, ConstraintKind.UNIQUE, INCOME_SOURCE_TABLE, null, NAME_COLUMN, UC_INCOME_SOURCE_NAME_DESCRIPTION),
    UC_SOURCE_NAME(UC_SOURCE_NAME_CONSTRAINT, ConstraintKind.UNIQUE, SOURCE_TABLE, null, NAME_COLUMN, UC_SOURCE_NAME_DESCRIPTION),
    UC_BALANCE_SEQUENCE_DAY_ID_BALANCE_TYPE(UC_BALANCE_SEQUENCE_DAY_ID_BALANCE_TYPE_CONSTRAINT, ConstraintKind.UNIQUE, BALANCE_TABLE, null, SEQUENCE_DAY_ID_BALANCE_TYPE_COLUMNS, UC_BALANCE_SEQUENCE_DAY_ID_BALANCE_TYPE_DESCRIPTION),
    UC_BALANCE_DOCUMENT_ID(UC_BALANCE_DOCUMENT_ID_CONSTRAINT, ConstraintKind.UNIQUE, BALANCE_DOCUMENT_TABLE, null, DOCUMENT_ID_COLUMN, UC_BALANCE_DOCUMENT_ID_DESCRIPTION),
    UC_BILL_BUDGET_ID(UC_BILL_BUDGET_ID_CONSTRAINT, ConstraintKind.UNIQUE, BILL_TABLE, null, BUDGET_ID_COLUMN, UC_BILL_BUDGET_ID_DESCRIPTION),

    // CHECK
    BUDGET_REF_MONTH_CHECK(BUDGET_REF_MONTH_CHECK_CONSTRAINT, ConstraintKind.CHECK, BUDGET_TABLE, null, REF_MONTH_COLUMN, BUDGET_REF_MONTH_CHECK_DESCRIPTION),
    BUDGET_SEQUENCE_CHECK(BUDGET_SEQUENCE_CHECK_CONSTRAINT, ConstraintKind.CHECK, BUDGET_TABLE, null, SEQUENCE_COLUMN, BUDGET_SEQUENCE_CHECK_DESCRIPTION),

    // FOREIGN KEYS (table = referencing side, referenced = referenced side, role = what the referenced row is for)
    FK_CATEGORY_CATEGORY_PARENT_ID(FK_CATEGORY_CATEGORY_PARENT_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, CATEGORY_TABLE, CATEGORY_TABLE, PARENT_ID_COLUMN, FK_CATEGORY_CATEGORY_PARENT_ID_ROLE),
    FK_BILL_TYPE_CATEGORY_ID(FK_BILL_TYPE_CATEGORY_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TYPE_TABLE, CATEGORY_TABLE, CATEGORY_ID_COLUMN, CATEGORY_ENTITY),
    FK_BUDGET_BILL_TYPE_ID(FK_BUDGET_BILL_TYPE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BUDGET_TABLE, BILL_TYPE_TABLE, BILL_TYPE_ID_COLUMN, BILL_TYPE_ENTITY),
    FK_SOURCE_INCOME_SOURCE_ID(FK_SOURCE_INCOME_SOURCE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, SOURCE_TABLE, INCOME_SOURCE_TABLE, INCOME_SOURCE_ID_COLUMN, INCOME_SOURCE_ENTITY),
    FK_BALANCE_CATEGORY_ID(FK_BALANCE_CATEGORY_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BALANCE_TABLE, CATEGORY_TABLE, CATEGORY_ID_COLUMN, CATEGORY_ENTITY),
    FK_BALANCE_DAY_ID(FK_BALANCE_DAY_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BALANCE_TABLE, DAY_TABLE, DAY_ID_COLUMN, DAY_ENTITY),
    FK_BALANCE_SOURCE_ID(FK_BALANCE_SOURCE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BALANCE_TABLE, SOURCE_TABLE, SOURCE_ID_COLUMN, SOURCE_ENTITY),
    FK_BALANCE_DOCUMENT_BALANCE_ID(FK_BALANCE_DOCUMENT_BALANCE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BALANCE_DOCUMENT_TABLE, BALANCE_TABLE, BALANCE_ID_COLUMN, BALANCE_ENTITY),
    FK_BALANCE_DOCUMENT_DOCUMENT_ID(FK_BALANCE_DOCUMENT_DOCUMENT_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BALANCE_DOCUMENT_TABLE, DOCUMENT_TABLE, DOCUMENT_ID_COLUMN, DOCUMENT_ENTITY),
    FK_BILL_BALANCE_ID(FK_BILL_BALANCE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, BALANCE_TABLE, BALANCE_ID_COLUMN, BALANCE_ENTITY),
    FK_BILL_BILL_TYPE_ID(FK_BILL_BILL_TYPE_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, BILL_TYPE_TABLE, BILL_TYPE_ID_COLUMN, BILL_TYPE_ENTITY),
    FK_BILL_BUDGET_ID(FK_BILL_BUDGET_ID_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, BUDGET_TABLE, BUDGET_ID_COLUMN, BUDGET_ENTITY),
    FK_BILL_DAY_ID_1(FK_BILL_DAY_ID_1_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DAY_TABLE, DOCUMENT_DATE_ID_COLUMN, FK_BILL_DAY_ID_1_ROLE),
    FK_BILL_DAY_ID_2(FK_BILL_DAY_ID_2_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DAY_TABLE, DUE_DATE_ID_COLUMN, FK_BILL_DAY_ID_2_ROLE),
    FK_BILL_DAY_ID_3(FK_BILL_DAY_ID_3_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DAY_TABLE, PAYMENT_DATE_ID_COLUMN, FK_BILL_DAY_ID_3_ROLE),
    FK_BILL_DAY_ID_4(FK_BILL_DAY_ID_4_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DAY_TABLE, REFERENCE_DAY_ID_COLUMN, FK_BILL_DAY_ID_4_ROLE),
    FK_BILL_DOCUMENT_ID_1(FK_BILL_DOCUMENT_ID_1_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DOCUMENT_TABLE, BILL_DOCUMENT_ID_COLUMN, FK_BILL_DOCUMENT_ID_1_ROLE),
    FK_BILL_DOCUMENT_ID_2(FK_BILL_DOCUMENT_ID_2_CONSTRAINT, ConstraintKind.FOREIGN_KEY, BILL_TABLE, DOCUMENT_TABLE, RECEIPT_ID_COLUMN, FK_BILL_DOCUMENT_ID_2_ROLE);

    /**
     * Display name of each table, used in messages when the table is known but the constraint is not.
     */
    private static final Map<String, String> TABLE_LABELS = Map.ofEntries(
            Map.entry(BALANCE_TABLE, BALANCE_ENTITY),
            Map.entry(BALANCE_DOCUMENT_TABLE, BALANCE_DOCUMENT_ENTITY),
            Map.entry(BILL_TABLE, BILL_ENTITY),
            Map.entry(BILL_TYPE_TABLE, BILL_TYPE_ENTITY),
            Map.entry(BUDGET_TABLE, BUDGET_ENTITY),
            Map.entry(CATEGORY_TABLE, CATEGORY_ENTITY),
            Map.entry(DAY_TABLE, DAY_ENTITY),
            Map.entry(DOCUMENT_TABLE, DOCUMENT_ENTITY),
            Map.entry(INCOME_SOURCE_TABLE, INCOME_SOURCE_ENTITY),
            Map.entry(SECRET_TABLE, SECRET_ENTITY),
            Map.entry(SOURCE_TABLE, SOURCE_ENTITY));

    private static final Map<String, DbConstraint> BY_NAME = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(DbConstraint::getConstraintName, Function.identity()));

    @Getter
    private final String constraintName;
    @Getter
    private final ConstraintKind kind;
    /**
     * -- GETTER --
     *  The table that owns the constraint (the referencing table for a foreign key).
     */
    @Getter
    private final String table;
    @Nullable
    private final String referencedTable;
    @Getter
    private final String columns;
    /**
     * -- GETTER --
     *  For a foreign key, what the referenced row is for (e.g. "payment date"); otherwise the reason the database gives
     * for the rejection, phrased as a clause.
     */
    @Getter
    private final String description;

    DbConstraint(String constraintName, ConstraintKind kind, String table, @Nullable String referencedTable, String columns,
                 String description) {

        this.constraintName = constraintName;
        this.kind = kind;
        this.table = table;
        this.referencedTable = referencedTable;
        this.columns = columns;
        this.description = description;
    }

    public static Optional<DbConstraint> find(@Nullable String constraintName) {
        return Optional.ofNullable(constraintName).map(BY_NAME::get);
    }

    /**
     * Human readable name of a table, falling back to the table name itself with underscores replaced.
     */
    public static String tableLabel(String table) {
        return TABLE_LABELS.getOrDefault(table, table.replace('_', ' '));
    }

    /**
     * The referenced table of a foreign key, {@code null} for any other kind.
     */
    @Nullable
    public String getReferencedTable() {
        return referencedTable;
    }
}
