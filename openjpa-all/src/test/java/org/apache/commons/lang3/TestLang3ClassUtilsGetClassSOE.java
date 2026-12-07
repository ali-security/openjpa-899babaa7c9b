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
package org.apache.commons.lang3;

import java.util.Map;

import junit.framework.TestCase;

/**
 * CVE-2025-48924: the bundled commons-lang3 {@link ClassUtils#getClass(String)}
 * must not end in a StackOverflowError from unbounded recursion on very long
 * dotted class names.
 */
public class TestLang3ClassUtilsGetClassSOE extends TestCase {

    private static final int NUM_LEVELS = 9000;

    public TestLang3ClassUtilsGetClassSOE(String testName) {
        super(testName);
    }

    private static String longDottedName() {
        StringBuilder sb = new StringBuilder(NUM_LEVELS * 2 + 1);
        sb.append("a");
        for (int i = 0; i < NUM_LEVELS; i++) {
            sb.append(".a");
        }
        return sb.toString();
    }

    public void testGetClassSOE() {
        try {
            ClassUtils.getClass(longDottedName());
            fail("Expected ClassNotFoundException");
        } catch (ClassNotFoundException ignore) {
            // ignore
        }
    }

    /**
     * Runs the lookup on a thread with a bounded stack so that a recursive
     * implementation overflows regardless of the JVM's default -Xss.
     */
    public void testGetClassSOEOnSmallStack() throws InterruptedException {
        GetClassRunner runner = new GetClassRunner(longDottedName());
        Thread thread = new Thread(null, runner, "ClassUtils.getClass", 512 * 1024);
        thread.start();
        thread.join();
        assertNull("class must not be found", runner.found);
        assertNotNull("expected a ClassNotFoundException", runner.failure);
        if (!(runner.failure instanceof ClassNotFoundException)) {
            AssertionError error = new AssertionError("Expected ClassNotFoundException but got "
                + runner.failure);
            error.initCause(runner.failure);
            throw error;
        }
    }

    public void testGetClassStillResolvesNames() throws ClassNotFoundException {
        assertEquals(Map.Entry.class, ClassUtils.getClass("java.util.Map.Entry"));
        assertEquals(Map.Entry.class, ClassUtils.getClass("java.util.Map$Entry"));
        assertEquals(Map.Entry[].class, ClassUtils.getClass("java.util.Map.Entry[]"));
        assertEquals(String.class, ClassUtils.getClass("java.lang.String"));
        assertEquals(int.class, ClassUtils.getClass("int"));
        assertEquals(int[][].class, ClassUtils.getClass("int[][]"));
        try {
            ClassUtils.getClass("no.such.pkg.Missing");
            fail("Expected ClassNotFoundException");
        } catch (ClassNotFoundException ignore) {
            // ignore
        }
    }

    private static final class GetClassRunner implements Runnable {
        private final String className;
        private volatile Class<?> found;
        private volatile Throwable failure;

        GetClassRunner(String className) {
            this.className = className;
        }

        public void run() {
            try {
                found = ClassUtils.getClass(className);
            } catch (Throwable t) {
                failure = t;
            }
        }
    }
}
