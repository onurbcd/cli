package com.onurbcd.cli.helper;

import com.onurbcd.cli.annotation.Helper;
import com.onurbcd.cli.dto.Dtoable;
import com.onurbcd.cli.dto.category.CategoryTreeNode;
import com.onurbcd.cli.enums.Codeable;
import com.onurbcd.cli.enums.EruTable;
import com.onurbcd.cli.formatter.BigDecimalFormatter;
import com.onurbcd.cli.formatter.CodeableFormatter;
import com.onurbcd.cli.formatter.LocalDateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.shell.jline.tui.table.*;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;

import static com.onurbcd.cli.util.Constant.*;

@Helper
@RequiredArgsConstructor
public class ShellHelper {

    private final ObjectMapper eruMapper;
    private final LocalDateTimeFormatter localDateTimeFormatter;
    private final BigDecimalFormatter bigDecimalFormatter;
    private final CodeableFormatter codeableFormatter;

    public String printJson(Dtoable dtoable) {
        return eruMapper.writerWithDefaultPrettyPrinter().writeValueAsString(dtoable);
    }

    public String printTable(Page<Dtoable> page, EruTable table) {
        var tableBuilder = new TableBuilder(new BeanListTableModel<>(
                page.getContent(), new LinkedHashMap<>(table.getHeaders())))
                .addFullBorder(BorderStyle.fancy_heavy)
                .on(CellMatchers.ofType(LocalDateTime.class)).addFormatter(localDateTimeFormatter)
                .on(CellMatchers.ofType(BigDecimal.class)).addFormatter(bigDecimalFormatter)
                .on(CellMatchers.ofType(Number.class)).addAligner(SimpleHorizontalAligner.right)
                .on(CellMatchers.ofType(Codeable.class)).addFormatter(codeableFormatter)
                .on(CellMatchers.row(0)).addAligner(SimpleHorizontalAligner.center);

        var pageInfo = PAGE_INFO.formatted(page.getNumberOfElements(), page.getNumber() + 1, page.getTotalElements(),
                page.getTotalPages());

        return tableBuilder.build().render(1000) + pageInfo;
    }

    public <T> String printTable(Iterable<T> iterable, EruTable table) {
        return new TableBuilder(new BeanListTableModel<>(iterable, new LinkedHashMap<>(table.getHeaders())))
                .addFullBorder(BorderStyle.fancy_heavy)
                .on(CellMatchers.ofType(BigDecimal.class)).addFormatter(bigDecimalFormatter)
                .on(CellMatchers.ofType(Number.class)).addAligner(SimpleHorizontalAligner.right)
                .on(CellMatchers.ofType(Codeable.class)).addFormatter(codeableFormatter)
                .on(CellMatchers.row(0)).addAligner(SimpleHorizontalAligner.center)
                .build()
                .render(1000);
    }

    public String printTree(List<CategoryTreeNode> roots) {
        var out = new StringBuilder();

        for (var root : roots) {
            appendNode(out, root, "", "");
        }

        return out.toString();
    }

    private void appendNode(StringBuilder out, CategoryTreeNode node, String linePrefix, String childPrefix) {
        out.append(linePrefix).append(node.getName());

        if (!node.isActive()) {
            out.append(TREE_INACTIVE);
        }

        out.append(System.lineSeparator());
        var children = node.getChildren();

        for (var i = 0; i < children.size(); i++) {
            var last = i == children.size() - 1;
            appendNode(out, children.get(i), childPrefix + (last ? TREE_LAST : TREE_BRANCH),
                    childPrefix + (last ? TREE_BLANK : TREE_PIPE));
        }
    }

    public String error(String message) {
        return ANSI_RED + message + ANSI_RESET;
    }

    public String success(String message) {
        return ANSI_GREEN + message + ANSI_RESET;
    }

    public String warning(String message) {
        return ANSI_YELLOW + message + ANSI_RESET;
    }
}
