/*
 *  Licensed to the Apache Software Foundation (ASF) under one or more
 *  contributor license agreements.  See the NOTICE file distributed with
 *  this work for additional information regarding copyright ownership.
 *  The ASF licenses this file to You under the Apache License, Version 2.0
 *  (the "License"); you may not use this file except in compliance with
 *  the License.  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.commons.collections.list;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;

import junit.framework.TestCase;

/**
 * COLLECTIONS-701 (sonatype-2024-3350): adding a {@link SetUniqueList} to
 * itself must not end in a StackOverflowError from unbounded hashCode()
 * recursion.
 */
public class TestCollections701 extends TestCase {

    public TestCollections701(String testName) {
        super(testName);
    }

    public void testSetUniqueList() {
        final List source = new ArrayList();
        final List list = SetUniqueList.decorate(source);
        list.add(list);
        assertEquals(1, list.size());
        assertEquals(list, list.get(0));
    }

    public void testCollections701() {
        final SetUniqueList uniqueList = new SetUniqueList(new ArrayList(), new HashSet());
        final Integer obj1 = Integer.valueOf(1);
        final Integer obj2 = Integer.valueOf(2);
        uniqueList.add(obj1);
        uniqueList.add(obj2);
        assertEquals(2, uniqueList.size());
        uniqueList.add(uniqueList);
        assertEquals(3, uniqueList.size());
        final List list = new LinkedList();
        final SetUniqueList decoratedList = SetUniqueList.decorate(list);
        final String s1 = "Apple";
        final String s2 = "Lemon";
        final String s3 = "Orange";
        final String s4 = "Strawberry";
        decoratedList.add(s1);
        decoratedList.add(s2);
        decoratedList.add(s3);
        assertEquals(3, decoratedList.size());
        decoratedList.set(1, s4);
        assertEquals(3, decoratedList.size());
        decoratedList.add(decoratedList);
        assertEquals(4, decoratedList.size());
    }

    public void testAddAtIndexItself() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        uniqueList.add("a");
        uniqueList.add(0, uniqueList);
        assertEquals(2, uniqueList.size());
        assertSame(uniqueList, uniqueList.get(0));
        assertEquals("a", uniqueList.get(1));
    }

    public void testAddAllContainingItself() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        uniqueList.add("a");
        final List toAdd = new ArrayList();
        toAdd.add(uniqueList);
        toAdd.add("b");
        assertTrue(uniqueList.addAll(toAdd));
        assertEquals(3, uniqueList.size());
        assertSame(uniqueList, uniqueList.get(1));
        assertEquals("b", uniqueList.get(2));
    }

    public void testFailedAddAtIndexKeepsSetInSync() {
        final SetUniqueList uniqueList = SetUniqueList.decorate(new ArrayList());
        try {
            uniqueList.add(5, "a");
            fail("Expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException expected) {
            // expected
        }
        assertEquals(0, uniqueList.size());
        assertFalse(uniqueList.contains("a"));
        assertTrue(uniqueList.add("a"));
        assertEquals(1, uniqueList.size());
        assertFalse(uniqueList.add("a"));
        uniqueList.add(0, "a");
        assertEquals(1, uniqueList.size());
    }
}
