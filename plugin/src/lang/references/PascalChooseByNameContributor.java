package com.siberika.idea.pascal.lang.references;

import com.intellij.navigation.ChooseByNameContributor;
import com.intellij.navigation.NavigationItem;
import com.intellij.openapi.project.Project;
import com.intellij.psi.codeStyle.MinusculeMatcher;
import com.intellij.psi.codeStyle.NameUtil;
import com.intellij.psi.search.GlobalSearchScope;
import com.intellij.psi.stubs.StubIndex;
import com.intellij.psi.stubs.StubIndexKey;
import com.intellij.util.CommonProcessors;
import com.intellij.util.Processor;
import com.intellij.util.containers.SmartHashSet;

import java.util.ArrayList;
import java.util.List;

import com.siberika.idea.pascal.lang.psi.PascalNamedElement;
import com.siberika.idea.pascal.lang.stub.PascalSymbolIndex;
import org.jetbrains.annotations.NotNull;

/**
 * Date: 3/14/13
 * Author: George Bakhtadze
 */
public class PascalChooseByNameContributor implements ChooseByNameContributor {
    @NotNull
    @Override
    public String[] getNames(Project project, boolean includeNonProjectItems) {
        CommonProcessors.CollectProcessor<String> processor = new CommonProcessors.CollectProcessor<>();
        StubIndex.getInstance().processAllKeys(PascalSymbolIndex.KEY, processor,
                PascalClassByNameContributor.getScope(project, includeNonProjectItems), null);
        return processor.getResults().toArray(new String[0]);
    }

    @NotNull
    @Override
    public NavigationItem[] getItemsByName(String name, String pattern, Project project, boolean includeNonProjectItems) {
        CommonProcessors.CollectProcessor<PascalNamedElement> processor = new CommonProcessors.CollectProcessor<>(new SmartHashSet<>());
        processByName(PascalSymbolIndex.KEY, pattern, project, includeNonProjectItems, processor);
        return processor.getResults().toArray(new NavigationItem[0]);
    }

    public static void processByName(StubIndexKey<String, PascalNamedElement> indexKey, String pattern, Project project, boolean includeNonProjectItems, Processor<PascalNamedElement> processor) {
        MinusculeMatcher matcher = NameUtil.buildMatcher(pattern).build();

        final GlobalSearchScope scope = PascalClassByNameContributor.getScope(project, includeNonProjectItems);
        // Collect matching keys first before processElements(), else we get deadlocks on 263+
        final List<String> matchedKeys = new ArrayList<>();
        StubIndex.getInstance().processAllKeys(indexKey, key -> {
            if (matcher.matches(key)) {
                matchedKeys.add(key);
            }
            return true;
        }, scope, null);
        for (String key : matchedKeys) {
            StubIndex.getInstance().processElements(indexKey, key, project, scope, PascalNamedElement.class, processor);
        }
    }

}
