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
package org.apache.commons.dbcp;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.util.Properties;

import junit.framework.TestCase;

import org.apache.commons.pool.ObjectPool;

/**
 * sonatype-2020-1349: the toString() of the bundled commons-dbcp
 * {@link DelegatingConnection} and {@link DriverConnectionFactory} must not
 * disclose the database user name or password.
 */
public class TestDbcpToStringCredentials extends TestCase {

    private static final String URL = "jdbc:sealtest:database";
    private static final String USER = "secretUserName";
    private static final String PASSWORD = "secretPassword";
    private static final String DRIVER_NAME = "SealTestDriver";

    public TestDbcpToStringCredentials(String testName) {
        super(testName);
    }

    public void testDriverConnectionFactoryToString() {
        final Properties props = new Properties();
        props.setProperty("user", USER);
        props.setProperty("password", PASSWORD);
        props.setProperty("create", "true");
        final DriverConnectionFactory factory = new DriverConnectionFactory(null, URL, props);
        final String s = factory.toString();
        assertFalse(s, s.contains(USER));
        assertFalse(s, s.contains(PASSWORD));
        assertTrue(s, s.contains(URL));
        assertTrue(s, s.contains("create=true"));
        // the properties used to connect are left untouched
        assertEquals(USER, props.getProperty("user"));
        assertEquals(PASSWORD, props.getProperty("password"));
        assertEquals(USER, factory._props.getProperty("user"));
        assertEquals(PASSWORD, factory._props.getProperty("password"));
    }

    public void testDriverConnectionFactoryToStringNullProperties() {
        final DriverConnectionFactory factory = new DriverConnectionFactory(null, URL, null);
        final String s = factory.toString();
        assertTrue(s, s.endsWith(";" + URL + ";null]"));
    }

    public void testDelegatingConnectionToString() {
        final DelegatingConnection conn = new DelegatingConnection(newConnection());
        final String s = conn.toString();
        assertFalse(s, s.contains(USER));
        assertTrue(s, s.contains(URL));
        assertTrue(s, s.contains(DRIVER_NAME));
    }

    public void testPoolableConnectionToString() {
        // PoolableConnection (from the commons-dbcp jar) inherits toString()
        // from DelegatingConnection and reports the innermost delegate.
        final DelegatingConnection conn = new DelegatingConnection(
            new PoolableConnection(newConnection(), (ObjectPool) null));
        final String s = conn.toString();
        assertFalse(s, s.contains(USER));
        assertTrue(s, s.contains(URL));
        assertTrue(s, s.contains(DRIVER_NAME));
    }

    private static Connection newConnection() {
        final DatabaseMetaData meta = (DatabaseMetaData) newProxy(DatabaseMetaData.class,
            new InvocationHandler() {
                public Object invoke(Object proxy, Method method, Object[] args) {
                    final String name = method.getName();
                    if ("getURL".equals(name)) {
                        return URL;
                    }
                    if ("getUserName".equals(name)) {
                        return USER;
                    }
                    if ("getDriverName".equals(name)) {
                        return DRIVER_NAME;
                    }
                    return handleObjectMethod(proxy, method, args);
                }
            });
        return (Connection) newProxy(Connection.class, new InvocationHandler() {
            public Object invoke(Object proxy, Method method, Object[] args) {
                final String name = method.getName();
                if ("isClosed".equals(name)) {
                    return Boolean.FALSE;
                }
                if ("getMetaData".equals(name)) {
                    return meta;
                }
                return handleObjectMethod(proxy, method, args);
            }
        });
    }

    private static Object newProxy(Class<?> type, InvocationHandler handler) {
        return Proxy.newProxyInstance(TestDbcpToStringCredentials.class.getClassLoader(),
            new Class<?>[] { type }, handler);
    }

    private static Object handleObjectMethod(Object proxy, Method method, Object[] args) {
        final String name = method.getName();
        if ("equals".equals(name)) {
            return Boolean.valueOf(proxy == args[0]);
        }
        if ("hashCode".equals(name)) {
            return Integer.valueOf(System.identityHashCode(proxy));
        }
        if ("toString".equals(name)) {
            return "proxy " + method.getDeclaringClass().getName();
        }
        throw new UnsupportedOperationException(method.toString());
    }
}
