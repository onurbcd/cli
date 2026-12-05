package com.onurbcd.cli.enums;

/**
 * Which side of a foreign key a rejected write touched: the referencing row ({@link #CHILD}), the referenced row
 * ({@link #PARENT}) or neither could be determined.
 */
public enum ForeignKeySide {
    CHILD, PARENT, UNKNOWN
}
