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

import static org.faktorips.abstracttest.matcher.ValueSetMatchers.contains;
import static org.faktorips.abstracttest.matcher.ValueSetMatchers.empty;
import static org.faktorips.testsupport.IpsMatchers.hasMessageCode;
import static org.faktorips.testsupport.IpsMatchers.hasSeverity;
import static org.faktorips.testsupport.IpsMatchers.isEmpty;
import static org.faktorips.testsupport.IpsMatchers.lacksMessageCode;
import static org.hamcrest.CoreMatchers.instanceOf;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.hamcrest.CoreMatchers.nullValue;
import static org.hamcrest.CoreMatchers.sameInstance;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathException;
import javax.xml.xpath.XPathFactory;

import org.eclipse.osgi.util.NLS;
import org.faktorips.abstracttest.AbstractIpsPluginTest;
import org.faktorips.abstracttest.TestEnumType;
import org.faktorips.abstracttest.TestIpsModelExtensions;
import org.faktorips.abstracttest.builder.TestIpsArtefactBuilderSet;
import org.faktorips.datatype.Datatype;
import org.faktorips.datatype.ValueDatatype;
import org.faktorips.devtools.abstraction.Abstractions;
import org.faktorips.devtools.model.internal.IpsModel;
import org.faktorips.devtools.model.internal.ValueSetNullIncompatibleValidator;
import org.faktorips.devtools.model.internal.ipsobject.IpsSrcFileContent;
import org.faktorips.devtools.model.internal.valueset.DelegatingValueSet;
import org.faktorips.devtools.model.internal.valueset.RangeValueSet;
import org.faktorips.devtools.model.internal.valueset.UnrestrictedValueSet;
import org.faktorips.devtools.model.ipsproject.IIpsProject;
import org.faktorips.devtools.model.ipsproject.IIpsProjectProperties;
import org.faktorips.devtools.model.pctype.AttributeType;
import org.faktorips.devtools.model.pctype.IPolicyCmptType;
import org.faktorips.devtools.model.pctype.IPolicyCmptTypeAttribute;
import org.faktorips.devtools.model.productcmpt.IConfigElement;
import org.faktorips.devtools.model.productcmpt.IConfiguredDefault;
import org.faktorips.devtools.model.productcmpt.IConfiguredValueSet;
import org.faktorips.devtools.model.productcmpt.IProductCmpt;
import org.faktorips.devtools.model.productcmpt.IProductCmptGeneration;
import org.faktorips.devtools.model.productcmpt.template.TemplateValueStatus;
import org.faktorips.devtools.model.productcmpttype.IProductCmptType;
import org.faktorips.devtools.model.valueset.IEnumValueSet;
import org.faktorips.devtools.model.valueset.IRangeValueSet;
import org.faktorips.devtools.model.valueset.IStringLengthValueSet;
import org.faktorips.devtools.model.valueset.IValueSet;
import org.faktorips.devtools.model.valueset.ValueSetType;
import org.faktorips.runtime.MessageList;
import org.faktorips.runtime.Severity;
import org.junit.Before;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class ConfiguredValueSetTest extends AbstractIpsPluginTest {

    private IIpsProject ipsProject;
    private IPolicyCmptType policyCmptType;
    private IPolicyCmptTypeAttribute attribute;
    private IProductCmptType productCmptType;
    private IProductCmpt productCmpt;
    private IProductCmptGeneration generation;
    private IConfiguredValueSet configuredValueSet;

    @Override
    @Before
    public void setUp() throws Exception {
        super.setUp();
        ipsProject = newIpsProject();
        policyCmptType = newPolicyAndProductCmptType(ipsProject, "TestPolicy", "TestProduct");
        attribute = policyCmptType.newPolicyCmptTypeAttribute();
        attribute.setName("attribute");
        productCmptType = policyCmptType.findProductCmptType(ipsProject);
        productCmpt = newProductCmpt(productCmptType, "TestProduct");
        generation = productCmpt.getProductCmptGeneration(0);
        configuredValueSet = generation.newPropertyValue(attribute, IConfiguredValueSet.class);
        productCmpt.getIpsSrcFile().save(null);
        newDefinedEnumDatatype(ipsProject, new Class[] { TestEnumType.class });
    }

    @Test
    public void testInitFromXml_ValueSetTypeUnchanged_PreservesInstanceIdentity() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IValueSet valueSetBefore = configuredValueSet.getValueSet();

        // IpsSrcFileContent#save strips all ids, so the reload path from disk must work without
        // them
        Element element = productCmpt.toXml(newDocument());
        org.faktorips.devtools.model.util.XmlUtil.removeIds(element);
        productCmpt.initFromXml(element);

        IConfiguredValueSet configuredValueSetAfter = productCmpt.getProductCmptGeneration(0)
                .getPropertyValue(attribute.getName(), IConfiguredValueSet.class);
        assertThat(configuredValueSetAfter.getValueSet(), is(sameInstance(valueSetBefore)));
        assertThat(valueSetBefore.isDeleted(), is(false));
    }

    /**
     * FIPS-16012: editing a range directly in the text field of the product component editor
     * replaces the value set several times, each time followed by a save (which strips all ids) and
     * a reload. Every one of these edits has to survive.
     */
    @Test
    public void testSetValueSet_RepeatedRangeEditsWithReloadInBetween_KeepLatestValue() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        setRange(configuredValueSet, "0", "100");
        saveAndReload();

        for (int upper = 101; upper <= 103; upper++) {
            configuredValueSet = currentConfiguredValueSet();
            setRange(configuredValueSet, "0", String.valueOf(upper));

            assertThat(currentRange().getUpperBound(), is(String.valueOf(upper)));

            saveAndReload();

            assertThat(currentRange().getLowerBound(), is("0"));
            assertThat(currentRange().getUpperBound(), is(String.valueOf(upper)));
            assertThat(currentRange().isDeleted(), is(false));
        }
    }

    /**
     * A reload of the content that was saved before the latest edit must not leave the model in a
     * state where the following edit is lost.
     */
    @Test
    public void testSetValueSet_EditAfterReloadOfOlderContent_KeepsEdit() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        setRange(configuredValueSet, "0", "101");
        Element firstSave = productCmpt.toXml(newDocument());
        org.faktorips.devtools.model.util.XmlUtil.removeIds(firstSave);

        setRange(currentConfiguredValueSet(), "0", "102");
        productCmpt.initFromXml(firstSave);
        assertThat(currentRange().getUpperBound(), is("101"));

        setRange(currentConfiguredValueSet(), "0", "102");
        Element secondSave = productCmpt.toXml(newDocument());
        org.faktorips.devtools.model.util.XmlUtil.removeIds(secondSave);
        productCmpt.initFromXml(secondSave);

        assertThat(currentRange().getUpperBound(), is("102"));
    }

    /**
     * FIPS-16012: After a save the cached content can have its modification stamp invalidated
     * (IpsModel#releaseInCache, e.g. after a refresh of the project). The content is not dirty, so
     * the next access would reload it from disk. That access must not happen between applying an
     * edit and marking the content as modified, and it must not happen afterwards either, as both
     * would silently discard the edit.
     */
    @Test
    public void testSetValueSet_ContentStampInvalidatedWhileNotDirty_KeepsEdit() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        setRange(configuredValueSet, "0", "100");
        productCmpt.getIpsSrcFile().save(null);
        IpsModel ipsModel = (IpsModel)productCmpt.getIpsModel();
        IpsSrcFileContent content = ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());
        // IpsModel#INVALID_MOD_STAMP
        content.setModificationStamp(-42);

        setRange(configuredValueSet, "0", "101");

        assertThat(currentRange().getUpperBound(), is("101"));
        assertThat(content.isModified(), is(true));
        IProductCmpt reloadedLookup = (IProductCmpt)productCmpt.getIpsSrcFile().getIpsObject();
        assertThat(((IRangeValueSet)reloadedLookup.getProductCmptGeneration(0)
                .getPropertyValue(attribute.getName(), IConfiguredValueSet.class).getValueSet()).getUpperBound(),
                is("101"));
    }

    @Test
    public void testGetIpsSrcFileContent_StampInvalidatedAndNotModified_ReloadsFromDisk() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        setRange(configuredValueSet, "0", "100");
        productCmpt.getIpsSrcFile().save(null);
        IpsModel ipsModel = (IpsModel)productCmpt.getIpsModel();
        IpsSrcFileContent content = ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());
        content.setModificationStamp(-42);

        ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());

        assertThat(content.getModificationStamp(), is(not(-42L)));
    }

    /**
     * FIPS-16012: A content with unsaved changes must not be reloaded from disk just because its
     * modification stamp was invalidated, even if the file was written in the meantime. The unsaved
     * changes take precedence until the content is saved or discarded.
     */
    @Test
    public void testGetIpsSrcFileContent_StampInvalidatedAndModified_KeepsUnsavedChangesDespiteChangedFile()
            throws Exception {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        setRange(configuredValueSet, "0", "100");
        productCmpt.getIpsSrcFile().save(null);
        IpsModel ipsModel = (IpsModel)productCmpt.getIpsModel();
        IpsSrcFileContent content = ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());
        setRange(configuredValueSet, "0", "101");
        // IpsModel#INVALID_MOD_STAMP
        content.setModificationStamp(-42);
        // external write: same bytes, but the resource gets a new modification stamp
        byte[] onDisk;
        try (InputStream is = productCmpt.getIpsSrcFile().getContentFromEnclosingResource()) {
            onDisk = is.readAllBytes();
        }
        productCmpt.getIpsSrcFile().getCorrespondingFile().setContents(new ByteArrayInputStream(onDisk), true, null);

        IpsSrcFileContent contentAfter = ipsModel.getIpsSrcFileContent(productCmpt.getIpsSrcFile());

        assertThat(contentAfter, is(sameInstance(content)));
        assertThat(content.isModified(), is(true));
        assertThat(content.getModificationStamp(), is(-42L));
        assertThat(currentRange().getUpperBound(), is("101"));
    }

    @Test
    public void testSetValueSet_ReplacedInstanceIsNotLeftBehindAsPart() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IValueSet original = configuredValueSet.getValueSet();

        setRange(configuredValueSet, "0", "101");

        assertThat(configuredValueSet.getValueSet(), is(not(sameInstance(original))));
        assertThat(configuredValueSet.getChildren().length, is(1));
        assertThat(configuredValueSet.getChildren()[0], is(sameInstance((Object)configuredValueSet.getValueSet())));
    }

    private void setRange(IConfiguredValueSet target, String lower, String upper) {
        // same steps as RangeValueSetFormat#parse + ConfiguredValueSet#setValueSet in the text
        // field
        RangeValueSet parsed = new RangeValueSet(target, target.getIpsModel().getNextPartId(target), lower,
                upper, null);
        target.setValueSet(parsed);
    }

    private void saveAndReload() {
        Element element = productCmpt.toXml(newDocument());
        org.faktorips.devtools.model.util.XmlUtil.removeIds(element);
        productCmpt.initFromXml(element);
    }

    private IConfiguredValueSet currentConfiguredValueSet() {
        return productCmpt.getProductCmptGeneration(0).getPropertyValue(attribute.getName(),
                IConfiguredValueSet.class);
    }

    private IRangeValueSet currentRange() {
        return (IRangeValueSet)currentConfiguredValueSet().getValueSet();
    }

    @Test
    public void testInitFromXml_ValueSetTypeChanged_ReplacesInstance() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        Element element = productCmpt.toXml(newDocument());
        org.faktorips.devtools.model.util.XmlUtil.removeIds(element);

        configuredValueSet.setValueSetType(ValueSetType.UNRESTRICTED);
        IValueSet valueSetBefore = configuredValueSet.getValueSet();

        productCmpt.initFromXml(element);

        IValueSet valueSetAfter = productCmpt.getProductCmptGeneration(0)
                .getPropertyValue(attribute.getName(), IConfiguredValueSet.class).getValueSet();
        assertThat(valueSetAfter, is(not(sameInstance(valueSetBefore))));
        assertThat(valueSetAfter.getValueSetType(), is(ValueSetType.RANGE));
        assertThat(valueSetBefore.isDeleted(), is(true));
    }

    @Test
    public void testGetAllowedValueSetTypes() {
        // case 1: attribute not found
        attribute.setName("unknown");
        List<ValueSetType> types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, hasSize(1));
        assertThat(types, contains(configuredValueSet.getValueSet().getValueSetType()));

        // case 2: attribute found, value set type is unrestricted, data type is Integer
        // => all types should be available
        IPolicyCmptTypeAttribute a1 = policyCmptType.newPolicyCmptTypeAttribute();
        a1.setName("attribute");
        a1.setDatatype("Integer");
        a1.setValueSetConfiguredByProduct(true);
        a1.setValueSetType(ValueSetType.UNRESTRICTED);
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.UNRESTRICTED, ValueSetType.RANGE, ValueSetType.ENUM));

        // case 3: as before, but with datatype String
        // => only unrestricted and enum should be available
        a1.setDatatype("String");
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.UNRESTRICTED, ValueSetType.ENUM));

        // case 4a: Integer with RANGE value set
        // => should allow only RANGE
        a1.setDatatype("Integer");
        a1.setValueSetType(ValueSetType.RANGE);
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.RANGE));

        // case 4b: Integer with RANGE value set in project with unified value set method names
        // => should allow both RANGE and ENUM
        ((TestIpsArtefactBuilderSet)ipsProject.getIpsArtefactBuilderSet()).setUsesUnifiedValueSets(true);
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.RANGE, ValueSetType.ENUM));

        // case 5: attribute is derived, but still product relevant
        a1.setValueSetType(ValueSetType.DERIVED);
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.UNRESTRICTED, ValueSetType.RANGE, ValueSetType.ENUM));

        // case 6: String with STRINGLENGTH value set
        // => should allow both STRINGLENGTH and ENUM
        a1.setDatatype("String");
        a1.setValueSetType(ValueSetType.STRINGLENGTH);
        types = configuredValueSet.getAllowedValueSetTypes(ipsProject);
        assertThat(types, contains(ValueSetType.STRINGLENGTH, ValueSetType.ENUM));
    }

    @Test
    public void testValidate_UnknownAttribute() {
        attribute.setName("unknown");
        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfigElement.MSGCODE_UNKNWON_ATTRIBUTE));

        attribute.setName("attribute");

        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfigElement.MSGCODE_UNKNWON_ATTRIBUTE));
    }

    @Test
    public void testValidate_UnknownDatatypeValue() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfigElement.MSGCODE_UNKNOWN_DATATYPE));
        assertThat(ml.getMessageByCode(IConfiguredDefault.MSGCODE_UNKNOWN_DATATYPE), hasSeverity(Severity.WARNING));

        attribute.setDatatype("Decimal");

        policyCmptType.getIpsSrcFile().save(null);

        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfigElement.MSGCODE_UNKNOWN_DATATYPE));
    }

    @Test
    public void testValidate_InvalidValueset() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype("Decimal");
        attribute.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)attribute.getValueSet();
        valueSet.setLowerBound("a");
        valueSet.setUpperBound("b");

        configuredValueSet.setValueSetCopy(valueSet);

        policyCmptType.getIpsSrcFile().save(null);
        productCmpt.getIpsSrcFile().save(null);

        MessageList ml = configuredValueSet.validate(configuredValueSet.getIpsProject());

        // no test for specific message codes because the codes are under control
        // of the value set.
        assertTrue(ml.size() > 0);

        valueSet = (IRangeValueSet)configuredValueSet.getValueSet();
        valueSet.setLowerBound("0");
        valueSet.setUpperBound("100");

        valueSet = (IRangeValueSet)attribute.getValueSet();
        valueSet.setLowerBound("0");
        valueSet.setUpperBound("100");

        policyCmptType.getIpsSrcFile().save(null);
        productCmpt.getIpsSrcFile().save(null);

        ml = configuredValueSet.validate(ipsProject);
        assertEquals(0, ml.size());
    }

    @Test
    public void testValidate_InvalidDatatype() throws Exception {
        try (var testIpsModelExtensions = TestIpsModelExtensions.get()) {
            InvalidDatatype datatype = new InvalidDatatype();
            if (!Abstractions.isEclipseRunning()) {
                // for eclipse this datatype is defined in the fragment.xml
                testIpsModelExtensions.addPredefinedDatatype(datatype);
            }
            attribute.setDatatype(datatype.getQualifiedName());

            Datatype[] vds = ipsProject.findDatatypes(true, false);
            ArrayList<Datatype> vdlist = new ArrayList<>();
            vdlist.addAll(Arrays.asList(vds));
            vdlist.add(datatype);

            IIpsProjectProperties properties = ipsProject.getProperties();
            properties.setPredefinedDatatypesUsed(vdlist.toArray(new ValueDatatype[vdlist.size()]));
            ipsProject.setProperties(properties);

            MessageList ml = configuredValueSet.validate(configuredValueSet.getIpsProject());
            assertThat(ml, hasMessageCode(IConfigElement.MSGCODE_INVALID_DATATYPE));
        }
    }

    @Test
    public void testValidate_MandatoryValueSetIsEmpty() {
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        attribute.setValueSetConfiguredByProduct(true);
        attribute.setDatatype("Integer");
        attribute.getValueSet().setContainsNull(false);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));
    }

    @Test
    public void testValidate_MandatoryEnumValueSetIsEmptyInModel() {
        attribute.setDatatype("Integer");
        attribute.setValueSetConfiguredByProduct(true);
        attribute.setRelevanceConfiguredByProduct(true);
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.getValueSet().setContainsNull(false);

        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertTrue(ml.isEmpty());
    }

    @Test
    public void testValidate_MandatoryRangeValueSetIsEmptyInModel() {
        attribute.setDatatype("Integer");
        attribute.setValueSetConfiguredByProduct(true);
        attribute.setRelevanceConfiguredByProduct(true);
        attribute.changeValueSetType(ValueSetType.RANGE);
        attribute.getValueSet().setContainsNull(false);
        RangeValueSet valueSet = (RangeValueSet)attribute.getValueSet();
        valueSet.setLowerBound("0");
        configuredValueSet.changeValueSetType(ValueSetType.RANGE);
        RangeValueSet configuredSet = (RangeValueSet)configuredValueSet.getValueSet();
        configuredSet.setEmpty(true);
        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_MUST_BE_MANDATORY));
    }

    @Test
    public void testValidate_MandatoryValueSetIsAbstractInModel() {
        attribute.setDatatype("Integer");
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.getValueSet().setContainsNull(false);
        attribute.getValueSet().setAbstract(true);
        IEnumValueSet modelValueSet = (IEnumValueSet)attribute.getValueSet();
        modelValueSet.addValue("1");
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, isEmpty());
    }

    @Test
    public void testValidate_MandatoryValueSetIsAbstractInModelAndEmptyInProduct_RelevanceOnly() {
        attribute.setDatatype("Integer");
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.getValueSet().setContainsNull(false);
        attribute.getValueSet().setAbstract(true);
        attribute.setRelevanceConfiguredByProduct(true);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_MUST_BE_MANDATORY_RELEVANCE_ONLY));
    }

    @Test
    public void testValidate_MandatoryValueSetIsAbstractInModelAndEmptyInProduct_ValueSetOnly() {
        attribute.setDatatype("Integer");
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.getValueSet().setContainsNull(false);
        attribute.getValueSet().setAbstract(true);
        attribute.setValueSetConfiguredByProduct(true);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));
    }

    @Test
    public void testValidate_MandatoryValueSetIsAbstractInModelAndEmptyInProduct() {
        attribute.setDatatype("Integer");
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.getValueSet().setContainsNull(false);
        attribute.getValueSet().setAbstract(true);
        attribute.setValueSetConfiguredByProduct(true);
        attribute.setRelevanceConfiguredByProduct(true);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_MUST_BE_MANDATORY));
    }

    @Test
    public void testValidate_MandatoryValueSetIsEmptyInModel_PrimitiveAttribute() {
        attribute.setDatatype(Datatype.PRIMITIVE_INT.getQualifiedName());
        attribute.changeValueSetType(ValueSetType.ENUM);
        attribute.setValueSetConfiguredByProduct(true);
        attribute.getValueSet().setContainsNull(false);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertTrue(ml.isEmpty());
    }

    @Test
    public void testValidate_ValueSetTypeMismatch() {
        setUpRangeIntegerAttr();

        configuredValueSet.changeValueSetType(ValueSetType.RANGE);
        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        ((TestIpsArtefactBuilderSet)ipsProject.getIpsArtefactBuilderSet()).setUsesUnifiedValueSets(true);
        configuredValueSet.changeValueSetType(ValueSetType.RANGE);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        attribute.changeValueSetType(ValueSetType.UNRESTRICTED);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        configuredValueSet.changeValueSetType(ValueSetType.RANGE);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        configuredValueSet.changeValueSetType(ValueSetType.UNRESTRICTED);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        attribute.setValueSetType(ValueSetType.ENUM);
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));
    }

    @Test
    public void testValidate_ValueSetTypeMismatchForInheritedValues_changeParentValueSet() {
        setUpRangeIntegerAttr();
        IConfiguredValueSet templateValueSet = setUpRangeIntegerTemplate(attribute);
        setUpInheritRangeValueSet();

        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        templateValueSet.changeValueSetType(ValueSetType.ENUM);
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        ((TestIpsArtefactBuilderSet)ipsProject.getIpsArtefactBuilderSet()).setUsesUnifiedValueSets(true);
        configuredValueSet.changeValueSetType(ValueSetType.RANGE);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        attribute.changeValueSetType(ValueSetType.UNRESTRICTED);
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        attribute.changeValueSetType(ValueSetType.ENUM);
        templateValueSet.changeValueSetType(ValueSetType.RANGE);
        assertThat(configuredValueSet.validate(ipsProject),
                hasMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));
    }

    @Test
    public void testValidate_ValueSetTypeMismatchForInheritedValues() {
        setUpRangeIntegerAttr();

        IConfiguredValueSet templateValueSet = setUpRangeIntegerTemplate(attribute);
        setUpInheritRangeValueSet();

        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        attribute.changeValueSetType(ValueSetType.UNRESTRICTED);
        // more general value set not validated, because defined as inherited
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));

        templateValueSet.changeValueSetType(ValueSetType.UNRESTRICTED);
        assertThat(configuredValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));
    }

    private void setUpInheritRangeValueSet() {
        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.INHERITED);
    }

    private IConfiguredValueSet setUpRangeIntegerTemplate(IPolicyCmptTypeAttribute attr) {
        IConfiguredValueSet templateValueSet = createTemplateValueSet(attr);
        templateValueSet.changeValueSetType(ValueSetType.RANGE);
        return templateValueSet;
    }

    @Test
    public void testValidate_ValueSetTypeMismatchForUndefinedValues() {
        setUpRangeIntegerAttr();

        IConfiguredValueSet templateValueSet = createTemplateValueSet(attribute);
        templateValueSet.changeValueSetType(ValueSetType.ENUM);
        templateValueSet.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);

        assertThat(templateValueSet.getTemplateValueStatus(), is(TemplateValueStatus.UNDEFINED));
        assertThat(templateValueSet.getValueSet(), is(instanceOf(UnrestrictedValueSet.class)));
        assertThat(templateValueSet.validate(ipsProject),
                lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_TYPE_MISMATCH));
    }

    private void setUpRangeIntegerAttr() {
        attribute.setValueSetType(ValueSetType.RANGE);
        attribute.getValueSet().setContainsNull(true);
        attribute.setDatatype("Integer");
    }

    @Test
    public void testValidate_ValueSetNotASubset() {
        IPolicyCmptTypeAttribute attr = policyCmptType.newPolicyCmptTypeAttribute();
        attr.setName("valueTest");
        attr.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)attr.getValueSet();
        valueSet.setLowerBound("10");
        valueSet.setUpperBound("15");
        attr.setDatatype("Decimal");

        configuredValueSet = productCmpt.newPropertyValue(attr, IConfiguredValueSet.class);
        configuredValueSet.setValueSetCopy(valueSet);
        IRangeValueSet valueSet2 = (IRangeValueSet)configuredValueSet.getValueSet();
        valueSet2.setUpperBound("20");

        policyCmptType.getIpsSrcFile().save(null);
        productCmpt.getIpsSrcFile().save(null);

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));

        valueSet.setUpperBound("20");
        policyCmptType.getIpsSrcFile().save(null);

        ml = configuredValueSet.validate(ipsProject);
        assertEquals(0, ml.size());

        // check lower unbound values
        valueSet.setLowerBound(null);
        valueSet.setUpperBound(null);
        valueSet2.setLowerBound(null);
        valueSet2.setUpperBound(null);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));

        valueSet.setLowerBound("10");
        valueSet.setUpperBound(null);
        valueSet2.setLowerBound(null);
        valueSet2.setUpperBound(null);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));

        valueSet.setLowerBound(null);
        valueSet.setUpperBound(null);
        valueSet2.setLowerBound("10");
        valueSet2.setUpperBound(null);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));

        // check upper unbound values
        valueSet.setLowerBound(null);
        valueSet.setUpperBound("10");
        valueSet2.setLowerBound(null);
        valueSet2.setUpperBound(null);
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));

        valueSet.setLowerBound(null);
        valueSet.setUpperBound(null);
        valueSet2.setLowerBound(null);
        valueSet2.setUpperBound("10");
        ml = configuredValueSet.validate(ipsProject);
        assertThat(ml, lacksMessageCode(IConfiguredValueSet.MSGCODE_VALUESET_IS_NOT_A_SUBSET));
    }

    @Test
    public void testValidate_EnumValueSetForStringLengthValueSet() {
        IPolicyCmptTypeAttribute attr = policyCmptType.newPolicyCmptTypeAttribute();
        attr.setName("valueTest");
        attr.setValueSetType(ValueSetType.STRINGLENGTH);
        attr.setDatatype("String");
        IStringLengthValueSet valueSet = (IStringLengthValueSet)attr.getValueSet();
        valueSet.setMaximumLength("12");

        configuredValueSet = productCmpt.newPropertyValue(attr, IConfiguredValueSet.class);
        configuredValueSet.setValueSetCopy(valueSet);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        IEnumValueSet enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();
        enumValueSet.addValue("short enough");

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml.isEmpty(), is(true));
    }

    @Test
    public void testValidate_EnumValueSetForStringLengthValueSet_ValueTooLong() {
        IPolicyCmptTypeAttribute attr = policyCmptType.newPolicyCmptTypeAttribute();
        attr.setName("valueTest");
        attr.setValueSetType(ValueSetType.STRINGLENGTH);
        attr.setDatatype("String");
        IStringLengthValueSet valueSet = (IStringLengthValueSet)attr.getValueSet();
        valueSet.setMaximumLength("12");

        configuredValueSet = productCmpt.newPropertyValue(attr, IConfiguredValueSet.class);
        configuredValueSet.setValueSetCopy(valueSet);
        configuredValueSet.changeValueSetType(ValueSetType.ENUM);
        IEnumValueSet enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();
        enumValueSet.addValue("this value is longer than the string length allows");

        MessageList ml = configuredValueSet.validate(ipsProject);
        assertThat(ml.containsErrorMsg(), is(true));
        assertThat(ml.getMessageByCode(IConfiguredValueSet.MSGCODE_STRING_TOO_LONG), is(not(nullValue())));
    }

    @Test
    public void testGetValueSet_InheritedValue() {
        attribute.setValueSetType(ValueSetType.RANGE);

        IConfiguredValueSet templateConfiguredValueSet = createTemplateValueSet(attribute);
        templateConfiguredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)templateConfiguredValueSet.getValueSet();
        valueSet.setLowerBound("10");
        valueSet.setUpperBound("20");

        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));
        assertThat(configuredValueSet.getValueSet(), is(instanceOf(IRangeValueSet.class)));

        assertThat(((IRangeValueSet)configuredValueSet.getValueSet()).getLowerBound(), is("10"));
        assertThat(((IRangeValueSet)configuredValueSet.getValueSet()).getUpperBound(), is("20"));
    }

    @Test
    public void testGetValueSet_DefinedValue() {
        attribute.setValueSetType(ValueSetType.RANGE);

        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)configuredValueSet.getValueSet();
        valueSet.setLowerBound("10");
        valueSet.setUpperBound("20");

        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.DEFINED));
        assertThat(configuredValueSet.getValueSet(), is(instanceOf(IRangeValueSet.class)));

        assertThat(((IRangeValueSet)configuredValueSet.getValueSet()).getLowerBound(), is("10"));
        assertThat(((IRangeValueSet)configuredValueSet.getValueSet()).getUpperBound(), is("20"));

    }

    @Test
    public void testGetValueSet_UndefinedValue() {
        attribute.setValueSetType(ValueSetType.RANGE);

        IConfiguredValueSet templateConfiguredValueSet = createTemplateValueSet(attribute);
        templateConfiguredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)templateConfiguredValueSet.getValueSet();
        valueSet.setLowerBound("10");
        valueSet.setUpperBound("20");

        templateConfiguredValueSet.setTemplateValueStatus(TemplateValueStatus.UNDEFINED);
        assertThat(templateConfiguredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.UNDEFINED));
        assertThat(templateConfiguredValueSet.getValueSet(), is(not((IValueSet)valueSet)));
        assertThat(templateConfiguredValueSet.getValueSet(), is(instanceOf(UnrestrictedValueSet.class)));

    }

    @Test
    public void testInitFromXml() {
        Document doc = getTestDocument();
        configuredValueSet.initFromXml(doc.getDocumentElement());
        assertEquals("1", configuredValueSet.getId());
        IRangeValueSet range = (IRangeValueSet)configuredValueSet.getValueSet();
        assertEquals("22", range.getLowerBound());
        assertEquals("33", range.getUpperBound());
        assertEquals("4", range.getStep());
    }

    @Test
    public void testInitFromXml_InheritedValuesAreRead() {
        attribute.setValueSetType(ValueSetType.RANGE);
        attribute.setDatatype("Decimal");

        IConfiguredValueSet templateValueSet = createTemplateValueSet(attribute);

        // Set Range [10 ... 20 / 1] and value 10 in template
        templateValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet templateConfigElementRange = (IRangeValueSet)templateValueSet.getValueSet();
        templateConfigElementRange.setLowerBound("10");
        templateConfigElementRange.setUpperBound("20");
        templateConfigElementRange.setStep("1");

        // Set Range [100 ... 200 / 10] and value 100 in config element
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet configElementRange = (IRangeValueSet)configuredValueSet.getValueSet();
        configElementRange.setLowerBound("100");
        configElementRange.setUpperBound("200");
        configElementRange.setStep("10");

        // Let config element inherit from template and thus use template's value/value set
        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        // Precondition: inheriting from template should work
        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));

        Element xmlElement = toXml(configuredValueSet);

        // Do not use template anymore. Values read from XML should now be the defined values
        productCmpt.setTemplate("");
        IConfiguredValueSet newConfigValueSet = generation.newPropertyValue(attribute, IConfiguredValueSet.class);
        newConfigValueSet.initFromXml(xmlElement);

        assertThat(newConfigValueSet.getTemplateValueStatus(), is(TemplateValueStatus.DEFINED));
        assertThat(newConfigValueSet.getValueSet(), is(instanceOf(IRangeValueSet.class)));
        IRangeValueSet newRange = (IRangeValueSet)newConfigValueSet.getValueSet();
        assertThat(newRange.getLowerBound(), is("10"));
        assertThat(newRange.getUpperBound(), is("20"));
        assertThat(newRange.getStep(), is("1"));
    }

    @Test
    public void testToXmlDocument() {
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet valueSet = (IRangeValueSet)configuredValueSet.getValueSet();
        valueSet.setLowerBound("22");
        valueSet.setUpperBound("33");
        valueSet.setStep("4");
        Element xmlElement = toXml(configuredValueSet);

        IConfiguredValueSet newCfgValueSet = generation.newPropertyValue(attribute, IConfiguredValueSet.class);
        newCfgValueSet.initFromXml(xmlElement);
        assertEquals("22", ((IRangeValueSet)newCfgValueSet.getValueSet()).getLowerBound());
        assertEquals("33", ((IRangeValueSet)newCfgValueSet.getValueSet()).getUpperBound());
        assertEquals("4", ((IRangeValueSet)newCfgValueSet.getValueSet()).getStep());

        configuredValueSet.setValueSetType(ValueSetType.ENUM);
        IEnumValueSet enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();
        enumValueSet.addValue("one");
        enumValueSet.addValue("two");
        enumValueSet.addValue("three");
        enumValueSet.addValue("four");

        xmlElement = toXml(configuredValueSet);
        assertEquals(4, ((IEnumValueSet)configuredValueSet.getValueSet()).getValues().length);
        assertEquals("one", ((IEnumValueSet)configuredValueSet.getValueSet()).getValues()[0]);
        assertEquals("two", ((IEnumValueSet)configuredValueSet.getValueSet()).getValues()[1]);
        assertEquals("three", ((IEnumValueSet)configuredValueSet.getValueSet()).getValues()[2]);
        assertEquals("four", ((IEnumValueSet)configuredValueSet.getValueSet()).getValues()[3]);
    }

    private Element toXml(IConfiguredValueSet configuredValueSet) {
        return configuredValueSet.toXml(getTestDocument());
    }

    @Test
    public void testToXmlDocument_ShouldPersistInheritedTemplateValues() throws XPathException {

        attribute.setValueSetType(ValueSetType.RANGE);
        attribute.setDatatype("Decimal");

        IConfiguredValueSet templateConfiguredValueSet = createTemplateValueSet(attribute);

        // Set Range [10 ... 20 / 1] in template
        templateConfiguredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet templateValueSet = (IRangeValueSet)templateConfiguredValueSet.getValueSet();
        templateValueSet.setLowerBound("10");
        templateValueSet.setUpperBound("20");
        templateValueSet.setStep("1");

        // Set Range [100 ... 200 / 10] in config element
        configuredValueSet.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet configElementValueSet = (IRangeValueSet)configuredValueSet.getValueSet();
        configElementValueSet.setLowerBound("100");
        configElementValueSet.setUpperBound("200");
        configElementValueSet.setStep("10");

        // Let config element inherit from template and thus use template's value/value set
        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        // Precondition: inheriting from template should work
        assertThat(configuredValueSet.getTemplateValueStatus(), is(TemplateValueStatus.INHERITED));

        Element xmlElement = toXml(configuredValueSet);
        XPath xpath = XPathFactory.newInstance().newXPath();
        assertThat(xpath.evaluate("ValueSet/Range/LowerBound", xmlElement), is("10"));
        assertThat(xpath.evaluate("ValueSet/Range/UpperBound", xmlElement), is("20"));
        assertThat(xpath.evaluate("ValueSet/Range/Step", xmlElement), is("1"));
    }

    @Test
    public void testValidateThis_nullIncompatible() {
        attribute.setDatatype(ValueDatatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        attribute.getValueSet().setContainsNull(false);

        configuredValueSet.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.getValueSet().setAbstract(false);
        configuredValueSet.getValueSet().setContainsNull(true);

        MessageList messages = configuredValueSet.validate(ipsProject);
        assertNotNull(messages.getMessageByCode(ValueSetNullIncompatibleValidator.MSGCODE_INCOMPATIBLE_VALUESET));
    }

    @Test
    public void testSetTemplateValueStatus() throws Exception {
        IPolicyCmptTypeAttribute attr = policyCmptType.newPolicyCmptTypeAttribute("attrName");
        IConfiguredValueSet templateValueSet = createTemplateValueSet(attr);

        templateValueSet.setValueSet(new UnrestrictedValueSet(templateValueSet, "123"));

        configuredValueSet = productCmpt.getProductCmptGeneration(0).newPropertyValue(attr, IConfiguredValueSet.class);
        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.INHERITED);

        assertThat(configuredValueSet.getValueSet(), instanceOf(DelegatingValueSet.class));

        configuredValueSet.setTemplateValueStatus(TemplateValueStatus.DEFINED);

        assertThat(configuredValueSet.getValueSet(), instanceOf(UnrestrictedValueSet.class));
    }

    private IConfiguredValueSet createTemplateValueSet(IPolicyCmptTypeAttribute policyCmptTypeAttribute) {
        IProductCmpt template = newProductTemplate(productCmptType, "Template");
        IProductCmptGeneration templateGen = template.getProductCmptGeneration(0);
        IConfiguredValueSet templateValueSet = templateGen.newPropertyValue(policyCmptTypeAttribute,
                IConfiguredValueSet.class);
        productCmpt.setTemplate(template.getQualifiedName());
        return templateValueSet;
    }

    @Test
    public void testFindPcTypeAttribute() {
        IPolicyCmptType policyCmptSupertype = newPolicyCmptType(ipsProject, "SuperPolicy");
        policyCmptType.setSupertype(policyCmptSupertype.getQualifiedName());

        IPolicyCmptTypeAttribute a1 = policyCmptType.newPolicyCmptTypeAttribute();
        a1.setName("a1");
        IPolicyCmptTypeAttribute a2 = policyCmptSupertype.newPolicyCmptTypeAttribute();
        a2.setName("a2");

        generation = productCmpt.getProductCmptGeneration(0);
        IConfiguredDefault defaultValue = generation.newPropertyValue(a1, IConfiguredDefault.class);
        assertEquals(a1, defaultValue.findPcTypeAttribute(ipsProject));
    }

    @Test
    public void testGetCaption() {
        attribute.setLabelValue(Locale.US, "Attribute Label");

        assertEquals(NLS.bind(Messages.ConfiguredValueSet_caption, "", "Attribute Label"),
                configuredValueSet.getCaption(Locale.US));

        attribute.setValueSetType(ValueSetType.DERIVED);

        assertEquals(NLS.bind(Messages.ConfiguredValueSet_caption, "/ ", "Attribute Label"),
                configuredValueSet.getCaption(Locale.US));
    }

    @Test
    public void testGetLastResortCaption() {
        assertEquals(NLS.bind(Messages.ConfiguredValueSet_caption, "", "attribute"),
                configuredValueSet.getLastResortCaption());

        attribute.setValueSetType(ValueSetType.DERIVED);

        assertEquals(NLS.bind(Messages.ConfiguredValueSet_caption, "/ ", "attribute"),
                configuredValueSet.getCaption(null));
    }

    @Test
    public void testConvertValueSetToEnumType_Range() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.changeValueSetType(ValueSetType.RANGE);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(empty()));
    }

    @Test
    public void testConvertValueSetToEnumType_Unrestricted() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.changeValueSetType(ValueSetType.UNRESTRICTED);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(empty()));
    }

    @Test
    public void testConvertValueSetToEnumType_Unrestricted_ModelBoolean() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.BOOLEAN.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.changeValueSetType(ValueSetType.UNRESTRICTED);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(not(empty())));
        assertThat(enumValueSet, contains("true", "false", null));
        assertThat(enumValueSet.isContainsNull(), is(true));
    }

    @Test
    public void testConvertValueSetToEnumType_Unrestricted_ModelPrimitiveBoolean() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.PRIMITIVE_BOOLEAN.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.changeValueSetType(ValueSetType.UNRESTRICTED);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(not(empty())));
        assertThat(enumValueSet, contains("true", "false"));
        assertThat(enumValueSet.isContainsNull(), is(false));
    }

    @Test
    public void testConvertValueSetToEnumType_Derived() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.UNRESTRICTED);
        configuredValueSet.changeValueSetType(ValueSetType.DERIVED);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(empty()));
    }

    @Test
    public void testConvertValueSetToEnumType_Derived_ModelEnum() {
        attribute.setAttributeType(AttributeType.CHANGEABLE);
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.ENUM);
        ((IEnumValueSet)attribute.getValueSet()).addValues(Arrays.asList("1", "2"));
        configuredValueSet.changeValueSetType(ValueSetType.DERIVED);

        IEnumValueSet enumValueSet = configuredValueSet.convertValueSetToEnumType();

        assertThat(configuredValueSet.getValueSet(), is(enumValueSet));
        assertThat(enumValueSet, is(not(empty())));
        assertThat(enumValueSet, contains("1", "2"));
    }

    @Test
    public void testValidateEnumAgainstRange_WithInteger() {
        attribute.setDatatype(Datatype.INTEGER.getQualifiedName());
        attribute.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet modelRangeValueSet = (IRangeValueSet)attribute.getValueSet();
        modelRangeValueSet.setLowerBound("0");
        modelRangeValueSet.setUpperBound("100");

        configuredValueSet.setValueSetType(ValueSetType.ENUM);
        IEnumValueSet enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();

        // Values within range
        enumValueSet.addValue("0");
        enumValueSet.addValue("59");
        enumValueSet.addValue("100");
        MessageList list = configuredValueSet.validate(ipsProject);
        assertThat(list, isEmpty());

        // Value outside range
        enumValueSet.addValue("107");
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUE_NOT_IN_RANGE));

        // Invalid number
        enumValueSet.addValue("IamNotNumber");
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_INVALID_NUMBER_FORMAT));

        // Empty enum with non-null range
        configuredValueSet.setValueSetType(ValueSetType.ENUM);
        enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();
        modelRangeValueSet.setContainsNull(false);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));

        // Null value within non-null range
        enumValueSet.addValue(null);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_NULL_NOT_ALLOWED));

        // Null value with null-allowing range
        modelRangeValueSet.setContainsNull(true);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, isEmpty());
    }

    @Test
    public void testValidateEnumAgainstRange_WithDecimal() {
        attribute.setDatatype(Datatype.DECIMAL.getQualifiedName());
        attribute.setValueSetType(ValueSetType.RANGE);
        IRangeValueSet modelRangeValueSet = (IRangeValueSet)attribute.getValueSet();
        modelRangeValueSet.setLowerBound("0.0");
        modelRangeValueSet.setUpperBound("100.0");

        configuredValueSet.setValueSetType(ValueSetType.ENUM);
        IEnumValueSet enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();

        // Values within range
        enumValueSet.addValue("0.0");
        enumValueSet.addValue("51.5");
        enumValueSet.addValue("100.0");
        MessageList list = configuredValueSet.validate(ipsProject);
        assertThat(list, isEmpty());

        // Value outside range
        enumValueSet.addValue("100.1");
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_VALUE_NOT_IN_RANGE));

        // Invalid decimal
        enumValueSet.addValue("ImNotADecimal");
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_INVALID_NUMBER_FORMAT));

        // Empty enum with non-null range
        configuredValueSet.setValueSetType(ValueSetType.ENUM);
        enumValueSet = (IEnumValueSet)configuredValueSet.getValueSet();
        modelRangeValueSet.setContainsNull(false);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_MANDATORY_VALUESET_IS_EMPTY));

        // Null value with non-null range
        enumValueSet.addValue(null);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, hasMessageCode(IConfiguredValueSet.MSGCODE_NULL_NOT_ALLOWED));

        // Null value with null-allowing range
        modelRangeValueSet.setContainsNull(true);
        list = configuredValueSet.validate(ipsProject);
        assertThat(list, isEmpty());
    }
}
