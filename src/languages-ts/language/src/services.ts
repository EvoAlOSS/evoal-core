import {
    createDefaultCoreModule,
    createDefaultSharedCoreModule,
    DocumentState,
    inject,
    WorkspaceCache,
    type DefaultSharedCoreModuleContext,
    type LangiumCoreServices,
    type LangiumGeneratedCoreServices,
    type LangiumSharedCoreServices,
    type Module,
    type PartialLangiumCoreServices,
    type PartialLangiumSharedCoreServices
} from 'langium';
import {
    createDefaultModule,
    createDefaultSharedModule,
    type DefaultSharedModuleContext,
    type LangiumServices,
    type LangiumSharedServices,
    type PartialLangiumServices,
    type PartialLangiumSharedServices
} from 'langium/lsp';

import { AnnotationChecks, registerAnnotationChecks } from './checks/annotation-checks.js';
import { registerCharacterChecks } from './checks/character-checks.js';
import { registerConstantChecks } from './checks/constant-checks.js';
import { registerConstantNameChecks } from './checks/constant-name-checks.js';
import { registerConstantUseChecks } from './checks/constant-use-checks.js';
import { registerConstraintChecks } from './checks/constraint-checks.js';
import { registerDataFileChecks } from './checks/data-file-checks.js';
import { registerDataReferenceChecks } from './checks/data-reference-checks.js';
import { registerEcoreTypeChecks } from './checks/ecore-type-checks.js';
import { registerExecuteChecks } from './checks/execute-checks.js';
import { registerFileNameChecks } from './checks/file-name-checks.js';
import { registerFitnessComponentChecks } from './checks/fitness-component-checks.js';
import { registerModelFileChecks } from './checks/model-file-checks.js';
import { registerPipelineValueChecks } from './checks/pipeline-value-checks.js';
import { registerPredictiveErrorChecks } from './checks/predictive-error-checks.js';
import { registerProblemChecks } from './checks/problem-checks.js';
import { registerSectionChecks } from './checks/section-checks.js';
import { registerStatisticsWriterChecks } from './checks/statistics-writer-checks.js';
import { registerTypeCheckers } from './checks/type-checkers.js';
import { registerTypeRestrictionChecks } from './checks/type-restriction-checks.js';
import { registerStepDataChecks } from './checks/types/learning-task-features.js';
import { registerSurrogateAdaptionChecks } from './checks/types/surrogate-adaption.js';
import { registerUseCaseChecks } from './checks/use-case-checks.js';
import { registerWriteChecks } from './checks/write-checks.js';
import { EvoalCodeActionProvider } from './code-actions.js';
import { EvoalCompletionProvider } from './completion-provider.js';
import type { DefinitionSource } from './definition-source.js';
import { EvoalDocumentBuilder } from './document-builder.js';
import { EvoalDocumentFactory } from './document-factory.js';
import { EvoalDocumentValidator } from './document-validator.js';
import type { ConstantDefinition } from './generated/ast.js';
import {
    DataDescriptionLanguageGeneratedModule,
    DefinitionLanguageGeneratedModule,
    EvoalGeneratedSharedModule,
    GeneratorDSLGeneratedModule,
    MachineLearningLanguageGeneratedModule,
    OptimisationLanguageGeneratedModule
} from './generated/module.js';
import { ImportedModules } from './imports.js';
import { ConstantEvaluator } from './interpreter/constant-evaluator.js';
import type { Evaluation } from './interpreter/evaluation.js';
import { EvoalLspLanguageServer } from './language-server.js';
import { EvoalScopeComputation } from './names.js';
import { EvoalScopeProvider } from './scope-provider.js';
import { registerTypeChecks, TypeChecks } from './types/type-checks.js';
import { EvoalValidator, registerValidationChecks } from './validator.js';
import { EvoalValueConverter } from './value-converter.js';

/**
 * The services that the languages share besides Langium's.
 */
export interface EvoalAddedSharedServices {
    imports: {
        ImportedModules: ImportedModules;
    };
    workspace: {
        DocumentBuilder: EvoalDocumentBuilder;
    };
}

/**
 * The services that the languages share.
 */
export type EvoalSharedServices = LangiumSharedCoreServices & EvoalAddedSharedServices;

/**
 * The services that the languages share in a language server.
 */
export type EvoalLspSharedServices = LangiumSharedServices & EvoalAddedSharedServices;

/**
 * The services of the five languages and the services they share.
 */
export interface EvoalServices<S extends EvoalSharedServices = EvoalSharedServices,
                               L extends LangiumCoreServices = LangiumCoreServices> {
    shared: S;
    definitionLanguage: L;
    dataDescriptionLanguage: L;
    optimisationLanguage: L;
    generatorLanguage: L;
    machineLearningLanguage: L;
}

/**
 * The services of the five languages and the services they share in a language server.
 */
export type EvoalLspServices = EvoalServices<EvoalLspSharedServices, LangiumServices>;

/**
 * The access to the files and where the files of imported modules come from.
 */
export interface EvoalServicesContext extends DefaultSharedCoreModuleContext {
    /** Where the files of imported modules come from. Without it, no import is found. */
    definitionSource?: DefinitionSource;
}

/**
 * The connection to the client, the access to the files and where the files of imported modules
 *   come from.
 */
export interface EvoalLspServicesContext extends DefaultSharedModuleContext {
    /** Where the files of imported modules come from. Without it, no import is found. */
    definitionSource?: DefinitionSource;
}

/**
 * Creates the services of the languages and registers them with their file extensions.
 *
 * @param context The access to the files, e.g. Langium's `EmptyFileSystem`, and the definition
 *   source.
 */
export function createEvoalServices(context: EvoalServicesContext): EvoalServices {
    const shared = inject(createDefaultSharedCoreModule(context), EvoalGeneratedSharedModule, sharedModuleOf(context));
    const languageModule = languageModuleOf(shared);

    return createLanguages(shared, generatedModule => {
        const defaultModule = createDefaultCoreModule({ shared });

        return inject(defaultModule, generatedModule, languageModule);
    });
}

/**
 * The shared services of a language server that replace Langium's: the language server, which announces the kinds of
 *   the code actions.
 */
const LSP_SHARED_MODULE: Module<EvoalLspSharedServices, PartialLangiumSharedServices> = {
    lsp: {
        LanguageServer: services => new EvoalLspLanguageServer(services)
    }
};

/**
 * Creates the services of the languages for a language server and registers them with their file
 *   extensions. Completion adds the quotes that a name needs and proposes only names that link. A
 *   code action adds the 'memory-model' writer to the run of an OL module (`EvoalCodeActionProvider`,
 *   kind `refactor.rewrite.evoal.memory-model`), and the language server announces the kind in its
 *   capabilities (`EvoalLspLanguageServer`). Rename is switched off, since it does not handle
 *   qualified names yet.
 *
 * @param context The connection to the client, the access to the files and the definition source.
 * @param module Services of the language server that replace those of Langium and of the languages,
 *   e.g. a workspace manager that reads the settings of the editor. A language server of its own
 *   extends `EvoalLspLanguageServer`, so that it announces the kinds of the code actions.
 */
export function createEvoalLspServices(context: EvoalLspServicesContext,
                                       module: Module<EvoalLspSharedServices, PartialLangiumSharedServices> = {})
                                       : EvoalLspServices {
    const shared = inject(createDefaultSharedModule(context),
                          EvoalGeneratedSharedModule,
                          sharedModuleOf(context),
                          LSP_SHARED_MODULE,
                          module);
    const languageModule: Module<LangiumServices, PartialLangiumServices> = {
        ...languageModuleOf(shared),
        lsp: {
            CodeActionProvider: services => new EvoalCodeActionProvider(services),
            CompletionProvider: services => new EvoalCompletionProvider(services),
            RenameProvider: () => undefined
        }
    };

    return createLanguages(shared, generatedModule => {
        const defaultModule = createDefaultModule({ shared });

        return inject(defaultModule, generatedModule, languageModule);
    });
}

/**
 * Creates the services of each language, registers its checks and registers it with its file
 *   extensions.
 *
 * @param shared The shared services.
 * @param createLanguage Creates the services of a language from its generated module.
 */
function createLanguages<S extends EvoalSharedServices, L extends LangiumCoreServices>(
    shared: S,
    createLanguage: (generatedModule: Module<LangiumCoreServices, LangiumGeneratedCoreServices>) => L
): EvoalServices<S, L> {
    // the names of the documents link in this phase again, so the values from before can be outdated
    const constants = new WorkspaceCache<ConstantDefinition, Evaluation>(shared, DocumentState.IndexedReferences);
    const evaluator = new ConstantEvaluator(constants);
    const typeChecks = new TypeChecks(evaluator);
    const createRegistered = (generatedModule: Module<LangiumCoreServices, LangiumGeneratedCoreServices>) => {
        const language = createLanguage(generatedModule);
        const validator = new EvoalValidator(language, shared.imports.ImportedModules);
        registerValidationChecks(language, validator);
        registerTypeChecks(language, typeChecks);
        const annotationChecks = new AnnotationChecks(language,
                                                      shared.imports.ImportedModules,
                                                      evaluator,
                                                      typeChecks);
        registerAnnotationChecks(language, annotationChecks);
        registerCharacterChecks(language);
        registerConstantChecks(language, evaluator, typeChecks);
        registerConstantNameChecks(language, shared.imports.ImportedModules);
        registerConstantUseChecks(language, annotationChecks);
        registerConstraintChecks(language, shared.imports.ImportedModules, typeChecks);
        registerDataFileChecks(language);
        registerDataReferenceChecks(language, shared.imports.ImportedModules, typeChecks);
        registerEcoreTypeChecks(language);
        registerExecuteChecks(language);
        registerFileNameChecks(language);
        registerFitnessComponentChecks(language);
        registerModelFileChecks(language);
        registerPipelineValueChecks(language);
        registerPredictiveErrorChecks(language);
        registerProblemChecks(language, evaluator);
        registerSectionChecks(language);
        registerStatisticsWriterChecks(language, shared.imports.ImportedModules);
        registerStepDataChecks(language);
        registerSurrogateAdaptionChecks(language);
        registerTypeCheckers(language);
        registerTypeRestrictionChecks(language);
        registerUseCaseChecks(language);
        registerWriteChecks(language, evaluator);
        shared.ServiceRegistry.register(language);

        return language;
    };

    return {
        shared,
        definitionLanguage: createRegistered(DefinitionLanguageGeneratedModule),
        dataDescriptionLanguage: createRegistered(DataDescriptionLanguageGeneratedModule),
        optimisationLanguage: createRegistered(OptimisationLanguageGeneratedModule),
        generatorLanguage: createRegistered(GeneratorDSLGeneratedModule),
        machineLearningLanguage: createRegistered(MachineLearningLanguageGeneratedModule)
    };
}

/**
 * @returns The services of a language that replace Langium's: the value converter, the scopes and the document
 *   validator.
 */
function languageModuleOf(shared: EvoalSharedServices) {
    return {
        parser: {
            ValueConverter: () => new EvoalValueConverter()
        },
        references: {
            ScopeComputation: (services: LangiumCoreServices) => new EvoalScopeComputation(services),
            ScopeProvider: (services: LangiumCoreServices) => new EvoalScopeProvider(services,
                                                                                     shared.imports.ImportedModules)
        },
        validation: {
            DocumentValidator: (services: LangiumCoreServices) => new EvoalDocumentValidator(services)
        }
    } satisfies Module<LangiumCoreServices, PartialLangiumCoreServices>;
}

/**
 * @returns The shared services that replace Langium's or add to them: the document builder and
 *   factory, and the imported modules.
 */
function sharedModuleOf(context: EvoalServicesContext)
    : Module<EvoalSharedServices, PartialLangiumSharedCoreServices & EvoalAddedSharedServices> {
    return {
        workspace: {
            DocumentBuilder: services => new EvoalDocumentBuilder(services),
            LangiumDocumentFactory: services => new EvoalDocumentFactory(services)
        },
        imports: {
            ImportedModules: services => new ImportedModules(services, context.definitionSource)
        }
    };
}
