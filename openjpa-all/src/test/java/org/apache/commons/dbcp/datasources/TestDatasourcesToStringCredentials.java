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
package org.apache.commons.dbcp.datasources;

import junit.framework.TestCase;

/**
 * sonatype-2020-1349: the toString() of the bundled commons-dbcp
 * {@link PoolKey} and {@link UserPassKey} must not disclose the database
 * user name or password.
 */
public class TestDatasourcesToStringCredentials extends TestCase {

    private static final String DATA_SOURCE_NAME = "sealTestDataSource";
    private static final String USER = "secretUserName";
    private static final String PASSWORD = "secretPassword";

    public TestDatasourcesToStringCredentials(String testName) {
        super(testName);
    }

    public void testPoolKeyToString() {
        final PoolKey key = new PoolKey(DATA_SOURCE_NAME, USER);
        final String s = key.toString();
        assertFalse(s, s.contains(USER));
        assertTrue(s, s.contains(DATA_SOURCE_NAME));
        // equality is still based on the user name
        assertEquals(new PoolKey(DATA_SOURCE_NAME, USER), key);
        assertFalse(new PoolKey(DATA_SOURCE_NAME, "otherUser").equals(key));
    }

    public void testUserPassKeyToString() {
        final UserPassKey key = new UserPassKey(USER, PASSWORD);
        final String s = key.toString();
        assertFalse(s, s.contains(USER));
        assertFalse(s, s.contains(PASSWORD));
        // the credentials themselves are still held for creating connections
        assertEquals(USER, key.getUsername());
        assertEquals(PASSWORD, key.getPassword());
        assertEquals(new UserPassKey(USER, "otherPassword"), key);
    }
}
