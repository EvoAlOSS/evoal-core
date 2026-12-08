package de.evoal.languages.utils.converter;

import org.eclipse.xtext.common.services.DefaultTerminalConverters;
import org.eclipse.xtext.conversion.IValueConverter;
import org.eclipse.xtext.conversion.ValueConverter;

import de.evoal.languages.v202704.base.expressions.SiPrefix;

public class ValueConverterService extends DefaultTerminalConverters {
    /**
     * @return The converter of the target of an import, e.g. {@code 'a.b.c'}.
     */
    @ValueConverter(rule = "ImportTarget")
    public IValueConverter<String> ImportTarget() {
            return new StringStripperConverter();
    }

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
    @ValueConverter(rule = "SiPrefixRule")
    public IValueConverter<SiPrefix> SiPrefixRule() {
            return new SiPrefixConverter();
    }
}
