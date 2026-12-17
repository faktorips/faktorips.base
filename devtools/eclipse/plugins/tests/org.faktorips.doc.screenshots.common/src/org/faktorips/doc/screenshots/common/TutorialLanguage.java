/*******************************************************************************
 * Copyright (c) Faktor Zehn GmbH - faktorzehn.org
 *
 * This source code is available under the terms of the AGPL Affero General Public License version
 * 3.
 *
 * Please see LICENSE.txt for full license terms, including the additional permissions and
 * restrictions as well as the possibility of alternative license terms.
 *******************************************************************************/

package org.faktorips.doc.screenshots.common;

import java.time.YearMonth;
import java.util.List;
import java.util.Locale;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * The language-dependent data of the tutorial: the German and the English tutorial use different
 * project, package and class names and different image file names.
 * <p>
 * Every name has an accessor of its own that gives the German and the English name side by side
 * ({@link #choose(String, String)}), so a name that changes in the tutorial is changed in one line,
 * and a new name for a new chapter is one new method. The images are the constants of
 * {@link DocImage}, one line per image.
 */
public enum TutorialLanguage {

    DE(Locale.GERMAN),
    EN(Locale.ENGLISH);

    /** Base package given to the archetype via {@code -Dpackage}. */
    public static final String BASE_PACKAGE = "org.faktorips.tutorial.model";

    private final Locale locale;

    TutorialLanguage(Locale locale) {
        this.locale = locale;
    }

    /**
     * The language of the current Eclipse run, as set by the build via the system property
     * {@code docscreenshots.lang} (which matches the {@code -nl} argument of the run).
     */
    public static TutorialLanguage current() {
        return valueOf(System.getProperty("docscreenshots.lang", "de").toUpperCase(Locale.ROOT));
    }

    /**
     * The month of the effective date of the product components in the images, which the wizards
     * put in the name of the product component ("HR-Optimal 2027-01"). It is fixed, otherwise all
     * images with a product component would change every month: January of the year of the product
     * version, which is the version of this bundle (27.1: 2027-01).
     */
    public static YearMonth month() {
        Bundle bundle = FrameworkUtil.getBundle(TutorialLanguage.class);
        if (bundle == null) {
            throw new IllegalStateException("The screenshot tests have to run in OSGi");
        }
        return YearMonth.of(2000 + bundle.getVersion().getMajor(), 1);
    }

    /**
     * The locale for the numbers and dates in the fields of Faktor-IPS in the images of this
     * tutorial: {@code de_DE} for the German and {@code en_US} for the English tutorial.
     */
    public Locale formattingLocale() {
        return choose(Locale.GERMANY, Locale.US);
    }

    public Locale locale() {
        return locale;
    }

    /**
     * A number the way the user enters it in the tutorial of this language: the decimal separator
     * of the German tutorial is the comma. Given as plain decimal, e.g. {@code 0.80}. The test
     * Eclipse runs with the locale of the tutorial language (see the pom.xml), so the fields show
     * and parse numbers in that format.
     */
    public String number(String plainDecimal) {
        return choose(plainDecimal.replace('.', ','), plainDecimal);
    }

    /** The German or the English text, for names and comments that differ between the tutorials. */
    public <T> T choose(T german, T english) {
        return this == DE ? german : english;
    }

    // ---------------------------------------------------------------- model of part 1

    public String projectName() {
        return choose("Hausratmodell", "HomeModel");
    }

    public String ipsPackageName() {
        return choose("hausrat", "home");
    }

    public String javaPackageName() {
        return BASE_PACKAGE + '.' + ipsPackageName();
    }

    /** The Java package of the project: the root of the Java packages of all IPS packages. */
    public String basePackageName() {
        return BASE_PACKAGE;
    }

    /** The contract: the policy component type of the tutorial. */
    public String policyCmptTypeName() {
        return choose("HausratVertrag", "HomeContract");
    }

    /** The name as the wizards need it: qualified with the IPS package. */
    public String qualifiedPolicyCmptTypeName() {
        return ipsPackageName() + '.' + policyCmptTypeName();
    }

    /**
     * The attribute added to the contract in the chapter "Working with model and source code": the
     * payment mode.
     */
    public String paymentModeAttribute() {
        return choose("zahlweise", "paymentMode");
    }

    /** The policy component type of the base coverage created in the chapter "Associations". */
    public String baseCoverageName() {
        return choose("HausratGrunddeckung", "HomeBaseCoverage");
    }

    /** The name as the association wizard needs it: qualified with the IPS package. */
    public String qualifiedBaseCoverageName() {
        return ipsPackageName() + '.' + baseCoverageName();
    }

    // The attributes the chapter "Extension of the model" adds to the contract

    public String zipcodeAttribute() {
        return choose("plz", "zipcode");
    }

    /** Derived: from the zip code, first by hand, then from the rating district table. */
    public String ratingDistrictAttribute() {
        return choose("tarifzone", "ratingDistrict");
    }

    public String livingSpaceAttribute() {
        return choose("wohnflaeche", "livingSpace");
    }

    /** Derived: from the living space, first by hand, then from the product. */
    public String proposedSumInsuredAttribute() {
        return choose("vorschlagVersSumme", "proposedSumInsured");
    }

    public String sumInsuredAttribute() {
        return choose("versSumme", "sumInsured");
    }

    // Product aspects (chapter "Product aspects")

    /** The product component type that configures the contract. */
    public String productName() {
        return choose("HausratProdukt", "HomeProduct");
    }

    /** The String attribute of the product, its name. */
    public String productNameAttribute() {
        return choose("produktname", "productname");
    }

    /** The product component type that configures the base coverage. */
    public String coverageTypeName() {
        return choose("HausratGrunddeckungstyp", "HomeBaseCoverageType");
    }

    /** The String attribute of the coverage type. */
    public String coverageTypeAttribute() {
        return choose("bezeichnung", "name");
    }

    /** The Money attribute of the product, the proposed sum insured per square meter. */
    public String proposedSumInsuredPerSqmAttribute() {
        return choose("vorschlagVersSummeProQm", "proposedSumInsuredPerSqm");
    }

    // Enumerations (chapter "Enumerations")

    /** The enumeration type of the payment mode. */
    public String enumName() {
        return choose("Zahlweise", "PaymentMode");
    }

    /** The ID attribute of the enumeration type. */
    public String enumIdAttribute() {
        return choose("zahlungenProJahr", "paymentsPerYear");
    }

    /** A value of the payment mode enumeration. */
    public record EnumValue(String id, String name, String literal) {
    }

    /** The values of the payment mode enumeration, from monthly to annually. */
    public List<EnumValue> enumValues() {
        return choose(
                List.of(new EnumValue("12", "Monatlich", "MONATLICH"),
                        new EnumValue("4", "Quartalsweise", "QUARTALSWEISE"),
                        new EnumValue("2", "Halbjährlich", "HALBJAEHRLICH"),
                        new EnumValue("1", "Jährlich", "JAEHRLICH")),
                List.of(new EnumValue("12", "Monthly", "MONTHLY"),
                        new EnumValue("4", "Quarterly", "QUARTERLY"),
                        new EnumValue("2", "Bi-annually", "BI_ANNUALLY"),
                        new EnumValue("1", "Annually", "ANNUALLY")));
    }

    /** The value of the payment mode enumeration that is used as the annual one. */
    public EnumValue annualPaymentMode() {
        return enumValues().get(3);
    }

    // ---------------------------------------------------------------- products (chapter
    // "Definition of the products")

    /** The project with the product data. */
    public String productsProjectName() {
        return choose("Hausratprodukte", "HomeProducts");
    }

    /** The source folder of the products project. */
    public String productsSourceFolder() {
        return choose("produktdaten", "productdata");
    }

    /** The IPS package of the products. */
    public String productsPackage() {
        return choose("produkte", "products");
    }

    /** The IPS package of the coverages. */
    public String coveragesPackage() {
        return choose("deckungen", "coverages");
    }

    /** The name of the product, "optimal" or "compact" variant (without the effective date). */
    public String productName(boolean optimal) {
        return optimal ? choose("HR-Optimal", "HC-Optimal") : choose("HR-Kompakt", "HC-Compact");
    }

    /** The name of the base coverage of the product (without the effective date). */
    public String coverageName(boolean optimal) {
        return optimal ? choose("HRD-Grunddeckung-Optimal", "BaseCoverage-Optimal")
                : choose("HRD-Grunddeckung-Kompakt", "BaseCoverage-Compact");
    }

    // ---------------------------------------------------------------- tables (part 2)

    /** The table structure of the rates per rating district, one content per product. */
    public String rateTableName() {
        return choose("TariftabelleHausrat", "RateTableHome");
    }

    public String rateTablePremiumRateColumn() {
        return choose("beitragssatz", "premiumRate");
    }

    /** The role name of the table usage in the base coverage type. */
    public String rateTableUsage() {
        return choose("tariftabelle", "RateTable");
    }

    // Premium computation (chapter "Premium computation")

    public String annualPremiumAttribute() {
        return choose("jahresbasisbeitrag", "annualBasePremium");
    }

    /** The net premium per payment period. */
    public String netPremiumAttribute() {
        return choose("nettobeitragZw", "netPremiumPm");
    }

    /** The method of the contract that computes the premium. */
    public String computePremiumMethod() {
        return choose("berechneBeitrag", "computePremium");
    }

    /**
     * The method of the base coverage and the private method of the contract that compute the
     * annual base premium.
     */
    public String computeAnnualBasePremiumMethod() {
        return choose("berechneJahresbasisbeitrag", "computeAnnualBasePremium");
    }

    // Extra coverages (chapter "Extra coverages")

    /** The extra coverage of the contract. */
    public String extraCoverageName() {
        return choose("HausratZusatzdeckung", "HomeExtraCoverage");
    }

    /** The plural of the role name of the extra coverages. */
    public String extraCoveragePluralName() {
        return extraCoverageName() + choose("en", "s");
    }

    /** The product class that configures the extra coverage. */
    public String extraCoverageTypeName() {
        return extraCoverageName() + choose("styp", "Type");
    }

    /** The first attribute of the extra coverage type: the name. */
    public String extraCoverageNameAttribute() {
        return choose("bezeichnung", "name");
    }

    /** The attribute of the extra coverage type: factor of the sum insured. */
    public String extraCoverageFactorAttribute() {
        return choose("versSummenFaktor", "factorSumInsured");
    }

    /** The attribute of the extra coverage type: maximum sum insured. */
    public String extraCoverageMaximumAttribute() {
        return choose("maximaleVersSumme", "maxSumInsured");
    }

    /**
     * The names of the two extra coverage products (without the effective date): bicycle theft,
     * overvoltage.
     */
    public List<String> extraCoverageProductNames() {
        return choose(List.of("HRD-Fahrraddiebstahl", "HRD-Überspannung"),
                List.of("BicycleTheft", "OvervoltageDamage"));
    }

    // Formulas (chapter "Formulas")

    // ---------------------------------------------------------------- validation (part 3)

    // ---------------------------------------------------------------- testing (part 4)

    /** The IPS package of the test case types, below the IPS package of the model. */
    public String testPackageName() {
        return "test";
    }

    /** The test case type of the premium computation. */
    public String testCaseTypeName() {
        return choose("BeitragsberechnungHausratTest", "PremiumComputationTest");
    }

    /**
     * The test case of the premium computation, in the products project (copied in the chapter
     * "Copying").
     */
    public String testCaseName() {
        return choose("HausratTest_1", "PremiumComputationTest1");
    }

    /** The field of the test case type class with the input contract. */
    public String testInputField() {
        return "input" + policyCmptTypeName();
    }

    /** The field of the test case type class with the expected contract. */
    public String testExpectedField() {
        return choose("erwartet", "expected") + policyCmptTypeName();
    }

    /**
     * The name of the test object of the contract in an assert: the name and the index of the
     * instance.
     */
    public String testObjectName() {
        return policyCmptTypeName() + "#0";
    }

    // ---------------------------------------------------------------- images

    /**
     * Whether the tutorial in this language has the image (the German and English tutorial differ a
     * bit).
     */
    public boolean hasImage(DocImage image) {
        return image.fileName(this) != null;
    }

    /** The file name (without extension) of the image in the tutorial repository. */
    public String imageName(DocImage image) {
        String name = image.fileName(this);
        if (name == null) {
            throw new IllegalArgumentException("The " + this + " tutorial has no image " + image);
        }
        return name;
    }

    /**
     * The folder of the image in the tutorial repository: every part of the tutorial has its own.
     */
    public String imagesFolder(DocImage image) {
        return choose(image.part().germanFolder, image.part().englishFolder);
    }

    // ---------------------------------------------------------------- partitioning of models
    // (tutorial part 6)

    /** The Java package of the line model project. */
    public String lineModelPackage() {
        return choose("org.faktorips.tutorial.hausratmodel", "org.faktorips.tutorial.homemodel");
    }

    /** The parts of the tutorial and their folders in the tutorial repository. */
    public enum Part {
        MODELING("modellierung-und-produktkonfiguration", "modeling-and-productconfiguration"),
        TABLES_AND_FORMULAS("verwendung-von-tabellen-und-formeln", "use-of-tables-and-formulas"),
        VALIDATION("validierung", "validation"),
        TESTING("testen-mit-faktor-ips", "testing-with-faktor-ips"),
        PARTITIONING("partitionierung-von-modellen", "partitioning-of-models"),
        FAQ("haeufig-gestellte-fragen", "frequently-asked-questions");

        private final String germanFolder;
        private final String englishFolder;

        Part(String germanFolder, String englishFolder) {
            this.germanFolder = germanFolder;
            this.englishFolder = englishFolder;
        }
    }
}
