/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.devtools.model.internal.productcmpt;

import static org.faktorips.testsupport.IpsMatchers.hasMessageCode;
import static org.faktorips.testsupport.IpsMatchers.lacksMessageCode;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.commons.lang3.StringUtils;
import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.faktorips.datatype.Datatype;
import org.faktorips.devtools.model.IValidationMsgCodesForInvalidValues;
import org.faktorips.devtools.model.internal.IpsModel;
import org.faktorips.devtools.model.internal.ipsobject.IpsSrcFileContent;
import org.faktorips.devtools.model.internal.value.StringValue;
import org.faktorips.devtools.model.ipsobject.ILabel;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.productcmpt.DelegatingValueHolder;
import org.faktorips.devtools.model.productcmpt.IAttributeValue;
import org.faktorips.devtools.model.productcmpt.IProductCmpt;
import org.faktorips.devtools.model.productcmpt.IProductCmptGeneration;
import org.faktorips.devtools.model.productcmpt.IPropertyValue;
import org.faktorips.devtools.model.productcmpt.ISingleValueHolder;
import org.faktorips.devtools.model.productcmpt.IValueHolder;
import org.faktorips.devtools.model.productcmpt.template.ITemplatedValue;
import org.faktorips.devtools.model.productcmpt.template.TemplateValueStatus;
import org.faktorips.devtools.model.productcmpttype.IProductCmptType;
import org.faktorips.devtools.model.productcmpttype.IProductCmptTypeAttribute;
import org.faktorips.devtools.model.valueset.IRangeValueSet;
import org.faktorips.devtools.model.valueset.ValueSetType;
import org.faktorips.runtime.Message;
import org.faktorips.runtime.MessageList;
import org.faktorips.runtime.Severity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

public class AttributeValueTest extends AbstractIpsPluginTest {

    private static final String ATTRIBUTE_NAME = "attributeName";
    private static final String TEMPLATE_NAME = "Template";
    private IIpsProject ipsProject;
    private IProductCmptType productCmptType;
    private IProductCmptTypeAttribute attribute;
    private IProductCmptTypeAttribute templatedAttribute;
    private IProductCmpt productCmpt;
    private IProductCmptGeneration generation;

    private IAttributeValue attributeValue;

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
        ipsProject = newIpsProject();
        productCmptType = newProductCmptType(ipsProject, "Product");
        attribute = productCmptType.newProductCmptTypeAttribute();
        attribute.setName("minimumPremium");
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        templatedAttribute = productCmptType.newProductCmptTypeAttribute();
        templatedAttribute.setName(ATTRIBUTE_NAME);
        productCmpt = newProductCmpt(productCmptType, "ProductA");
        generation = productCmpt.getProductCmptGeneration(0);
        attributeValue = generation.newAttributeValue(attribute);
    }

    /**
     * FIPS-16012: After a save the cached content can have its modification stamp invalidated
     * (IpsModel#releaseInCache, e.g. after a refresh of the project). Changing the value must not
     * trigger a reload from disk before the content is marked as modified, as that would silently
     * discard the change.
     */
    @Test
    public void testSetValue_ContentStampInvalidatedWhileNotDirty_KeepsValue() {
        ISingleValueHolder valueHolder = (ISingleValueHolder)attributeValue.getValueHolder();
        valueHolder.setValue(new StringValue("1"));
        productCmpt.getIpsSrcFile().save(null);
        IpsModel ipsModel = (IpsModel)productCmpt.getIpsModel();
        IpsSrcFileContent content = ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());
        // IpsModel#INVALID_MOD_STAMP
        content.setModificationStamp(-42);

        valueHolder.setValue(new StringValue("2"));

        assertThat(valueHolder.getValue().getContentAsString(), is("2"));
        assertThat(content.isModified(), is(true));
        assertThat(content.getModificationStamp(), is(-42L));
    }

    @Test
    public void testSetValue_ContentStampInvalidatedWhileNotDirty_ValueSurvivesLookup() {
        ISingleValueHolder valueHolder = (ISingleValueHolder)attributeValue.getValueHolder();
        valueHolder.setValue(new StringValue("1"));
        productCmpt.getIpsSrcFile().save(null);
        IpsModel ipsModel = (IpsModel)productCmpt.getIpsModel();
        ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile()).setModificationStamp(-42);

        valueHolder.setValue(new StringValue("2"));

        IProductCmpt lookedUp = (IProductCmpt)productCmpt.getIpsSrcFile().getIpsObject();
        IAttributeValue lookedUpValue = lookedUp.getProductCmptGeneration(0).getAttributeValue(attribute.getName());
        assertThat(((ISingleValueHolder)lookedUpValue.getValueHolder()).getValue().getContentAsString(), is("2"));
    }

    @Test
    public void testValidate_UnknownAttribute() {
        MessageList ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_UNKNWON_ATTRIBUTE));

        attributeValue.setAttribute("AnotherAttribute");
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, hasMessageCode(IAttributeValue.MSGCODE_UNKNWON_ATTRIBUTE));

        IProductCmptType supertype = newProductCmptType(ipsProject, "SuperProduct");
        productCmptType.setSupertype(supertype.getQualifiedName());

        supertype.newProductCmptTypeAttribute().setName("AnotherAttribute");
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_UNKNWON_ATTRIBUTE));
    }

    @Test
    public void testValidate_ValueNotParsable() {
        MessageList ml = attributeValue.validate(ipsProject);
        assertNull(ml
                .getMessageByCode(IValidationMsgCodesForInvalidValues.MSGCODE_VALUE_IS_NOT_INSTANCE_OF_VALUEDATATYPE));

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "abc"));
        ml = attributeValue.validate(ipsProject);
        assertNotNull(ml
                .getMessageByCode(IValidationMsgCodesForInvalidValues.MSGCODE_VALUE_IS_NOT_INSTANCE_OF_VALUEDATATYPE));
    }

    @Test
    public void testValidate_ValueNotInSet() {
        MessageList ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_UNKNWON_ATTRIBUTE));

        attribute.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet range = (IRangeValueSet)attribute.getValueSet();
        range.setLowerBound("0");
        range.setUpperBound("100");

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "0"));
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_VALUE_NOT_IN_SET));

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "100"));
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_VALUE_NOT_IN_SET));

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "42"));
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IAttributeValue.MSGCODE_VALUE_NOT_IN_SET));

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "-1"));
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, hasMessageCode(IAttributeValue.MSGCODE_VALUE_NOT_IN_SET));

        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "101"));
        ml = attributeValue.validate(ipsProject);
        assertThat(ml, hasMessageCode(IAttributeValue.MSGCODE_VALUE_NOT_IN_SET));
    }

    @Test
    public void testSetAttribute() {
        super.testPropertyAccessReadWrite(IAttributeValue.class, IAttributeValue.PROPERTY_ATTRIBUTE, attributeValue,
                "premium");
    }

    @Test
    public void testSetValueHolder() {
        super.testPropertyAccessReadWrite(IAttributeValue.class, IAttributeValue.PROPERTY_VALUE_HOLDER, attributeValue,
                new SingleValueHolder(attributeValue, "newValue"));
    }

    @Test
    public void testInitFromXml() {
        attributeValue.setAttribute("rate");
        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "23"));
        IValueHolder<?> valueHolder = attributeValue.getValueHolder();
        Element el = getTestDocument().getDocumentElement();
        attributeValue.initFromXml(el);
        assertEquals("rate", attributeValue.getAttribute());
        assertEquals("42", attributeValue.getPropertyValue());
        assertSame(valueHolder, attributeValue.getValueHolder());
        assertEquals(TemplateValueStatus.DEFINED, attributeValue.getTemplateValueStatus());
    }

    @Test
    public void testInitFromXml_ReusesExistingValueHolder() {
        Element el = getTestDocument().getDocumentElement();
        attributeValue.initFromXml(el);
        assertEquals("rate", attributeValue.getAttribute());
        assertEquals("42", attributeValue.getPropertyValue());
        assertEquals(TemplateValueStatus.DEFINED, attributeValue.getTemplateValueStatus());
    }

    @Test
    public void testInitFromXml_TemplateValueStatusIsRead() {
        createTemplate();
        attributeValue.setAttribute("minimumPremium");
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);
        Element el = attributeValue.toXml(newDocument());

        AttributeValue fromXml = new AttributeValue(generation, "id");
        fromXml.initFromXml(el);
        assertThat(fromXml.getAttribute(), is("minimumPremium"));
        assertThat(fromXml.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));
    }

    @Test
    public void testToXml() {
        Document doc = newDocument();
        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "42"));
        attributeValue.setAttribute("rate");
        attributeValue.setTemplateValueStatus(TemplateValueStatus.DEFINED);
        Element el = attributeValue.toXml(doc);

        IAttributeValue copy = generation.newAttributeValue();
        copy.initFromXml(el);
        assertEquals("rate", copy.getAttribute());
        assertEquals("42", copy.getPropertyValue());
        assertEquals(TemplateValueStatus.DEFINED, copy.getTemplateValueStatus());
    }

    @Test
    public void testToXml_PersistTemplateValueForInheritedAttribute() {
        // Set some value in attributeValue, but set its status to inherited so that getValueHolder
        // returns the value from the template
        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, "definedValue"));
        attributeValue.setAttribute("attribute");
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        // Set up the template
        IProductCmpt template = newProductTemplate(productCmptType, "Template");
        IProductCmptGeneration templateGeneration = template.getProductCmptGeneration(0);
        IAttributeValue templateAttrValue = templateGeneration.newAttributeValue(attribute);
        templateAttrValue.setValueHolder(new SingleValueHolder(templateAttrValue, "inheritedValue"));
        templateAttrValue.setAttribute("attribute");
        productCmpt.setTemplate(template.getQualifiedName());

        Document doc = newDocument();
        Element el = attributeValue.toXml(doc);

        // Make sure that the inherited value is persisted correctly
        String templateValueStatus = el.getAttribute(IPropertyValue.PROPERTY_TEMPLATE_VALUE_STATUS);
        assertThat(templateValueStatus, is("inherited"));

        Node valueElement = el.getElementsByTagName("Value").item(0);
        assertThat(valueElement.getTextContent(), is("inheritedValue"));
    }

    @Test
    public void testGetCaption() {
        ILabel label = attribute.getLabel(Locale.US);
        label.setValue("TheCaption");
        assertEquals("TheCaption", attributeValue.getCaption(Locale.US));
    }

    @Test
    public void testGetCaptionNotExistent() {
        assertNull(attributeValue.getCaption(Locale.TAIWAN));
    }

    @Test
    public void testGetCaptionNullPointer() {
        assertThrows(NullPointerException.class, () -> {
            attributeValue.getCaption(null);
        });
    }

    @Test
    public void testGetLastResortCaption() {
        assertEquals(StringUtils.capitalize(attributeValue.getAttribute()), attributeValue.getLastResortCaption());
    }

    @Test
    public void testValueHolder_isNull() throws Exception {
        assertNull(attributeValue.getPropertyValue());
        assertNotNull(attributeValue.getValueHolder().getValue());
        assertTrue(attributeValue.getValueHolder().isNullValue());

        attributeValue.setValueHolder(null);

        assertNull(attributeValue.getPropertyValue());
        assertNull(attributeValue.getValueHolder());
    }

    @Test
    public void testGetPropertyValue() throws Exception {
        assertNull(attributeValue.getPropertyValue());

        ((SingleValueHolder)attributeValue.getValueHolder()).setValue(new StringValue("abc"));

        assertEquals("abc", attributeValue.getPropertyValue());
    }

    @Test
    public void testValidate() {
        attribute.setMultiValueAttribute(true);
        attribute.setDatatype("String");
        MultiValueHolder multiValueHolder = new MultiValueHolder(attributeValue);
        attributeValue.setValueHolder(multiValueHolder);

        List<ISingleValueHolder> values = new ArrayList<>();
        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "A");
        values.add(valueHolder);
        values.add(new SingleValueHolder(attributeValue, "B"));
        values.add(new SingleValueHolder(attributeValue, "A"));
        values.add(new SingleValueHolder(attributeValue, "C"));
        multiValueHolder.setValue(values);

        MessageList messageList = attributeValue.validate(ipsProject).getMessagesBySeverity(Severity.ERROR);
        assertEquals(2, messageList.getNoOfMessages(Message.ERROR));
        assertEquals(valueHolder, messageList.getMessage(0).getInvalidObjectProperties().get(0).getObject());
        assertEquals(multiValueHolder.getParent(),
                messageList.getMessage(1).getInvalidObjectProperties().get(0).getObject());
        assertEquals(multiValueHolder, messageList.getMessage(1).getInvalidObjectProperties().get(1).getObject());
    }

    @Test
    public void testValidate_hiddenAttribute() {
        attribute.setMultiValueAttribute(true);
        attribute.setDatatype("String");
        attribute.setVisible(false);
        MultiValueHolder multiValueHolder = new MultiValueHolder(attributeValue);
        attributeValue.setValueHolder(multiValueHolder);
        List<ISingleValueHolder> values = new ArrayList<>();
        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "A");
        values.add(valueHolder);
        multiValueHolder.setValue(values);

        MessageList messageList = attributeValue.validate(ipsProject);

        assertEquals(1, messageList.size());
        assertEquals(IAttributeValue.MSGCODE_HIDDEN_ATTRIBUTE, messageList.getMessage(0).getCode());
    }

    @Test
    public void testSetTemplateStatus() {
        createTemplate();
        attributeValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);

        assertThat(attributeValue.getTemplateValueStatus(), is(TemplateValueStatus.UNDEFINED));
    }

    @Test
    public void testGetTemplateStatus_defaultValue() {
        assertThat(attributeValue.getTemplateValueStatus(), is(TemplateValueStatus.DEFINED));
    }

    @Test
    public void testValidate_TemplateStatus_excludedNotAllowedForProductCmpt() {
        createTemplate();
        attributeValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);

        assertThat(attributeValue.validate(ipsProject),
                hasMessageCode(ITemplatedValue.MSGCODE_INVALID_TEMPLATE_VALUE_STATUS));
    }

    @Test
    public void testValidate_TemplateStatus_inheritedOnlyIfInheritablePropertyExists() {
        ProductCmpt template = newProductTemplate(productCmptType, "Template");
        IProductCmptGeneration templateGen = template.getProductCmptGeneration(0);
        IAttributeValue templateAV = templateGen.newAttributeValue(attribute);
        templateAV.setTemplateValueStatus(TemplateValueStatus.DEFINED);

        productCmpt.setTemplate(template.getQualifiedName());
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat(attributeValue.validate(ipsProject),
                lacksMessageCode(ITemplatedValue.MSGCODE_INVALID_TEMPLATE_VALUE_STATUS));

        productCmpt.setTemplate("invalid template");
        // INHERITED status is not read if there is no template, so there is no such validation
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);
        assertThat(attributeValue.validate(ipsProject),
                lacksMessageCode(ITemplatedValue.MSGCODE_INVALID_TEMPLATE_VALUE_STATUS));
    }

    @Test
    public void testValidate_TemplateStatus_undefinedInProduct() {
        ProductCmpt template = newProductTemplate(productCmptType, "Template");
        IProductCmptGeneration templateGen = template.getProductCmptGeneration(0);
        IAttributeValue templateAV = templateGen.newAttributeValue(attribute);
        templateAV.setTemplateValueStatus(TemplateValueStatus.DEFINED);

        productCmpt.setTemplate(template.getQualifiedName());
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat(attributeValue.validate(ipsProject),
                lacksMessageCode(ITemplatedValue.MSGCODE_INVALID_TEMPLATE_VALUE_STATUS));

        attributeValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);
        assertThat(attributeValue.validate(ipsProject),
                hasMessageCode(ITemplatedValue.MSGCODE_INVALID_TEMPLATE_VALUE_STATUS));
    }

    @Test
    public void testGetValueHolder_NullTemplateStatus() {
        attributeValue.setTemplateValueStatus(null);
        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "0");
        attributeValue.setValueHolder(valueHolder);

        assertThat((SingleValueHolder)attributeValue.getValueHolder(), is(valueHolder));
    }

    @Test
    public void testGetValueHolder_DefinedValue() {
        attributeValue.setTemplateValueStatus(TemplateValueStatus.DEFINED);
        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "0");
        attributeValue.setValueHolder(valueHolder);

        assertThat((SingleValueHolder)attributeValue.getValueHolder(), is(valueHolder));
    }

    @Test
    public void testSetTemplateValueStatus_DefinedShouldCopyValueHolder() {
        String templateValue = "template value";
        String definedValue = "defined value";

        // Set up a template with an attribute value for templatedAttribute
        IProductCmpt template = newProductTemplate(productCmptType, TEMPLATE_NAME);
        IProductCmptGeneration templateGeneration = template.getProductCmptGeneration(0);
        IAttributeValue templateAttributeValue = templateGeneration.newAttributeValue(templatedAttribute);
        templateAttributeValue.setTemplateValueStatus(TemplateValueStatus.DEFINED);
        templateAttributeValue.setValueHolder(new SingleValueHolder(templateAttributeValue, templateValue));

        // Add attribute value to productCmpt's generation
        productCmpt.setTemplate(template.getName());
        IAttributeValue attributeValue = generation.newAttributeValue(templatedAttribute);
        attributeValue.setValueHolder(new SingleValueHolder(attributeValue, definedValue));

        // Make attribute value inherit the templates value
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);
        assertThat(attributeValue.getValueHolder().getStringValue(), is(templateValue));

        // Make attribute value of productCmpt's generation DEFINED, the value should be copied
        attributeValue.setTemplateValueStatus(TemplateValueStatus.DEFINED);
        assertThat(attributeValue.getValueHolder().getStringValue(), is(templateValue));

        // Copied value holder has to be writable
        SingleValueHolder copiedValueHolder = (SingleValueHolder)attributeValue.getValueHolder();
        copiedValueHolder.setValue(new StringValue("new defined value"));
        assertThat(attributeValue.getValueHolder().getStringValue(), is("new defined value"));
    }

    @Test
    public void testGetValueHolder_UndefinedSingleValue() {
        attributeValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);
        assertThat(attributeValue.getValueHolder(), is(instanceOf(SingleValueHolder.class)));
    }

    @Test
    public void testGetValueHolder_UndefinedMultiValue() {

        IProductCmptTypeAttribute multiValueAttribute = productCmptType.newProductCmptTypeAttribute();
        multiValueAttribute.setName("multiValue");
        multiValueAttribute.setDatatype(Datatype.STRING.getQualifiedName());
        multiValueAttribute.setMultiValueAttribute(true);

        IAttributeValue multiValueAttrValue = generation.newAttributeValue(multiValueAttribute);

        multiValueAttrValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);

        assertThat(multiValueAttrValue.getValueHolder(), is(instanceOf(MultiValueHolder.class)));
    }

    @Test
    public void testGetValueHolder_InheritedValue() {
        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "0");
        attributeValue.setValueHolder(valueHolder);
        assertThat((SingleValueHolder)attributeValue.getValueHolder(), is(valueHolder));

        IProductCmpt template = newProductTemplate(productCmptType, "Template");
        IProductCmptGeneration templateGeneration = template.getProductCmptGeneration(0);
        IAttributeValue templateAttrValue = templateGeneration.newAttributeValue(attribute);
        SingleValueHolder templateValueHolder = new SingleValueHolder(templateAttrValue, "1");
        templateAttrValue.setValueHolder(templateValueHolder);

        productCmpt.setTemplate(template.getQualifiedName());
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);
        assertThat(attributeValue.getValueHolder(), is(instanceOf(DelegatingValueHolder.class)));
        DelegatingValueHolder<?> delegatingValueHolder = (DelegatingValueHolder<?>)attributeValue.getValueHolder();
        assertThat(delegatingValueHolder.getDelegate(), is(instanceOf(SingleValueHolder.class)));
        assertThat((SingleValueHolder)delegatingValueHolder.getDelegate(), is(templateValueHolder));
    }

    @Test
    public void testGetValue_InheritedValueWhenTemplateIsMissing() {
        productCmpt.setTemplate("No such template");

        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "0");
        attributeValue.setValueHolder(valueHolder);
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat(attributeValue.getValueHolder(), is(instanceOf(SingleValueHolder.class)));
        assertThat((SingleValueHolder)attributeValue.getValueHolder(), is(valueHolder));
    }

    @Test
    public void testGetValue_InheritedValueWhenTemplateDoesNotDefineValue() {
        IProductCmpt template = newProductTemplate(productCmptType, "Template");
        productCmpt.setTemplate(template.getQualifiedName());

        SingleValueHolder valueHolder = new SingleValueHolder(attributeValue, "0");
        attributeValue.setValueHolder(valueHolder);
        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat((SingleValueHolder)attributeValue.getValueHolder(), is(valueHolder));
    }

    @Test
    public void testIsConcreteValue() {
        // make product cmpt part of template hierarchy
        createTemplate();
        attributeValue.setTemplateValueStatus(TemplateValueStatus.DEFINED);
        assertTrue(attributeValue.isConcreteValue());

        attributeValue.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);
        assertFalse(attributeValue.isConcreteValue());

        attributeValue.setTemplateValueStatus(TemplateValueStatus.INHERITED);
        assertFalse(attributeValue.isConcreteValue());
    }

    private ProductCmpt createTemplate() {
        ProductCmpt template = newProductTemplate(productCmptType, "anyTemplate");
        template.fixAllDifferencesToModel(ipsProject);
        productCmpt.setTemplate("anyTemplate");
        return template;
    }

}
