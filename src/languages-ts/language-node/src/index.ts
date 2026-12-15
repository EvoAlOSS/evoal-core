// the public API of the package: the other exports of definition-sources.ts are internal
export {
    createDefinitionSource,
    createWorkspaceDefinitionSource,
    isJarOf,
    searchPathOf,
    type DefinitionSourceSettings,
    type SearchPathSettings,
    type WorkspaceFolderSettings
} from './definition-sources.js';
export * from './file-system.js';
export * from './folder-source.js';
export * from './jar-source.js';
export * from './language-server.js';
export * from './settings.js';
export { VERSION } from './generated/version.js';
