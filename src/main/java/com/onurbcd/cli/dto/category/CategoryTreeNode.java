package com.onurbcd.cli.dto.category;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A category in the tree view: the projected columns plus the children attached while the hierarchy is built.
 */
@Getter
public class CategoryTreeNode {

    private final UUID id;
    private final String name;
    private final UUID parentId;
    private final boolean active;
    private final List<CategoryTreeNode> children = new ArrayList<>();

    public CategoryTreeNode(UUID id, String name, UUID parentId, boolean active) {
        this.id = id;
        this.name = name;
        this.parentId = parentId;
        this.active = active;
    }
}
