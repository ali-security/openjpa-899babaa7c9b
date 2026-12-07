/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.openjpa.integration.validation;

import java.util.HashMap;
import java.util.Map;

import junit.framework.TestCase;

import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.beanutils.PropertyUtils;

/**
 * Verifies that the commons-beanutils bundled with Apache BVal in the
 * openjpa-all aggregate jar does not expose the <code>class</code> property,
 * so that bean population driven by untrusted property names cannot reach
 * and manipulate the ClassLoader.
 *
 * @see <a href="https://nvd.nist.gov/vuln/detail/CVE-2014-0114">CVE-2014-0114</a>
 */
public class TestBeanUtilsClassProperty extends TestCase {

    public void testClassPropertyIsNotExposed() throws Exception {
        SimpleBean bean = new SimpleBean();
        assertFalse(PropertyUtils.isReadable(bean, "class"));
        assertFalse(BeanUtils.describe(bean).containsKey("class"));
        try {
            PropertyUtils.getProperty(bean, "class");
            fail("The class property must not be accessible");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }

    public void testClassLoaderIsNotReachableThroughNestedProperty()
        throws Exception {
        SimpleBean bean = new SimpleBean();
        try {
            PropertyUtils.getNestedProperty(bean, "class.classLoader");
            fail("The ClassLoader must not be reachable through class.classLoader");
        } catch (NoSuchMethodException expected) {
            // expected
        }
        try {
            BeanUtils.getProperty(bean, "class.classLoader");
            fail("The ClassLoader must not be reachable through class.classLoader");
        } catch (NoSuchMethodException expected) {
            // expected
        }
    }

    public void testPopulateCannotManipulateClassLoader() throws Exception {
        SimpleBean bean = new SimpleBean();
        ClassLoader loader = SimpleBean.class.getClassLoader();
        boolean before = SimpleBean.class.desiredAssertionStatus();
        Map<String, Object> params = new HashMap<String, Object>();
        params.put("name", "openjpa");
        params.put("class.classLoader.defaultAssertionStatus",
            String.valueOf(!before));
        try {
            BeanUtils.populate(bean, params);
            assertEquals("openjpa", bean.getName());
            assertEquals("ClassLoader state was changed through class.classLoader",
                before, SimpleBean.class.desiredAssertionStatus());
        } finally {
            if (SimpleBean.class.desiredAssertionStatus() != before) {
                loader.setDefaultAssertionStatus(before);
            }
        }
    }

    public static class SimpleBean {
        private String name;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }
}
