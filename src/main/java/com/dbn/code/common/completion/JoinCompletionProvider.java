/*
 * Copyright 2026 Oracle and/or its affiliates
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.dbn.code.common.completion;

import com.dbn.code.common.lookup.CodeCompletionLookupItem;
import com.dbn.code.common.style.DBLCodeStyleManager;
import com.dbn.code.common.style.options.CodeStyleCaseOption;
import com.dbn.common.util.Naming;
import com.dbn.language.common.DBLanguageDialect;
import com.dbn.language.common.psi.BasePsiElement;
import com.dbn.language.common.psi.IdentifierPsiElement;
import com.dbn.language.common.psi.LeafPsiElement;
import com.dbn.language.common.psi.PsiUtil;
import com.dbn.language.common.psi.TokenPsiElement;
import com.dbn.language.common.quotes.QuotePair;
import com.dbn.object.DBColumn;
import com.dbn.object.DBConstraint;
import com.dbn.object.DBDataset;
import com.dbn.object.DBSchema;
import com.dbn.object.common.DBObject;
import com.intellij.codeInsight.completion.PrioritizedLookupElement;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiWhiteSpace;
import com.intellij.psi.PsiComment;
import lombok.experimental.UtilityClass;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.dbn.common.util.Strings.toLowerCase;
import static com.dbn.language.common.quotes.QuoteEscaping.DATABASE;
import static com.dbn.object.DBSynonym.unwrap;

/**
 * Suggests complete join expressions right after a JOIN keyword, based on the foreign keys
 * between the datasets already present in the statement and other datasets in the database.
 * <pre>
 *   select * from orders o join |
 *     -> customers c on o.customer_id = c.id          (outgoing FK of ORDERS)
 *     -> order_items oi on oi.order_id = o.id         (incoming FK referencing ORDERS)
 * </pre>
 */
@UtilityClass
class JoinCompletionProvider {
    private static final String JOIN_TOKEN_ID = "KW_JOIN";
    private static final double PRIORITY = 100;

    /**
     * A dataset referenced in the statement before the JOIN keyword, along with the text
     * used to qualify its columns (alias if defined, the identifier text otherwise)
     */
    private record DatasetReference(DBDataset dataset, String qualifier) {}

    static boolean isJoinPosition(@Nullable LeafPsiElement leafBeforeCaret) {
        if (!(leafBeforeCaret instanceof TokenPsiElement token)) return false;
        return JOIN_TOKEN_ID.equals(token.getTokenType().getId());
    }

    /**
     * Must be invoked with read access (PSI is analysed synchronously,
     * database metadata is loaded asynchronously in the completion queue)
     */
    static void collectJoinVariants(@NotNull LeafPsiElement joinToken, @NotNull CodeCompletionLookupConsumer consumer) {
        CodeCompletionContext context = consumer.getContext();
        if (!context.isLiveConnection()) return;

        BasePsiElement scope = joinToken.getEnclosingScopeElement();
        if (scope == null) return;

        Set<String> takenNames = new HashSet<>();
        List<DatasetReference> references = collectDatasetReferences(scope, joinToken.getTextOffset(), takenNames);
        if (references.isEmpty()) return;

        DBSchema currentSchema = PsiUtil.getDatabaseSchema(scope);
        DBLanguageDialect dialect = joinToken.getLanguageDialect();
        CodeStyleCaseOption caseOption = DBLCodeStyleManager
                .getInstance(context.getFile().getProject())
                .getCodeStyleCaseSettings(context.getLanguage())
                .getObjectCaseOption();

        JoinTextBuilder textBuilder = new JoinTextBuilder(currentSchema, dialect, caseOption, takenNames);
        context.queue(() -> {
            Set<String> emitted = new HashSet<>();
            for (DatasetReference reference : references) {
                collectOutgoingJoins(reference, textBuilder, consumer, emitted);
                collectIncomingJoins(reference, textBuilder, consumer, emitted);
            }
        });
    }

    /**
     * outgoing: the referenced dataset holds the foreign key
     * {@code <target> t on <ref>.fk_col = t.pk_col}
     */
    private static void collectOutgoingJoins(DatasetReference reference, JoinTextBuilder textBuilder, CodeCompletionLookupConsumer consumer, Set<String> emitted) {
        List<DBConstraint> constraints = reference.dataset().getConstraints();
        if (constraints == null) return;

        for (DBConstraint constraint : constraints) {
            consumer.checkCancelled();
            if (!constraint.isForeignKey()) continue;

            DBConstraint targetConstraint = constraint.getForeignKeyConstraint();
            if (targetConstraint == null) continue;

            DBDataset targetDataset = targetConstraint.getDataset();
            if (targetDataset == null) continue;

            String text = textBuilder.build(reference, constraint, targetConstraint, targetDataset, true);
            addLookupItem(consumer, emitted, text, targetDataset, constraint);
        }
    }

    /**
     * incoming: another dataset holds a foreign key referencing the referenced dataset
     * {@code <source> s on s.fk_col = <ref>.pk_col}
     */
    private static void collectIncomingJoins(DatasetReference reference, JoinTextBuilder textBuilder, CodeCompletionLookupConsumer consumer, Set<String> emitted) {
        DBDataset dataset = reference.dataset();
        Set<DBConstraint> foreignKeys = new LinkedHashSet<>();
        for (DBColumn column : dataset.getColumns()) {
            consumer.checkCancelled();
            if (!column.isPrimaryKey()) continue;

            for (DBColumn referencingColumn : column.getReferencingColumns()) {
                for (DBConstraint constraint : referencingColumn.getConstraints()) {
                    if (!constraint.isForeignKey()) continue;

                    DBConstraint targetConstraint = constraint.getForeignKeyConstraint();
                    if (targetConstraint == null) continue;
                    if (!Objects.equals(targetConstraint.getDataset(), dataset)) continue;

                    foreignKeys.add(constraint);
                }
            }
        }

        for (DBConstraint constraint : foreignKeys) {
            consumer.checkCancelled();
            DBDataset sourceDataset = constraint.getDataset();
            DBConstraint targetConstraint = constraint.getForeignKeyConstraint();
            if (sourceDataset == null || targetConstraint == null) continue;

            String text = textBuilder.build(reference, targetConstraint, constraint, sourceDataset, false);
            addLookupItem(consumer, emitted, text, sourceDataset, constraint);
        }
    }

    private static void addLookupItem(CodeCompletionLookupConsumer consumer, Set<String> emitted, @Nullable String text, DBDataset joinedDataset, DBConstraint constraint) {
        if (text == null) return;
        if (!emitted.add(text)) return;

        CodeCompletionLookupItem lookupItem = new CodeCompletionLookupItem(
                text,
                joinedDataset.getIcon(),
                text,
                "FK " + constraint.getName(),
                true);

        consumer.getContext().getResult().addElement(PrioritizedLookupElement.withPriority(lookupItem, PRIORITY));
    }

    /*********************************************************
     *                   PSI analysis                        *
     *********************************************************/

    private static List<DatasetReference> collectDatasetReferences(BasePsiElement scope, int boundaryOffset, Set<String> takenNames) {
        List<LeafPsiElement> leafs = new ArrayList<>();
        collectLeafs(scope, boundaryOffset, leafs);

        List<DatasetReference> references = new ArrayList<>();
        for (int i = 0; i < leafs.size(); i++) {
            LeafPsiElement leaf = leafs.get(i);
            if (!(leaf instanceof IdentifierPsiElement identifier)) continue;
            if (identifier.getEnclosingScopeElement() != scope) continue;

            if (identifier.isAlias() && identifier.isDefinition()) {
                takenNames.add(toLowerCase(identifier.getUnquotedText().toString()));
                continue;
            }

            if (!identifier.isObject() || !identifier.isReference()) continue;

            DBObject object = unwrap(identifier.getUnderlyingObject());
            if (!(object instanceof DBDataset dataset)) continue;

            String qualifier = lookupAlias(leafs, i);
            if (qualifier == null) qualifier = identifier.getText();

            takenNames.add(toLowerCase(qualifier));
            references.add(new DatasetReference(dataset, qualifier));
        }
        return references;
    }

    @Nullable
    private static String lookupAlias(List<LeafPsiElement> leafs, int objectIndex) {
        int index = objectIndex + 1;
        if (index < leafs.size() && leafs.get(index) instanceof TokenPsiElement token && "as".equalsIgnoreCase(token.getText())) {
            index++;
        }
        if (index >= leafs.size()) return null;

        if (leafs.get(index) instanceof IdentifierPsiElement alias && alias.isAlias() && alias.isDefinition()) {
            return alias.getText();
        }
        return null;
    }

    private static void collectLeafs(PsiElement element, int boundaryOffset, List<LeafPsiElement> leafs) {
        PsiElement child = element.getFirstChild();
        while (child != null) {
            if (child.getTextOffset() >= boundaryOffset) return;
            if (child instanceof LeafPsiElement leaf) {
                leafs.add(leaf);
            } else if (!(child instanceof PsiWhiteSpace) && !(child instanceof PsiComment)) {
                collectLeafs(child, boundaryOffset, leafs);
            }
            child = child.getNextSibling();
        }
    }

    /*********************************************************
     *                   Text builder                        *
     *********************************************************/

    private record JoinTextBuilder(
            @Nullable DBSchema currentSchema,
            DBLanguageDialect dialect,
            CodeStyleCaseOption caseOption,
            Set<String> takenNames) {

        /**
         * @param reference the dataset already present in the statement
         * @param referenceConstraint the constraint on the referenced dataset side
         * @param joinedConstraint the constraint on the joined dataset side
         * @param joinedDataset the dataset to be joined
         * @param outgoing whether the reference holds the foreign key (determines column ordering)
         */
        @Nullable
        String build(DatasetReference reference, DBConstraint referenceConstraint, DBConstraint joinedConstraint, DBDataset joinedDataset, boolean outgoing) {
            String alias = createAlias(joinedDataset);

            DBConstraint foreignKey = outgoing ? referenceConstraint : joinedConstraint;
            DBConstraint primaryKey = outgoing ? joinedConstraint : referenceConstraint;

            List<DBColumn> fkColumns = new ArrayList<>(foreignKey.getColumns());
            if (fkColumns.isEmpty()) return null;
            fkColumns.sort(Comparator.comparingInt(c -> foreignKey.getColumnPosition(c)));

            StringBuilder text = new StringBuilder();
            text.append(datasetName(joinedDataset)).append(' ').append(alias).append(" on ");

            boolean first = true;
            for (DBColumn fkColumn : fkColumns) {
                DBColumn pkColumn = primaryKey.getColumnForPosition(foreignKey.getColumnPosition(fkColumn));
                if (pkColumn == null) return null;

                DBColumn referenceColumn = outgoing ? fkColumn : pkColumn;
                DBColumn joinedColumn = outgoing ? pkColumn : fkColumn;

                if (!first) text.append(" and ");
                text.append(reference.qualifier()).append('.').append(objectName(referenceColumn));
                text.append(" = ");
                text.append(alias).append('.').append(objectName(joinedColumn));
                first = false;
            }
            return text.toString();
        }

        private String createAlias(DBDataset dataset) {
            String base = Naming.createAliasName(dataset.getName());
            return Naming.nextNumberedIdentifier(base, false, a ->
                    takenNames.contains(toLowerCase(a)) ||
                    dialect.isReservedWord(a));
        }

        private String datasetName(DBDataset dataset) {
            String name = objectName(dataset);
            DBSchema schema = dataset.getSchema();
            if (schema != null && !Objects.equals(schema, currentSchema)) {
                name = objectName(schema) + '.' + name;
            }
            return name;
        }

        private String objectName(DBObject object) {
            String name = object.getName();
            if (object.needsNameQuoting()) {
                QuotePair quotes = object.getCompatibilityInterface().getDefaultIdentifierQuotes();
                return quotes.quote(name, DATABASE);
            }
            return caseOption.format(name);
        }
    }
}
