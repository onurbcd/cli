package com.onurbcd.cli.persistency.repository;

import com.onurbcd.cli.dto.ItemDto;
import com.onurbcd.cli.dto.category.CategoryDto;
import com.onurbcd.cli.persistency.entity.Category;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CategoryRepository extends EruRepository<Category, CategoryDto> {

        @Modifying
        @Query("update Category c" +
                        " set c.lastBranch = :lastBranch" +
                        " where c.id = :id")
        void updateLastBranch(@Param("lastBranch") Boolean lastBranch, @Param("id") UUID id);

        @Query("select count(*)" +
                        " from Category c" +
                        " inner join c.parent p" +
                        " where p.id = :parentId")
        long countChildren(@Param("parentId") UUID parentId);

        @Override
        @Modifying
        @Query("update Category c set c.active = :active where c.id = :id")
        int updateActive(UUID id, Boolean active);

        @Query("select new com.onurbcd.cli.dto.ItemDto(c.id, c.name)" +
                        " from Category c" +
                        " where (:id is null or c.id != :id)" +
                        " and (:excludeAtar = false or c.name != 'Atar')" +
                        " order by c.name")
        List<ItemDto> getCategoryItems(@Param("id") UUID id, @Param("excludeAtar") boolean excludeAtar);

        /**
         * Walks the hierarchy in the database, starting at the category with the given name (or at the roots when
         * {@code name} is null) and descending through children. The status filter is applied at every level, so a
         * category hidden by it also hides its subtree.
         */
        @Query(nativeQuery = true, value = """
                        with recursive tree as (
                            select c.id, c.name, c.parent_id, c.active
                            from category c
                            where ((cast(:name as varchar) is null and c.parent_id is null) or c.name = :name)
                              and (cast(:active as boolean) is null or c.active = :active)
                            union all
                            select c.id, c.name, c.parent_id, c.active
                            from category c
                            inner join tree t on c.parent_id = t.id
                            where (cast(:active as boolean) is null or c.active = :active)
                        )
                        select id, name, parent_id as parentId, active from tree order by name
                        """)
        List<CategoryTreeRow> getTreeRows(@Param("name") String name, @Param("active") Boolean active);
}
