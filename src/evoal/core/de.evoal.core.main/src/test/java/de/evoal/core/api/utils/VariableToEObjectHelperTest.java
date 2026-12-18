package de.evoal.core.api.utils;

import java.util.List;
import java.util.stream.StreamSupport;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EEnum;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.EcorePackage;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.evoal.core.junit.dsl.LanguageHelper;
import de.evoal.languages.v202704.base.definitions.EnumDefinition;
import de.evoal.languages.v202704.ddl.DataDescriptionModule;
import de.evoal.models.core.ecore.Space;
import de.evoal.models.core.ecore.TypedEObject;

import de.evoal.core.api.dynamic.DynamicEClassProvider;
import de.evoal.core.api.dynamic.EClassProvider;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
public class VariableToEObjectHelperTest {
    @Mock
    private AttributeHelper attributeHelper;

    @InjectMocks
    private VariableToEObjectHelper helper;

    /** Search space consisting of {@code x:0} and {@code x:1}. */
    private Space searchSpace;

    private EStructuralFeature x0;

    private EStructuralFeature x1;

    private EStructuralFeature y0;

    private static EAttribute createAttribute(final EClass eClass, final String name) {
        final EAttribute attribute = EcoreFactory.eINSTANCE.createEAttribute();
        attribute.setName(name);
        attribute.setEType(EcorePackage.Literals.EDOUBLE);
        eClass.getEStructuralFeatures().add(attribute);

        return attribute;
    }

    @BeforeEach
    public void setUp() {
        final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
        eClass.setName("Individual");

        // EMF requires dynamic classes to be contained in a package
        final EPackage ePackage = EcoreFactory.eINSTANCE.createEPackage();
        ePackage.setName("test");
        ePackage.setNsURI("http://www.evoal.de/test/variable-to-eobject");
        ePackage.getEClassifiers().add(eClass);
        x0 = createAttribute(eClass, "x:0");
        x1 = createAttribute(eClass, "x:1");
        y0 = createAttribute(eClass, "y:0");

        searchSpace = new Space(eClass).subSpace(List.of(x0, x1));
    }

    private EObject variable(final EStructuralFeature feature, final Object value) {
        final EObject variable = mock(EObject.class);
        doReturn(feature).when(attributeHelper).lookup(variable, "var");
        doReturn(value).when(attributeHelper).lookup(variable, "val");

        return variable;
    }

    @Nested
    @DisplayName("given a search space of the double features x:0 and x:1")
    public class GivenASearchSpace {
        @Test
        public void theObjectHasTheValuesOfAllVariables() {
            // given
            final List<EObject> variables = List.of(variable(x0, 1.0), variable(x1, 0.0));

            // when
            final TypedEObject result = helper.fromVariables(variables, searchSpace);

            // then
            Assertions.assertEquals(1.0, result.eGet(x0));
            Assertions.assertEquals(0.0, result.eGet(x1));
        }

        @Test
        public void aMissingVariableIsRejectedWithItsName() {
            // given
            final List<EObject> variables = List.of(variable(x0, 1.0), variable(y0, 5.0));

            // when
            final IllegalArgumentException e = Assertions.assertThrows(
                    IllegalArgumentException.class,
                    () -> helper.fromVariables(variables, searchSpace));

            // then
            Assertions.assertTrue(e.getMessage().contains("x:1"), e.getMessage());
        }

        @Test
        public void aVariableOutsideOfTheSpaceIsIgnored() {
            // given
            final List<EObject> variables = List.of(variable(x0, 1.0), variable(x1, 5.0), variable(y0, 5.0));

            // when
            final TypedEObject result = helper.fromVariables(variables, searchSpace);

            // then
            Assertions.assertEquals(1.0, result.eGet(x0));
            Assertions.assertEquals(5.0, result.eGet(x1));
        }

        @Test
        public void integerValuesGetTheTypeOfTheFeature() {
            // given
            final List<EObject> variables = List.of(variable(x0, 1), variable(x1, 2L));

            // when
            final TypedEObject result = helper.fromVariables(variables, searchSpace);

            // then
            Assertions.assertEquals(Double.valueOf(1.0), result.eGet(x0));
            Assertions.assertEquals(Double.valueOf(2.0), result.eGet(x1));
        }
    }

    @Nested
    @DisplayName("given a space of the enum feature c")
    public class GivenAnEnumSpace {
        private static final String REJECTION =
                "Invalid value for variable 'c': Expected a literal of enum 'colour' but got ";

        private final DataDescriptionModule module = LanguageHelper.parse("test.ddl", """
                module test {
                    types:
                        nominal enum 'colour' ( red, green );
                        nominal enum 'paint' ( red, green );
                    data:
                        data 'c' of enum 'colour';
                }
                """);

        private final Space space = new Space(new EClassProvider(new DynamicEClassProvider()).eClassFor(module));

        private final EStructuralFeature c = space.find("c").orElseThrow();

        private Object literal(final String enumName, final String name) {
            final Iterable<EObject> contents = module::eAllContents;

            return StreamSupport.stream(contents.spliterator(), false)
                                .filter(EnumDefinition.class::isInstance)
                                .map(EnumDefinition.class::cast)
                                .filter(definition -> enumName.equals(definition.getName()))
                                .flatMap(definition -> definition.getLiterals().stream())
                                .filter(literal -> name.equals(literal.getName()))
                                .findFirst()
                                .orElseThrow();
        }

        @Test
        public void aLiteralOfTheEnumIsItsValue() {
            // given
            final Object green = literal("colour", "green");
            final List<EObject> variables = List.of(variable(c, green));

            // when
            final TypedEObject result = helper.fromVariables(variables, space);

            // then
            final EEnum type = (EEnum) c.getEType();
            Assertions.assertSame(type.getEEnumLiteral("green"), result.eGet(c));
        }

        /**
         * @return The message that rejects the value for the enum.
         */
        private String rejectionOf(final Object value) {
            final List<EObject> variables = List.of(variable(c, value));
            final Exception e = Assertions.assertThrows(IllegalArgumentException.class,
                                                        () -> helper.fromVariables(variables, space));

            return e.getMessage();
        }

        @Test
        public void aLiteralOfAnotherEnumIsRejected() {
            // given
            final Object red = literal("paint", "red");

            // when
            final String message = rejectionOf(red);

            // then
            Assertions.assertEquals(REJECTION + "'paint.red'.", message);
        }

        @Test
        public void aNumberIsRejected() {
            // when
            final String message = rejectionOf(1);

            // then
            Assertions.assertEquals(REJECTION + "'1'.", message);
        }

        @Test
        public void aStringIsRejected() {
            // when
            final String message = rejectionOf("red");

            // then
            Assertions.assertEquals(REJECTION + "'red'.", message);
        }
    }

    @Nested
    @DisplayName("given a space of the int feature n")
    public class GivenAnIntSpace {
        @Test
        public void aValueThatWouldLoseItsFractionIsRejected() {
            // given
            final EClass eClass = EcoreFactory.eINSTANCE.createEClass();
            EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(eClass);
            final EAttribute n = createAttribute(eClass, "n");
            n.setEType(EcorePackage.Literals.EINT);
            final Space space = new Space(eClass);
            final List<EObject> variables = List.of(variable(n, 0.5));

            // when
            final IllegalArgumentException e = Assertions.assertThrows(IllegalArgumentException.class,
                                                                       () -> helper.fromVariables(variables, space));

            // then
            Assertions.assertTrue(e.getMessage().contains("'n'"), e.getMessage());
        }
    }
}
