package io.quarkus.updates.core.quarkus40.jackson;

import java.util.ArrayList;
import java.util.List;

import org.openrewrite.Cursor;
import org.openrewrite.java.tree.Comment;
import org.openrewrite.java.tree.J;
import org.openrewrite.java.tree.Space;

/**
 * Workarounds needed to run the recipes copied from rewrite-jackson (see the {@code upstream} package) on the
 * OpenRewrite version this project builds against, which is older than the one they were written for.
 * <p>
 * To be dropped once OpenRewrite is upgraded.
 */
public final class OldRewriteCompat {

    private static final String CONTINUATION_INDENT = "        ";

    private OldRewriteCompat() {
    }

    /**
     * With the OpenRewrite version we use, a line comment added in front of an expression that does not start its
     * line is not followed by a line break, so the comment swallows the expression:
     *
     * <pre>
     * Foo foo = // TODO ... mapper.setLocale(locale);
     * </pre>
     *
     * This moves the expression to its own line, as more recent OpenRewrite versions do.
     *
     * @param commented the tree a line comment has just been added to
     * @param cursor a cursor positioned on the tree, or on the tree it replaces
     */
    public static <T extends J> T keepCodeOutOfLineComment(T commented, Cursor cursor) {
        List<Comment> comments = commented.getPrefix().getComments();
        if (comments.isEmpty()) {
            return commented;
        }
        Comment last = comments.get(comments.size() - 1);
        if (last.isMultiline() || last.getSuffix().contains("\n")) {
            return commented;
        }
        List<Comment> fixed = new ArrayList<>(comments);
        fixed.set(fixed.size() - 1, last.withSuffix("\n" + enclosingIndent(cursor) + CONTINUATION_INDENT));
        return commented.withPrefix(commented.getPrefix().withComments(fixed));
    }

    private static String enclosingIndent(Cursor cursor) {
        for (Cursor c = cursor.getParent(); c != null; c = c.getParent()) {
            if (!(c.getValue() instanceof J)) {
                continue;
            }
            Space prefix = ((J) c.getValue()).getPrefix();
            String whitespace = prefix.getComments().isEmpty() ? prefix.getWhitespace()
                    : prefix.getComments().get(prefix.getComments().size() - 1).getSuffix();
            int lineBreak = whitespace.lastIndexOf('\n');
            if (lineBreak >= 0) {
                return whitespace.substring(lineBreak + 1);
            }
        }
        return "";
    }
}
