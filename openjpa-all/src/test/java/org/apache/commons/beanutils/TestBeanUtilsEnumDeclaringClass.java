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
package org.apache.commons.beanutils;

import java.beans.PropertyDescriptor;

import junit.framework.TestCase;

/**
 * ClassLoader exposure via an enum's {@code declaringClass} property.
 * <p>
 * Java {@code enum} types expose a {@code declaringClass} property through
 * {@code Enum.getDeclaringClass()}, which returns a {@code Class} object.
 * Chaining it with further nested access (e.g.
 * {@code someEnum.declaringClass.classLoader}) reaches the ClassLoader in the
 * same way as the historic {@code class} property (CVE-2014-0114). The fix
 * suppresses the {@code declaringClass} descriptor in
 * {@code PropertyUtilsBean.getPropertyDescriptors()}.
 * </p>
 *
 * @see <a href="https://www.cve.org/CVERecord?id=CVE-2025-48734">CVE-2025-48734</a>
 */
public class TestBeanUtilsEnumDeclaringClass extends TestCase {

    /** A real Java enum, which inherits {@code getDeclaringClass()}. */
    public static enum TestEnum {
        A, B
    }

    /** A bean that exposes a TestEnum property. */
    public static class Fixture {
        private TestEnum value = TestEnum.A;

        public TestEnum getValue() {
            return value;
        }

        public void setValue(TestEnum value) {
            this.value = value;
        }
    }

    public void testDeclaringClassDescriptorFiltered() {
        PropertyDescriptor[] descriptors =
            new PropertyUtilsBean().getPropertyDescriptors(TestEnum.class);
        for (int i = 0; i < descriptors.length; i++) {
            assertFalse("declaringClass must not be exposed",
                "declaringClass".equals(descriptors[i].getName()));
            assertFalse("class must not be exposed",
                "class".equals(descriptors[i].getName()));
        }
    }

    public void testDeclaringClassSuppressedByDefault() throws Exception {
        PropertyUtilsBean pub = new PropertyUtilsBean();
        try {
            pub.getSimpleProperty(TestEnum.A, "declaringClass");
            fail("Access to 'declaringClass' should have been blocked by default");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testNestedDeclaringClassClassLoaderSuppressedByDefault()
        throws Exception {
        BeanUtilsBean bub = new BeanUtilsBean();
        try {
            bub.getProperty(new Fixture(), "value.declaringClass.classLoader");
            fail("Nested access via 'declaringClass.classLoader' should have been blocked");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testDeclaringClassSuppressedViaBeanUtils() throws Exception {
        BeanUtilsBean bub = new BeanUtilsBean();
        try {
            bub.getProperty(new Fixture(), "value.declaringClass");
            fail("Access to 'declaringClass' should have been blocked by default");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testNestedDeclaringClassViaPropertyUtilsSuppressed()
        throws Exception {
        PropertyUtilsBean pub = new PropertyUtilsBean();
        try {
            pub.getNestedProperty(new Fixture(), "value.declaringClass.classLoader");
            fail("Nested access via 'declaringClass.classLoader' should have been blocked");
        } catch (NoSuchMethodException ex) {
            // expected
        }
    }

    public void testOrdinaryEnumPropertyStillReadable() throws Exception {
        assertEquals(TestEnum.A,
            new PropertyUtilsBean().getSimpleProperty(new Fixture(), "value"));
    }
}
