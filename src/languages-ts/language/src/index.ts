import {
    createDefaultCoreModule,
    createDefaultSharedCoreModule,
    inject,
    type DefaultSharedCoreModuleContext,
    type LangiumCoreServices,
    type LangiumSharedCoreServices
} from 'langium';

import {
    DataDescriptionLanguageGeneratedModule,
    DefinitionLanguageGeneratedModule,
    EvoalGeneratedSharedModule,
    GeneratorDSLGeneratedModule,
    MachineLearningLanguageGeneratedModule,
    OptimisationLanguageGeneratedModule
} from './generated/module.js';

export * from './generated/ast.js';

/**
 * The services of the five languages and the services they share.
 */
export interface EvoalServices {
    shared: LangiumSharedCoreServices;
    definitionLanguage: LangiumCoreServices;
    dataDescriptionLanguage: LangiumCoreServices;
    optimisationLanguage: LangiumCoreServices;
    generatorLanguage: LangiumCoreServices;
    machineLearningLanguage: LangiumCoreServices;
}

/**
 * Creates the services of the languages and registers them with their file extensions.
 *
 * @param context The access to the files, e.g. Langium's `EmptyFileSystem`.
 */
export function createEvoalServices(context: DefaultSharedCoreModuleContext): EvoalServices {
    const shared = inject(createDefaultSharedCoreModule(context), EvoalGeneratedSharedModule);
    const services: EvoalServices = {
        shared,
        definitionLanguage: inject(createDefaultCoreModule({ shared }), DefinitionLanguageGeneratedModule),
        dataDescriptionLanguage: inject(createDefaultCoreModule({ shared }), DataDescriptionLanguageGeneratedModule),
        optimisationLanguage: inject(createDefaultCoreModule({ shared }), OptimisationLanguageGeneratedModule),
        generatorLanguage: inject(createDefaultCoreModule({ shared }), GeneratorDSLGeneratedModule),
        machineLearningLanguage: inject(createDefaultCoreModule({ shared }), MachineLearningLanguageGeneratedModule)
    };

    shared.ServiceRegistry.register(services.definitionLanguage);
    shared.ServiceRegistry.register(services.dataDescriptionLanguage);
    shared.ServiceRegistry.register(services.optimisationLanguage);
    shared.ServiceRegistry.register(services.generatorLanguage);
    shared.ServiceRegistry.register(services.machineLearningLanguage);

    return services;
}
