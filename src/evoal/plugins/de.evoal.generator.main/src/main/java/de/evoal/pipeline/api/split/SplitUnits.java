package de.evoal.pipeline.api.split;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.NonNull;

import org.eclipse.emf.common.util.Enumerator;
import org.eclipse.emf.ecore.EStructuralFeature;

import de.evoal.models.core.ecore.TypedEObject;

/**
 * The units of a split and their strata. A unit is a group of rows with the same value of the data of the groups,
 *   or a single row if the split has no groups. The units are numbered in the order of their first row, and so are
 *   the strata, in the order of their first unit. Without data of the strata, all units are in one stratum.
 */
public final class SplitUnits {
    /**
     * The row of each unit that the unit starts with, counted from 0.
     */
    private final List<Integer> firstRows;

    /**
     * Whether the units are groups and not single rows.
     */
    private final boolean isGrouped;

    /**
     * The stratum of each unit.
     */
    private final List<Integer> strataOfUnits;

    /**
     * The values of the strata, in their order.
     */
    private final List<Object> strataValues;

    /**
     * The unit of each row.
     */
    private final int[] unitsOfRows;

    private SplitUnits(final int[] unitsOfRows, final List<Integer> firstRows, final List<Integer> strataOfUnits,
                       final List<Object> strataValues, final boolean isGrouped) {
        this.unitsOfRows = unitsOfRows;
        this.firstRows = firstRows;
        this.strataOfUnits = strataOfUnits;
        this.strataValues = strataValues;
        this.isGrouped = isGrouped;
    }

    /**
     * @return The stratum for messages, its value and its first row, e.g. {@code the stratum 'b' (first row 4)}.
     */
    public String describeStratum(final int stratum) {
        final Object value = strataValues.get(stratum);
        final int unit = strataOfUnits.indexOf(stratum);
        final int firstRow = firstRows.get(unit) + 1;

        return "the stratum " + textOf(value) + " (first row " + firstRow + ")";
    }

    /**
     * @return The data of the name in the rows, {@code null} for no name or no rows.
     * @throws IllegalArgumentException if the rows have no such data.
     */
    private static EStructuralFeature featureOf(final List<TypedEObject> rows, final String data) {
        if(data == null || rows.isEmpty()) {
            return null;
        }

        final EStructuralFeature feature = rows.getFirst()
                                               .eClass()
                                               .getEStructuralFeature(data);
        if(feature == null) {
            throw new IllegalArgumentException("The rows have no data '" + data + "'.");
        }

        return feature;
    }

    /**
     * @return Whether the units are groups and not single rows.
     */
    public boolean isGrouped() {
        return isGrouped;
    }

    /**
     * @return The number of strata, at least 1 if there are units.
     */
    public int numberOfStrata() {
        return strataValues.size();
    }

    /**
     * @return The number of units.
     */
    public int numberOfUnits() {
        return firstRows.size();
    }

    /**
     * Finds the units of the rows and their strata.
     *
     * @param rows The rows, in the order of the stream.
     * @param scheme The name of the scheme, for messages, e.g. {@code random-split}.
     * @param groups The name of the data of the groups, {@code null} if each row is a unit.
     * @param strata The name of the data of the strata, {@code null} if all units are in one stratum.
     * @return The units.
     * @throws IllegalArgumentException if a row has no value of the data of the groups or of the strata, or the
     *   rows of a group have two strata. The message names the row, the group and the values.
     */
    public static SplitUnits of(final @NonNull List<TypedEObject> rows, final @NonNull String scheme,
                                final String groups, final String strata) {
        final EStructuralFeature groupData = featureOf(rows, groups);
        final EStructuralFeature strataData = featureOf(rows, strata);
        final int[] unitsOfRows = new int[rows.size()];
        final List<Integer> firstRows = new ArrayList<>();
        final List<Integer> strataOfUnits = new ArrayList<>();
        final List<Object> strataValues = new ArrayList<>();
        final Map<Object, Integer> units = new HashMap<>();
        final Map<Object, Integer> strataNumbers = new HashMap<>();

        for(int row = 0; row < rows.size(); ++row) {
            final TypedEObject object = rows.get(row);
            final Object group = groupData == null ? row : valueOf(object, row, groupData, scheme, "groups");
            final Object stratum = strataData == null ? "" : valueOf(object, row, strataData, scheme, "strata");
            final Integer known = units.get(group);
            if(known != null) {
                final Object stratumOfGroup = strataValues.get(strataOfUnits.get(known));
                if(!stratumOfGroup.equals(stratum)) {
                    final int firstRow = firstRows.get(known) + 1;
                    final String message = "The group " + textOf(group) + " of the data '" + groupData.getName()
                                           + "' has rows of two strata of the data '" + strataData.getName()
                                           + "' in '" + scheme + "': " + textOf(stratumOfGroup) + " (row "
                                           + firstRow + ") and " + textOf(stratum) + " (row " + (row + 1)
                                           + "). All rows of a group need the same stratum.";
                    throw new IllegalArgumentException(message);
                }

                unitsOfRows[row] = known;
                continue;
            }

            Integer stratumNumber = strataNumbers.get(stratum);
            if(stratumNumber == null) {
                stratumNumber = strataValues.size();
                strataNumbers.put(stratum, stratumNumber);
                strataValues.add(stratum);
            }

            final int unit = firstRows.size();
            units.put(group, unit);
            firstRows.add(row);
            strataOfUnits.add(stratumNumber);
            unitsOfRows[row] = unit;
        }

        return new SplitUnits(unitsOfRows, firstRows, strataOfUnits, strataValues, groupData != null);
    }

    /**
     * @return The stratum of the unit.
     */
    public int stratumOf(final int unit) {
        return strataOfUnits.get(unit);
    }

    /**
     * @return The value as a message shows it, e.g. {@code 'b'}: the name of an enum literal and the text of any
     *   other value.
     */
    private static String textOf(final Object value) {
        final String text = value instanceof Enumerator literal ? literal.getName() : String.valueOf(value);

        return "'" + text + "'";
    }

    /**
     * @return The unit of the row.
     */
    public int unitOf(final int row) {
        return unitsOfRows[row];
    }

    /**
     * @return The units of every stratum, in the order of the units.
     */
    public List<List<Integer>> unitsOfStrata() {
        final List<List<Integer>> result = new ArrayList<>();
        for(int stratum = 0; stratum < numberOfStrata(); ++stratum) {
            result.add(new ArrayList<>());
        }
        for(int unit = 0; unit < numberOfUnits(); ++unit) {
            final int stratum = strataOfUnits.get(unit);
            result.get(stratum)
                  .add(unit);
        }

        return Collections.unmodifiableList(result);
    }

    /**
     * @param count A number of units.
     * @return The number with the name of the units, e.g. {@code 1 group} or {@code 3 rows}.
     */
    public String unitsText(final long count) {
        final String unit = isGrouped ? "group" : "row";
        final String plural = count == 1 ? "" : "s";

        return count + " " + unit + plural;
    }

    /**
     * @return The value of the data in the row.
     * @throws IllegalArgumentException if the row has no value of it.
     */
    private static Object valueOf(final TypedEObject object, final int row, final EStructuralFeature data,
                                  final String scheme, final String attribute) {
        if(!object.eIsSet(data)) {
            throw new IllegalArgumentException("The row " + (row + 1) + " has no value of the data '"
                                               + data.getName() + "', which '" + attribute + "' of '" + scheme
                                               + "' names. Every row needs one.");
        }

        return object.eGet(data);
    }
}
