# ARFF files (core.arff)

The plugin reads and writes ARFF files, the format of [Weka](https://ml.cms.waikato.ac.nz/weka/),
and derives a DDL module from the attributes of an ARFF file. The user documentation is the page
[ARFF](https://evoal.de/docs/user/arff/) on evoal.de.

## Applications

| Application | Command | Parameters |
| ----------- | ------- | ---------- |
| `extract-data-definition-from-arff` | `evoal arff-to-ddl <input.arff> <output.ddl> [options] [-- <-B arguments>]` | `arff:input`, `arff:output` |
| `convert-arff` | `evoal convert-arff <input.arff> <specification.ddl> <output.json\|.csv\|.arff> [options] [-- <-B arguments>]` | `arff:input`, `arff:ddl-specification`, `arff:output` |

The commands take the options of every run of `evoal` (`--folder`, `--seed`, `--logging`, `--jvm`, ...,
see the README of `de.evoal.core.main`). The older scripts `bin/evoal-arff-to-ddl.sh <execution-folder>
<input.arff> <output.ddl> [EvoAl parameters]` and `bin/evoal-convert-arff.sh <execution-folder>
<input.arff> <specification.ddl> <output> [EvoAl parameters]` are wrappers of these commands.

- `extract-data-definition-from-arff` writes a DDL module named after the relation. A numeric
  attribute becomes `cardinal real data`, a nominal attribute with the values `false` and `true`
  (in any case) `nominal boolean data`, another nominal or a string attribute
  `nominal string data`. The scale types are not inferred from the data, they are a starting
  point to review, as are strings that are the literals of an enum (`data … of enum …`). A date
  or relational attribute and a name with `'` or `\` stop the run without a DDL file.
- `convert-arff` loads and validates the DDL file with its imports, like every configuration
  file (`DataDescriptionModuleLoader` of core.main). An error ends the run with exit code 3. It
  converts the data that the DDL describes, and the extension of the output file selects the
  format.
- Both write the record of their run to `provenance/<output file name>` in the execution folder,
  with a `citations.bib` that cites EvoAl and Weka.

## Reading and writing

The beans `arff-eObject-reader` and `arff-eObject-writer` read and write every file whose name
ends with `.arff` or `.arff.gz` (in any case, `.gz` is compressed), wherever EvoAl reads or
writes data, e.g. `learning from [ "data.arff" ]` in a learning task.

| Feature | Attribute that the reader reads | Attribute that the writer writes |
| ------- | ------------------------------- | -------------------------------- |
| `double`, `float` | numeric | numeric |
| `int`, `long`, `short`, `byte` | numeric with whole numbers in the range of the type | numeric |
| `boolean` | nominal with the values `false` and `true` (in any case) | nominal `{false,true}` |
| `string` | nominal or string | string |
| enum (`data … of enum …`) | nominal or string with the names of literals | nominal with the literals of the enum |

- Every feature of the space needs an attribute of its name, other attributes are skipped.
- A missing value `?` leaves the feature unset, and an unset feature is written as `?`. Weka
  stores a missing value as NaN, so a real NaN is written as `?` and read back as missing.
- Weka holds every number as a `double`, so a `long` beyond 2^53 does not keep all its digits.
- A `nominal string` feature becomes a string attribute, the writer does not know its values.
  Features of other types, such as instances of an Ecore model, cannot be written.
- The relation of a written file is named after the file without `.arff` and `.gz`.

## Weka

The plugin uses `weka-stable` 3.8.6 (GPL-3.0-or-later, see the release `NOTICE`) and cites
Frank, Hall and Witten 2016 (`META-INF/evoal/credits.json`). The release ships only the
`weka-stable` jar without its transitive libraries. Reading with `ArffLoader` and writing the
header with `Instances.toString()` work without them, but Weka's `ArffSaver` does not, so the
writer writes the rows itself. The reader opens the file itself and gives Weka the stream,
because Weka's `setFile` replaces `${...}` in a path with environment values and falls back to
the classpath.

## Example

`src/main/examples/core.arff-conversion` derives a DDL module, converts an ARFF file with
missing values to JSON, CSV and ARFF, and trains a model directly on the ARFF file.
