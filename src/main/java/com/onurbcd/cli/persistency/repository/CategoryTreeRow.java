package com.onurbcd.cli.persistency.repository;

import java.util.UUID;

/**
 * One row of the recursive category-tree query.
 */
public interface CategoryTreeRow {

    UUID getId();

    String getName();

    UUID getParentId();

    boolean getActive();
}
