package com.onurbcd.cli.enums;

/**
 * The type of a database constraint, as far as error messages need to tell them apart.
 */
public enum ConstraintKind {
    PRIMARY_KEY, UNIQUE, CHECK, FOREIGN_KEY
}
