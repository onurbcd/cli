package com.onurbcd.cli.service;

import com.onurbcd.cli.annotation.PrimeService;
import com.onurbcd.cli.dto.Dtoable;
import com.onurbcd.cli.dto.category.CategoryDto;
import com.onurbcd.cli.dto.category.CategorySaveDto;
import com.onurbcd.cli.dto.category.CategoryTreeNode;
import com.onurbcd.cli.dto.filter.CategoryFilter;
import com.onurbcd.cli.dto.filter.Filterable;
import com.onurbcd.cli.enums.Domain;
import com.onurbcd.cli.enums.QueryType;
import com.onurbcd.cli.mapper.CategoryToEntityMapper;
import com.onurbcd.cli.persistency.entity.Category;
import com.onurbcd.cli.persistency.predicate.CategoryPredicateBuilder;
import com.onurbcd.cli.persistency.repository.CategoryRepository;
import com.onurbcd.cli.validator.CategoryValidator;
import com.querydsl.core.types.Predicate;
import org.jspecify.annotations.Nullable;
import org.springframework.shell.jline.tui.component.flow.SelectItem;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@PrimeService(Domain.CATEGORY)
public class CategoryService
        extends AbstractCrudService<Category, CategoryDto, CategoryPredicateBuilder, CategorySaveDto> {

    private final CategoryRepository repository;
    private final CategoryToEntityMapper toEntityMapper;
    private final CategoryValidator validationService;

    public CategoryService(CategoryRepository repository, CategoryToEntityMapper toEntityMapper,
                           CategoryValidator validationService) {

        super(repository, toEntityMapper, QueryType.CUSTOM, CategoryPredicateBuilder.class);
        this.repository = repository;
        this.toEntityMapper = toEntityMapper;
        this.validationService = validationService;
    }

    @Override
    @Transactional
    public String save(Dtoable dto, UUID id) {
        var categorySaveDto = (CategorySaveDto) dto;
        var current = id != null ? (CategoryDto) getById(id) : null;
        validationService.validate(categorySaveDto, current, id);
        var parent = id == null ? (CategoryDto) getById(categorySaveDto.getParentId()) : null;
        var category = fillValues(categorySaveDto, current, parent);
        category = repository.save(category);

        if (parent != null && Boolean.TRUE.equals(parent.getLastBranch())) {
            repository.updateLastBranch(Boolean.FALSE, parent.getId());
        }

        return category.getId().toString();
    }

    @Override
    public void delete(UUID id) {
        var category = (CategoryDto) getById(id);
        validationService.validateDelete(category);
        repository.deleteById(id);
        var childrenCount = repository.countChildren(category.getParentId());

        if (childrenCount == 0) {
            repository.updateLastBranch(Boolean.TRUE, category.getParentId());
        }
    }

    @Override
    protected Predicate getPredicate(Filterable filter) {
        return CategoryPredicateBuilder.all((CategoryFilter) filter);
    }

    public List<SelectItem> getCategoryItems(UUID id, boolean excludeAtar) {
        return repository
                .getCategoryItems(id, excludeAtar)
                .stream()
                .map(categoryItem -> SelectItem.of(categoryItem.getName(), categoryItem.getId().toString()))
                .toList();
    }

    /**
     * Builds the category hierarchy from a single recursive database query that already applies {@code name} and
     * {@code active}; a category hidden by {@code active} also hides its subtree.
     *
     * @param name the exact name of the category whose subtree (itself and all its descendants) is returned, or
     *             {@code null} for the whole forest
     * @param active only categories with this status, or {@code null} for all of them
     * @return the root nodes, each with its children attached
     */
    @Transactional(readOnly = true)
    public List<CategoryTreeNode> getTree(@Nullable String name, @Nullable Boolean active) {
        var rows = repository.getTreeRows(name, active);

        var byId = new HashMap<UUID, CategoryTreeNode>();

        for (var row : rows) {
            byId.put(row.getId(), new CategoryTreeNode(row.getId(), row.getName(), row.getParentId(), row.getActive()));
        }

        var roots = new ArrayList<CategoryTreeNode>();

        for (var row : rows) {
            var node = byId.get(row.getId());
            var parent = row.getParentId() != null ? byId.get(row.getParentId()) : null;

            if (parent != null) {
                parent.getChildren().add(node);
            } else {
                roots.add(node);
            }
        }

        return roots;
    }

    private Category fillValues(CategorySaveDto categorySaveDto, @Nullable CategoryDto current,
                                @Nullable CategoryDto parent) {

        var category = toEntityMapper.apply(categorySaveDto);
        category.setCreatedDate(current != null ? current.getCreatedDate() : null);
        category.setId(current != null ? current.getId() : null);
        category.setParent(new Category(current != null ? current.getParentId() : categorySaveDto.getParentId()));
        category.setLevel(
                current != null ? current.getLevel() : (short) (Objects.requireNonNull(parent).getLevel() + 1));
        category.setLastBranch(current != null ? current.getLastBranch() : Boolean.TRUE);
        return category;
    }
}
