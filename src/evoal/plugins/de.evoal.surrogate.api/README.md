# Surrogate models (surrogate.api)

This plugin trains surrogate models from an MLL file (`.mll`, application `surrogate-training`,
`evoal run <file.mll>`, or the older script `bin/evoal-training.sh`), stores them in model files and
uses them as functions: as the
fitness function `surrogate` of a search and as the generator step `'trained-model'`. It provides
the use cases, the preparation steps, the goodness-of-fit measures and the resampling schemes. The
model types come from other plugins: `epsilon-svr`, `gaussian-process` and `gradient-boosting` of
surrogate.smile, `knn` of surrogate.knn, `identity`, `linear-regression` and
`polynomial-regression` of surrogate.simple, and `'multi-model'` of this plugin. The page
[Machine Learning Language](https://evoal.de/docs/user/dsl/machine-learning-language/) of the
documentation describes the language.

The DL modules are `de.evoal.surrogate.ml` (model types, measures), `de.evoal.surrogate.pipeline`
(steps, use case functions, resampling schemes) and `de.evoal.surrogate.optimisation` (fitness
function and initial population). Their comments are the reference for every type and attribute.

## Use cases

An MLL module has a learning task (`specify learning-task`: inputs, outputs, `learning from`, and
optionally `testing with`, `assessing with` and `serialise to`) and up to four use cases. A use
case that the module does not write out is derived from the learning task (`UseCaseDerivation`):

| Use case | Derived when | What it does |
|---|---|---|
| learning | always | `'execute'` of `'training-data-loader'`, `pipeline 'validation'`, `'assessment-data'` with `"training"`, `pipeline 'preparation'` and `'model-learner'`, then `'gof-calculator'()` and `'store-model'()` |
| predicting | always | `pipeline 'preparation'` and `'model-prediction'` |
| testing | `testing with [...]` | `'execute'` of `'test-data-loader'`, `pipeline 'validation'` and `'assessment-data'` with `"test"`, then `'gof-calculator'()` and `'store-model'()` |
| resampling | `assessing with [...]` | `'resample'(scheme, learning steps, assessment steps)` per scheme, then `'store-model'()` |

A standard step without `reads` or `writes` gets the features of the learning task, and left-out
attributes are derived from the module, e.g. `'training-files'` from `learning from`. The effective
use cases are logged. The sections `validation`, `preparation` and `gof` are optional.

`SurrogateMain` converts the module into a pipeline module with one function per use case
(`MLLModelConverter`) and runs learning, testing and resampling in this order. Before the first use
case, every data file that a loader step names has to exist (`DataFileCheck`), because a model of
a part of the data would be wrong without a message.

`evoal-lang` checks the use cases before a run (`use-case-checks.ts` of the language packages), for
example that learning and predicting run the same preparation steps through
`pipeline 'preparation'`. Its function `useCasesOf` knows the derived use cases, so a change of a
derived use case needs the same change in `UseCaseDerivation` and in `use-cases.ts`.

A training and a pipeline run record their provenance and write `citations.bib` with the
literature of the types and functions that the file uses, e.g. of the measures.

## Preparation

A preparation step (`'preparation-step'`, class `FittedPreparationComponent`) transforms the features
it names with parameters of each feature: `'min-max-normalisation'` (`minimum`, `maximum`) and
`'z-score-normalisation'` (`'μ'`, `'σ'`). The parameters are the optional array attributes of the
type.

- While learning, a step without stated parameters fits them on the training rows and records
  them (`FittedParameters`). Stated parameters are kept. Stating only some of them is an error.
- Predicting and testing never fit. After learning, `PredictionPipeline.executable` copies the
  predicting use case, fills in the fitted parameters and appends the inverses of the invertible
  steps (`'invertible-preparation-step'`) that name an output, in reverse order. The model file
  stores this prediction pipeline, so it is standalone: every prediction prepares the inputs,
  predicts and undoes the steps on the outputs.
- A prediction needs a value of every input of the model, in a search, in `'trained-model'` and in
  surrogate.adaption. An input without a value is an error that names the model and the input, for
  every model type, and is not read as 0.0.
- An input or an output of a training row and an input of a prediction must be a finite number after
  the preparation steps, for every model type. `'model-learner'` and every prediction stop with an
  error that names the model, the feature and the value, and adds that the value may be a result of
  the data preparation, such as the logarithm of 0. A prediction checks the inputs where the model
  gets them: in `'model-prediction'`, in the implicit pipeline of a foreign ONNX model and in
  `PredictionPipeline.prepare`, whose prepared inputs the goodness of fit of prediction intervals
  and surrogate.adaption use.
- A step whose parameters learning did not fit stops the training before the model is learned,
  and a model file with such a step is rejected when it is loaded.
- `@InvertibleOnOutputs`: a step that cannot be undone must not transform an output.

## Goodness of fit

`specify gof` lists the calculators. The measures (`GoodnessOfFitMeasure`) compare the predictions
with the actual values of the assessed data set: the training rows that `'assessment-data'`
recorded while learning, the test rows while testing and the held-out rows of a resampling scheme.

| Measure | Value |
|---|---|
| `rmse()` | root mean squared error |
| `'R²'()` | coefficient of determination, 1 − Σ(y − ŷ)² / Σ(y − ȳ)² |
| `rrse('reference-mean.assessment')` | root relative squared error with the mean of the assessed rows, √(1 − R²) |
| `rrse('reference-mean.training')` | root relative squared error with the mean of the training rows (Witten, Frank and Hall) |
| `picp()` | prediction interval coverage probability |
| `mpiw()` | mean prediction interval width |

A measure that is undefined on a data set, e.g. R² and rrse for equal values or picp and mpiw for a
model without a prediction interval, is not written, and a warning names it. Other calculators
(`SurrogateInformationCalculator`), such as the densities of surrogate.adaption, describe the
training rows and run only while learning.

`'store-model'()` writes one entry per output and measure into the model file, named by the
qualified measure, e.g. `de.evoal.surrogate.ml.rmse` or `de.evoal.surrogate.ml.rrse(training)`, with
the value of each data set. If the learning task names a goodness-of-fit file
(`serialise to "model.pson" and "gof.json"`), the values are written to it as JSON as well.

## Resampling

A resampling scheme estimates the prediction error from the training data alone. The schemes are
named in `assessing with [...]` of the learning task or called with `'resample'` in a written-out
resampling use case, the only place where it can be called. Each scheme is used at most once,
because its name is the name of its data set.

- `'k-fold-cross-validation'` (`'k'` folds), `'leave-one-out-cross-validation'` and `'bootstrap'`
  (out-of-bag rows of `repetitions` samples).
- `'block-cross-validation'` with blocks of rows: `'k-means-blocks'`, `'grid-blocks'` (regions of
  the input space) or `'given-blocks'` (the values of a feature of the data).

`ResampleFunction` loads the training data as `'training-data-loader'` loaded it and, for each part,
in an interpreter state of its own, runs the learning steps on the training rows and the assessment
steps on the held-out rows, and assesses the held-out rows with the measures of `specify gof`. The
data set of a scheme holds per output and measure the mean and standard deviation of the parts, the
pooled value (the measure on the held-out rows of all parts together) and the values of the parts.
The final model and its other values do not change. The splits use the random stream
`de.evoal.surrogate.pipeline.resample/<scheme>@<path of the instance>` of the run (`core:seed`). A
scheme or a block definition that is a constant has the path of the place that uses it, so it draws the
same numbers as one that is written there.

## Model files

The extension of the model file selects the format, in any case: `.pson` (JSON with the
configuration and state of the model) or `.onnx` (the model as an ONNX graph). A file name without
an extension is rejected, missing folders are created, and the path may contain spaces.

- Both formats store the model information (`SurrogateConfiguration`): the inputs and outputs,
  the feature information such as the goodness of fit, the prediction pipeline and the DL types of
  the training, whose literature a run that uses the model cites. An ONNX file stores it as JSON
  in the metadata of the model (`ONNXModelStorage.CONFIGURATION_KEY`).
- An ONNX file without this metadata is a foreign model (`general-onnx`): it predicts without a
  prediction pipeline. Its graph needs an input per input feature and an output per output feature,
  named after the feature.
- `ModelStorage.readFeatureNames()` reads the inputs and outputs without loading the model. The
  fitness function `surrogate` and the step `'trained-model'` load the model with the features of
  the file in its order: `'input-space'` and `'output-space'` (or `reads` and `writes`) name exactly
  these features, in any order.
- `'multi-model'` holds one model per group of outputs (`'model-part'`) in one PSON file, each part
  as PSON state if it can, otherwise as its ONNX model.
- A model file names the format revision of its model type (`formatRevision`): a PSON file next to
  `name`, for a `'multi-model'` once per PSON part, and an ONNX file in its model information. A
  file without it has the revision 1, as every model file written before the files named their
  revision. A reader checks the revision before it reads the state, the reader of a `'multi-model'`
  also the revisions of its PSON parts. A model file of an older or newer format revision than the
  reader reads stops with an error that names the file, the model type, the revision of the file
  and the revisions that the reader reads, and asks to train the model again, followed by the advice
  of the reader for the revision (`adviceForRevision`), if it has one. A revision that is no
  integer stops with an error that names the file, for a part also the part. A foreign ONNX model
  has no revision.

## Using a model in a search

The fitness function `surrogate` of `de.evoal.surrogate.optimisation` predicts the outputs of a
candidate with a model file. The initial population `'training-population'` draws candidates from
training data, its `'training-file'` or the file of `--training-data <file>` of `evoal run`
(`-Bsurrogate:training-data-file=<file>`). It
reads only the search variables, so the data does not need the outputs.

## Extension points

A plugin adds a model type with:

1. a DL type that extends `surrogate` of `de.evoal.surrogate.ml`, or for a model that predicts
   outputs of at least cardinal scale `regression`, or `'single-output-regression'` if it predicts
   exactly one output,
2. a learner, the bean `<qualified type name>-learner` (`ModelLearner`, usually a subclass of
   `AbstractModelLearner`), that collects the rows (`add`) and returns the trained
   `ModelFunction`,
3. a writer and a reader per format, the beans `<qualified type name>-writer-<extension>` and
   `<qualified type name>-reader-<extension>`. `AbstractPSONWriter` and `AbstractPSONReader` store the
   state of the model as parameters, `AbstractONNXWriter` builds the ONNX graph
   (`toConfiguration`) and `AbstractONNXReader` usually needs no code of its own. A PSON reader
   implements `read(int revision)`, since `load()` is final and checks the format revision first, and
   gets the parameters with `readStateEntry`, whose error names the model file and the entry if the
   entry is missing or has the wrong type. The writer and the reader of a model type declare the
   same `getFormatRevision()`, PSON and ONNX alike. A reader implements the raw `ModelReader`, since CDI does not
   find a bean by name whose type has concrete type arguments. `ModelLearnerComponent` rejects a
   format without a writer before the training, and the message names the formats of the type.
4. a frozen model file (PSON or ONNX) of the current format revision in the test resources and a
   unit test of the reader that loads it and compares its predictions with stored values (for
   example `KNNPSONTest` of surrogate.knn and `GradientBoostingONNXReaderTest` of surrogate.smile).

A model type raises its format revision (`getFormatRevision()` of its writer, declared by
`AbstractModelWriter`, and of its reader, both overridden together) when the entries of its state,
their types or their meaning change, or for ONNX the inputs and outputs of its graph or their
meaning, so that an older file stops with an error instead of loading as a wrong model. The frozen
file of the old revision stays, the new revision gets a new frozen file, and the test of the old
file then expects the error (or the reader still reads the old revision,
`getReadableFormatRevisions()`). `adviceForRevision` of the reader can add to the error what the
model needs since the change, e.g. a preparation step. The frozen file is never regenerated: a failing test of it means
that the format changed. The references of the regressions cannot guard the format, since they
are regenerated with the code, but a changed `state` in a model file reference is the sign to
check whether the revision has to rise.

A model function can implement `PredictiveStandardDeviation` or `PredictionInterval`, which
surrogate.adaption and the measures `picp` and `mpiw` use. A plugin adds a calculator of
`specify gof` as a function of its DL module whose class extends `SurrogateInformationCalculator`.

The packages `de.evoal.surrogate.api.*` are exported. `GoodnessOfFitMeasure`,
`FittedPreparationComponent` and the resampling schemes are in `de.evoal.surrogate.main.*`, which
is not exported, so a plugin cannot extend them yet.
