/* GROOVE: GRaphs for Object Oriented VErification
 * Copyright 2003--2026 University of Twente
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific
 * language governing permissions and limitations under the License.
 *
 * $Id$
 */
package nl.utwente.groove.match;

import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.jdt.annotation.NonNullByDefault;
import org.eclipse.jdt.annotation.Nullable;

import nl.utwente.groove.grammar.Rule;
import nl.utwente.groove.grammar.host.AnchorValue;
import nl.utwente.groove.grammar.rule.Anchor;
import nl.utwente.groove.grammar.rule.RuleToHostMap;
import nl.utwente.groove.util.AIGenerated;

/**
 * Guide for the search for a match of which the outcome is known in part:
 * the <i>records</i> of the match that is looked for, being for every instance
 * of a subrule the images of the anchor of that subrule.
 * This is what a composite rule event knows of the proof it was created from
 * (gh #911). A search with a guide leaves out the matches of a sub-level
 * that the records exclude, so it finds a subset of the matches that the
 * search without a guide finds; and since the records need not determine
 * the match, the matches it does find still have to be tested.
 * <p>
 * The records of a subrule are flat: they do not say which instance of the
 * level above they belong to, except through the anchor images that the two
 * levels share.
 * @author Arend Rensink
 * @version $Revision$
 */
@AIGenerated("Claude Fable 5.2, 2026-12")
@NonNullByDefault
public final class MatchGuide {
    /**
     * Adds a record for a given rule.
     * @param rule the rule of which the record is an instance
     * @param images the images of the anchor of the rule, in the order of
     * that anchor; the array is not copied and should not be changed afterwards
     */
    public void addRecord(Rule rule, AnchorValue[] images) {
        assert images.length == rule.getAnchor().size();
        var records = this.recordMap.get(rule);
        if (records == null) {
            this.recordMap.put(rule, records = new LinkedHashSet<>());
        }
        records.add(Arrays.asList(images));
    }

    /**
     * Returns the records of a given rule, without duplicates and in the order
     * in which they were added.
     * @return the records, each of them the list of images of the anchor of
     * the rule, in the order of that anchor
     */
    public Collection<List<AnchorValue>> getRecords(Rule rule) {
        var result = this.recordMap.get(rule);
        return result == null
            ? Collections.emptySet()
            : result;
    }

    /**
     * Tests if there is a record for a given match of a rule.
     * @param rule the rule of which the record should be an instance
     * @param patternMap a match of the pattern of the rule
     * @return {@code true} if there is a record of {@code rule} that consists
     * of the images of the anchor of the rule under {@code patternMap}
     */
    public boolean hasRecord(Rule rule, RuleToHostMap patternMap) {
        var records = this.recordMap.get(rule);
        if (records == null) {
            return false;
        }
        Anchor anchor = rule.getAnchor();
        AnchorValue[] images = new AnchorValue[anchor.size()];
        for (int i = 0; i < images.length; i++) {
            images[i] = patternMap.get(anchor.get(i));
        }
        return records.contains(Arrays.asList(images));
    }

    /** Mapping from rules to their records. The sets are insertion-ordered,
     * so that the order of a guided search does not depend on hash codes. */
    private final Map<Rule,@Nullable Set<List<AnchorValue>>> recordMap = new HashMap<>();
}
