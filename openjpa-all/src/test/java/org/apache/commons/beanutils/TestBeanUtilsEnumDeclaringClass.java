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
package org.apache.commons.beanutils;

import java.beans.PropertyDescriptor;

import junit.framework.TestCase;

/**
 * CVE-2025-48734: the bundled commons-beanutils must not expose the
 * {@code declaringClass} property of Java {@code enum}s by default, as it
 * gives access to the {@link ClassLoader}.
 */
public class TestBeanUtilsEnumDeclaringClass extends TestCase {

    /**
     * An {@code enum} test fixture.
     */
    public enum TestEnum {
        A, B, C
    }

    public static class Fixture {

        String name = "default";
        TestEnum testEnum = TestEnum.A;

        public String getName() {
            return name;
        }

        public TestEnum getTestEnum() {
            return testEnum;
        }

        public void setName(final String name) {
            this.name = name;
        }

        public void setTestEnum(final TestEnum day) {
            this.testEnum = day;
        }
    }

    public TestBeanUtilsEnumDeclaringClass(String testName) {
        super(testName);
    }

    /**
     * Allow opt-out to make your app less secure but allow access to "declaringClass".
     */
    public void testAllowAccessToClassPropertyFromBeanUtilsBean() throws Exception {
        final BeanUtilsBean bub = new BeanUtilsBean();
        final PropertyUtilsBean propertyUtilsBean = bub.getPropertyUtils();
        propertyUtilsBean.removeBeanIntrospector(SuppressPropertiesBeanIntrospector.SUPPRESS_DECLARING_CLASS);
        final Fixture fixture = new Fixture();
        final String string = bub.getProperty(fixture, "testEnum.declaringClass");
        assertEquals("class " + TestEnum.class.getName(), string);
        final Object teClass = propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass");
        assertTrue("Expected Class instance", teClass instanceof Class);
        assertTrue("Expected TestEnum class", TestEnum.class.equals(teClass));
        final ClassLoader classLoader = ((Class<?>) teClass).getClassLoader();
        assertNotNull(classLoader);
        assertNotNull(bub.getProperty(fixture, "testEnum.declaringClass.classLoader"));
        final Object loader = propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass.classLoader");
        assertTrue("Expected ClassLoader instance", loader instanceof ClassLoader);
    }

    /**
     * Allow opt-out to make your app less secure but allow access to "declaringClass".
     */
    public void testAllowAccessToClassPropertyFromPropertyUtilsBean() throws Exception {
        final PropertyUtilsBean propertyUtilsBean = new PropertyUtilsBean();
        propertyUtilsBean.removeBeanIntrospector(SuppressPropertiesBeanIntrospector.SUPPRESS_DECLARING_CLASS);
        final Fixture fixture = new Fixture();
        final Object cls = propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass");
        assertTrue("Expected Class instance", cls instanceof Class);
        assertTrue("Expected TestEnum class", TestEnum.class.equals(cls));
        final ClassLoader classLoader = ((Class<?>) cls).getClassLoader();
        assertNotNull(classLoader);
        final Object loader = propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass.classLoader");
        assertTrue("Expected ClassLoader instance", loader instanceof ClassLoader);
    }

    /**
     * By default opt-in to security that does not allow access to "declaringClass".
     */
    public void testSuppressClassPropertyByDefaultFromBeanUtilsBean() throws Exception {
        final Fixture fixture = new Fixture();
        final BeanUtilsBean bub = new BeanUtilsBean();
        try {
            bub.getProperty(fixture, "testEnum.declaringClass.classLoader");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }

    /**
     * By default opt-in to security that does not allow access to "declaringClass".
     */
    public void testSuppressClassPropertyByDefaultFromPropertyUtilsBean() throws Exception {
        final Fixture fixture = new Fixture();
        final PropertyUtilsBean propertyUtilsBean = new PropertyUtilsBean();
        try {
            propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass.classLoader");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }

    /**
     * The static {@link BeanUtils} and {@link PropertyUtils} facades, which use
     * the shared default instances, do not allow access to "declaringClass".
     */
    public void testSuppressClassPropertyByDefaultFromStaticFacades() throws Exception {
        final Fixture fixture = new Fixture();
        try {
            BeanUtils.getProperty(fixture, "testEnum.declaringClass.classLoader");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
        try {
            PropertyUtils.getNestedProperty(fixture, "testEnum.declaringClass.classLoader");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
        try {
            PropertyUtils.getProperty(TestEnum.B, "declaringClass");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }

    /**
     * The "declaringClass" property is not reported for an {@code enum} by default,
     * while the other bean properties remain accessible.
     */
    public void testDeclaringClassDescriptorSuppressedByDefault() throws Exception {
        final PropertyUtilsBean propertyUtilsBean = new PropertyUtilsBean();
        assertNull(propertyUtilsBean.getPropertyDescriptor(TestEnum.C, "declaringClass"));
        final PropertyDescriptor[] descriptors = propertyUtilsBean.getPropertyDescriptors(TestEnum.class);
        for (int i = 0; i < descriptors.length; i++) {
            assertFalse("declaringClass".equals(descriptors[i].getName()));
            assertFalse("class".equals(descriptors[i].getName()));
        }
        final Fixture fixture = new Fixture();
        assertSame(TestEnum.A, propertyUtilsBean.getNestedProperty(fixture, "testEnum"));
        assertEquals("default", propertyUtilsBean.getNestedProperty(fixture, "name"));
    }

    /**
     * Resetting the introspectors restores the suppression of "declaringClass".
     */
    public void testResetBeanIntrospectorsRestoresSuppression() throws Exception {
        final PropertyUtilsBean propertyUtilsBean = new PropertyUtilsBean();
        propertyUtilsBean.removeBeanIntrospector(SuppressPropertiesBeanIntrospector.SUPPRESS_DECLARING_CLASS);
        propertyUtilsBean.resetBeanIntrospectors();
        final Fixture fixture = new Fixture();
        try {
            propertyUtilsBean.getNestedProperty(fixture, "testEnum.declaringClass.classLoader");
            fail("Expected NoSuchMethodException");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }
}
