/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.mockito.Mockito.mock;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.junit.jupiter.api.Test;

public class HierarchyVisitorTest {

    private final Map<String, String> supertypes = new HashMap<>();

    private final HierarchyVisitor<String> visitor = new HierarchyVisitor<>(mock(IIpsProject.class)) {

        @Override
        protected String findSupertype(String currentType, IIpsProject ipsProject) {
            return supertypes.get(currentType);
        }

        @Override
        protected boolean visit(String currentType) {
            return true;
        }
    };

    @Test
    public void testStart_visitsHierarchyInOrder() {
        supertypes.put("C", "B");
        supertypes.put("B", "A");

        visitor.start("C");

        assertThat(visitor.getVisited(), is(List.of("C", "B", "A")));
        assertThat(visitor.cycleDetected(), is(false));
    }

    @Test
    public void testStart_detectsCycle() {
        supertypes.put("C", "B");
        supertypes.put("B", "A");
        supertypes.put("A", "C");

        visitor.start("C");

        assertThat(visitor.getVisited(), is(List.of("C", "B", "A")));
        assertThat(visitor.cycleDetected(), is(true));
    }

    @Test
    public void testIsAlreadyVisited() {
        supertypes.put("B", "A");

        visitor.start("B");

        assertThat(visitor.isAlreadyVisited("A"), is(true));
        assertThat(visitor.isAlreadyVisited("B"), is(true));
        assertThat(visitor.isAlreadyVisited("X"), is(false));
    }

    @Test
    public void testStart_nullBaseType() {
        visitor.start(null);

        assertThat(visitor.getVisited(), is(empty()));
        assertThat(visitor.isAlreadyVisited("A"), is(false));
    }

    @Test
    public void testGetLastVisitedType() {
        supertypes.put("C", "B");
        supertypes.put("B", "A");

        visitor.start("C");

        assertThat(visitor.getLastVisitedType(), is("A"));
    }

    @Test
    public void testGetLastVisitedType_cycle() {
        supertypes.put("B", "A");
        supertypes.put("A", "B");

        visitor.start("B");

        assertThat(visitor.getLastVisitedType(), is("A"));
    }

    @Test
    public void testGetLastVisitedType_restartResetsValue() {
        supertypes.put("B", "A");
        visitor.start("B");

        visitor.start(null);

        assertThat(visitor.getLastVisitedType(), is(nullValue()));
    }

    @Test
    public void testGetLastVisitedType_visitingStopsEarly() {
        supertypes.put("C", "B");
        supertypes.put("B", "A");
        HierarchyVisitor<String> stoppingVisitor = new HierarchyVisitor<>(mock(IIpsProject.class)) {

            @Override
            protected String findSupertype(String currentType, IIpsProject ipsProject) {
                return supertypes.get(currentType);
            }

            @Override
            protected boolean visit(String currentType) {
                return !"B".equals(currentType);
            }
        };

        stoppingVisitor.start("C");

        assertThat(stoppingVisitor.getVisited(), is(List.of("C", "B")));
        assertThat(stoppingVisitor.getLastVisitedType(), is("B"));
    }

    @Test
    public void testGetLastVisitedType_notStarted() {
        assertThat(visitor.getLastVisitedType(), is(nullValue()));
    }

    @Test
    public void testIsAlreadyVisited_longHierarchy() {
        int depth = 2_000;
        for (int i = 0; i < depth; i++) {
            supertypes.put("T" + i, "T" + (i + 1));
        }

        assertTimeoutPreemptively(Duration.ofSeconds(5), () -> visitor.start("T0"));

        assertThat(visitor.getVisited(), hasSize(depth + 1));
        assertThat(visitor.getLastVisitedType(), is("T" + depth));
        assertThat(visitor.cycleDetected(), is(false));
    }

    @Test
    public void testGetVisited_returnsUnmodifiableCopy() {
        supertypes.put("B", "A");
        visitor.start("B");
        List<String> visited = visitor.getVisited();

        assertThrows(UnsupportedOperationException.class, () -> visited.add("X"));
        assertThat(visitor.isAlreadyVisited("X"), is(false));
        assertThat(visitor.getVisited(), is(List.of("B", "A")));
    }

}
