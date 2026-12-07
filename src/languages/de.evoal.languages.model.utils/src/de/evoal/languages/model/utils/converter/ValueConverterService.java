package de.evoal.languages.model.utils.converter;

import org.eclipse.xtext.common.services.DefaultTerminalConverters;
import org.eclipse.xtext.conversion.IValueConverter;
import org.eclipse.xtext.conversion.ValueConverter;

import de.evoal.languages.v202704.base.expressions.Factor;

public class ValueConverterService extends DefaultTerminalConverters {
    @ValueConverter(rule = "StringOrId")
    public IValueConverter<String> StringOrId() {
            return new StringStripperConverter();
    }

    @ValueConverter(rule = "QualifiedName")
    public IValueConverter<String> QualifiedName() {
            return new QualifiedNameConverter();
    }

    /**
     * @return The converter of the SI prefix after a number, e.g. the {@code k} of {@code 2.5k}.
     */
    @ValueConverter(rule = "SiPrefix")
    public IValueConverter<Factor> SiPrefix() {
            return new SiPrefixConverter();
    }
}
