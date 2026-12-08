package de.evoal.languages.utils.scoping;

import java.io.File;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.xtext.scoping.impl.ImportUriGlobalScopeProvider;
import org.eclipse.xtext.scoping.impl.ImportUriResolver;
import org.eclipse.xtext.util.IAcceptor;

import de.evoal.languages.v202704.base.Import;

public class ClasspathGlobalScopeProvider extends ImportUriGlobalScopeProvider {
	private final static Logger log = Logger.getLogger(ClasspathGlobalScopeProvider.class.getCanonicalName());
	
	private static List<String> SEARCH_PATH = new LinkedList<>(Collections.singleton("./"));
	
	public static void addSearchPath(final String path) {
		File file = new File(path);
		if(!file.isAbsolute()) {
			file = file.getAbsoluteFile();
		}
		
		log.info("Adding " + file.toString() + " to EvoAl's search path.");
		
		SEARCH_PATH.add(file.toString());
	}
	
	/**
	 * Finds the file of an import: on the search path, otherwise on the class path.
	 */
	public static class CustomUriResolver extends ImportUriResolver  {
		
		public CustomUriResolver() {
			setAttributeName("importedNamespace");
		}
		
		public void setAttributeName(String attributeName) {
			super.setAttributeName("importedNamespace");
		}
		
		@Override
		public String apply(final EObject from) {
			if(!(from instanceof final Import imp)) {
				return null;
			}

			final String file = fileOf(imp);
			if(file == null) {
				return null;
			}

			for(final String path : SEARCH_PATH) {
				final File candidate = new File(path, file);
				if(candidate.exists()) {
					final String resolvedFile = candidate.toString();
					log.info("Resolved file to " + resolvedFile);
					return resolvedFile;
				}
			}

			log.info("Resolved file to classpath:/" + file);
			return "classpath:/" + file;
		}

		/**
		 * @return The file of the import, relative to the search path, or {@code null} if the import
		 *   has no target or its language is unknown.
		 */
		private static String fileOf(final Import imp) {
			final String target = imp.getImportedNamespace();
			final String language = imp.getLanguage();
			final String extension = ImportLanguage.extensions().get(language);
			if(target == null || extension == null) {
				return null;
			}

			return target.replace('.', '/') + "." + extension;
		}
	}

	public static class LoggingURICollector extends URICollector {
		
		public LoggingURICollector(ResourceSet resourceSet, Set<URI> result) {
			super(resourceSet, result);
		}

		public URI resolve(String uriAsString) throws IllegalArgumentException {
			return super.resolve(uriAsString);
		}

		@Override
		public void accept(String uriAsString) {
			super.accept(uriAsString);
		}
	}
	
	@Override
	protected IAcceptor<String> createURICollector(Resource resource, Set<URI> collectInto) {
		setImportResolver(new CustomUriResolver());

		ResourceSet resourceSet = resource.getResourceSet();
		return new LoggingURICollector(resourceSet, collectInto);
	}

	@Override
	public ImportUriResolver getImportUriResolver() {
		final ImportUriResolver resolver = super.getImportUriResolver();
		if(resolver != null) {
			resolver.setAttributeName("importedNamespace");
		}
		
		return resolver;
	}
}

