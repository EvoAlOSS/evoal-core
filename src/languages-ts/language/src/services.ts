import {
    createDefaultCoreModule,
    createDefaultSharedCoreModule,
    inject,
    type DefaultSharedCoreModuleContext,
    type LangiumCoreServices,
    type LangiumSharedCoreServices,
    type Module,
    type PartialLangiumCoreServices,
    type PartialLangiumSharedCoreServices
} from 'langium';

import type { DefinitionSource } from './definition-source.js';
import { EvoalDocumentBuilder } from './document-builder.js';
import { EvoalDocumentFactory } from './document-factory.js';
import {
    DataDescriptionLanguageGeneratedModule,
    DefinitionLanguageGeneratedModule,
    EvoalGeneratedSharedModule,
    GeneratorDSLGeneratedModule,
    MachineLearningLanguageGeneratedModule,
    OptimisationLanguageGeneratedModule
} from './generated/module.js';
import { ImportedModules } from './imports.js';
import { EvoalScopeComputation } from './names.js';
import { EvoalScopeProvider } from './scope-provider.js';
import { EvoalValueConverter } from './value-converter.js';

/**
 * The services that the languages share besides Langium's.
 */
export interface EvoalAddedSharedServices {
    imports: {
        ImportedModules: ImportedModules;
    };
}

/**
 * The services that the languages share.
 */
export type EvoalSharedServices = LangiumSharedCoreServices & EvoalAddedSharedServices;

/**
 * The services of the five languages and the services they share.
 */
export interface EvoalServices {
    shared: EvoalSharedServices;
    definitionLanguage: LangiumCoreServices;
    dataDescriptionLanguage: LangiumCoreServices;
    optimisationLanguage: LangiumCoreServices;
    generatorLanguage: LangiumCoreServices;
    machineLearningLanguage: LangiumCoreServices;
}

/**
 * The access to the files and where the files of imported modules come from.
 */
export interface EvoalServicesContext extends DefaultSharedCoreModuleContext {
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
    const sharedModule: Module<EvoalSharedServices, PartialLangiumSharedCoreServices & EvoalAddedSharedServices> = {
        workspace: {
            DocumentBuilder: services => new EvoalDocumentBuilder(services),
            LangiumDocumentFactory: services => new EvoalDocumentFactory(services)
        },
        imports: {
            ImportedModules: services => new ImportedModules(services, context.definitionSource)
        }
    };
    const defaultSharedModule = createDefaultSharedCoreModule(context);
    const shared = inject(defaultSharedModule, EvoalGeneratedSharedModule, sharedModule);
    const languageModule: Module<LangiumCoreServices, PartialLangiumCoreServices> = {
        parser: {
            ValueConverter: () => new EvoalValueConverter()
        },
        references: {
            ScopeComputation: services => new EvoalScopeComputation(services),
            ScopeProvider: services => new EvoalScopeProvider(services, shared.imports.ImportedModules)
        }
    };
    const createLanguage = (generatedModule: Module<LangiumCoreServices, object>) => {
        const defaultModule = createDefaultCoreModule({ shared });

        return inject(defaultModule, generatedModule, languageModule);
    };
    const services: EvoalServices = {
        shared,
        definitionLanguage: createLanguage(DefinitionLanguageGeneratedModule),
        dataDescriptionLanguage: createLanguage(DataDescriptionLanguageGeneratedModule),
        optimisationLanguage: createLanguage(OptimisationLanguageGeneratedModule),
        generatorLanguage: createLanguage(GeneratorDSLGeneratedModule),
        machineLearningLanguage: createLanguage(MachineLearningLanguageGeneratedModule)
    };

    shared.ServiceRegistry.register(services.definitionLanguage);
    shared.ServiceRegistry.register(services.dataDescriptionLanguage);
    shared.ServiceRegistry.register(services.optimisationLanguage);
    shared.ServiceRegistry.register(services.generatorLanguage);
    shared.ServiceRegistry.register(services.machineLearningLanguage);

    return services;
}
