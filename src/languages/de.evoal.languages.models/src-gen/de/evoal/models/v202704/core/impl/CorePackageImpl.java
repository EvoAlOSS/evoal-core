/**
 * (c) EvoAl Project
 */
package de.evoal.models.v202704.core.impl;

import de.evoal.languages.v202704.base.BasePackage;

import de.evoal.languages.v202704.base.definitions.DefinitionsPackage;

import de.evoal.languages.v202704.base.expressions.ExpressionsPackage;

import de.evoal.languages.v202704.base.types.TypesPackage;

import de.evoal.languages.v202704.execution.ExecutionPackage;

import de.evoal.models.core.cdi.EvoalComponent;

import de.evoal.models.core.exceptions.InitializationException;

import de.evoal.models.v202704.core.Configuration;
import de.evoal.models.v202704.core.CoreFactory;
import de.evoal.models.v202704.core.CorePackage;

import de.evoal.models.v202704.dynamic.DynamicPackage;

import de.evoal.models.v202704.dynamic.impl.DynamicPackageImpl;

import de.evoal.models.v202704.optimisation.OptimisationPackage;

import de.evoal.models.v202704.optimisation.execution.impl.ExecutionPackageImpl;

import de.evoal.models.v202704.optimisation.impl.OptimisationPackageImpl;

import de.evoal.models.v202704.optimisation.memory.MemoryPackage;

import de.evoal.models.v202704.optimisation.memory.impl.MemoryPackageImpl;

import de.evoal.models.v202704.optimisation.model.ModelPackage;

import de.evoal.models.v202704.optimisation.model.impl.ModelPackageImpl;

import de.evoal.models.v202704.pipeline.PipelinePackage;

import de.evoal.models.v202704.pipeline.impl.PipelinePackageImpl;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EGenericType;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.ETypeParameter;

import org.eclipse.emf.ecore.impl.EPackageImpl;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class CorePackageImpl extends EPackageImpl implements CorePackage
{
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass evoalComponentEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass configurationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EDataType initializationExceptionEDataType = null;

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the package
	 * package URI value.
	 * <p>Note: the correct way to create the package is via the static
	 * factory method {@link #init init()}, which also performs
	 * initialization of the package, or returns the registered package,
	 * if one already exists.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see de.evoal.models.v202704.core.CorePackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private CorePackageImpl()
	{
		super(eNS_URI, CoreFactory.eINSTANCE);
	}
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and for any others upon which it depends.
	 *
	 * <p>This method is used to initialize {@link CorePackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static CorePackage init()
	{
		if (isInited) return (CorePackage)EPackage.Registry.INSTANCE.getEPackage(CorePackage.eNS_URI);

		// Obtain or create and register package
		Object registeredCorePackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		CorePackageImpl theCorePackage = registeredCorePackage instanceof CorePackageImpl ? (CorePackageImpl)registeredCorePackage : new CorePackageImpl();

		isInited = true;

		// Initialize simple dependencies
		BasePackage.eINSTANCE.eClass();
		DefinitionsPackage.eINSTANCE.eClass();
		ExpressionsPackage.eINSTANCE.eClass();
		TypesPackage.eINSTANCE.eClass();
		ExecutionPackage.eINSTANCE.eClass();

		// Obtain or create and register interdependencies
		Object registeredPackage = EPackage.Registry.INSTANCE.getEPackage(OptimisationPackage.eNS_URI);
		OptimisationPackageImpl theOptimisationPackage = (OptimisationPackageImpl)(registeredPackage instanceof OptimisationPackageImpl ? registeredPackage : OptimisationPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(MemoryPackage.eNS_URI);
		MemoryPackageImpl theMemoryPackage = (MemoryPackageImpl)(registeredPackage instanceof MemoryPackageImpl ? registeredPackage : MemoryPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(de.evoal.models.v202704.optimisation.execution.ExecutionPackage.eNS_URI);
		ExecutionPackageImpl theExecutionPackage_1 = (ExecutionPackageImpl)(registeredPackage instanceof ExecutionPackageImpl ? registeredPackage : de.evoal.models.v202704.optimisation.execution.ExecutionPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(ModelPackage.eNS_URI);
		ModelPackageImpl theModelPackage = (ModelPackageImpl)(registeredPackage instanceof ModelPackageImpl ? registeredPackage : ModelPackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(PipelinePackage.eNS_URI);
		PipelinePackageImpl thePipelinePackage = (PipelinePackageImpl)(registeredPackage instanceof PipelinePackageImpl ? registeredPackage : PipelinePackage.eINSTANCE);
		registeredPackage = EPackage.Registry.INSTANCE.getEPackage(DynamicPackage.eNS_URI);
		DynamicPackageImpl theDynamicPackage = (DynamicPackageImpl)(registeredPackage instanceof DynamicPackageImpl ? registeredPackage : DynamicPackage.eINSTANCE);

		// Create package meta-data objects
		theCorePackage.createPackageContents();
		theOptimisationPackage.createPackageContents();
		theMemoryPackage.createPackageContents();
		theExecutionPackage_1.createPackageContents();
		theModelPackage.createPackageContents();
		thePipelinePackage.createPackageContents();
		theDynamicPackage.createPackageContents();

		// Initialize created meta-data
		theCorePackage.initializePackageContents();
		theOptimisationPackage.initializePackageContents();
		theMemoryPackage.initializePackageContents();
		theExecutionPackage_1.initializePackageContents();
		theModelPackage.initializePackageContents();
		thePipelinePackage.initializePackageContents();
		theDynamicPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theCorePackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(CorePackage.eNS_URI, theCorePackage);
		return theCorePackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getEvoalComponent()
	{
		return evoalComponentEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getConfiguration()
	{
		return configurationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EDataType getInitializationException()
	{
		return initializationExceptionEDataType;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public CoreFactory getCoreFactory()
	{
		return (CoreFactory)getEFactoryInstance();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isCreated = false;

	/**
	 * Creates the meta-model objects for the package.  This method is
	 * guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void createPackageContents()
	{
		if (isCreated) return;
		isCreated = true;

		// Create classes and their features
		evoalComponentEClass = createEClass(EVOAL_COMPONENT);

		configurationEClass = createEClass(CONFIGURATION);

		// Create data types
		initializationExceptionEDataType = createEDataType(INITIALIZATION_EXCEPTION);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isInitialized = false;

	/**
	 * Complete the initialization of the package and its meta-model.  This
	 * method is guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void initializePackageContents()
	{
		if (isInitialized) return;
		isInitialized = true;

		// Initialize package
		setName(eNAME);
		setNsPrefix(eNS_PREFIX);
		setNsURI(eNS_URI);

		// Create type parameters
		ETypeParameter evoalComponentEClass_T = addETypeParameter(evoalComponentEClass, "T");

		// Set bounds for type parameters
		EGenericType g1 = createEGenericType(this.getEvoalComponent());
		EGenericType g2 = createEGenericType(evoalComponentEClass_T);
		g1.getETypeArguments().add(g2);
		evoalComponentEClass_T.getEBounds().add(g1);

		// Add supertypes to classes

		// Initialize classes and features; add operations and parameters
		initEClass(evoalComponentEClass, EvoalComponent.class, "EvoalComponent", !IS_ABSTRACT, !IS_INTERFACE, !IS_GENERATED_INSTANCE_CLASS);

		initEClass(configurationEClass, Configuration.class, "Configuration", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		// Initialize data types
		initEDataType(initializationExceptionEDataType, InitializationException.class, "InitializationException", !IS_SERIALIZABLE, !IS_GENERATED_INSTANCE_CLASS);

		// Create resource
		createResource(eNS_URI);

		// Create annotations
		// http://www.eclipse.org/OCL/Import
		createImportAnnotations();
		// https://evoal.de/v202704/models/core/DL-Mapping
		createDLMappingAnnotations();
	}

	/**
	 * Initializes the annotations for <b>http://www.eclipse.org/OCL/Import</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createImportAnnotations()
	{
		String source = "http://www.eclipse.org/OCL/Import";
		addAnnotation
		  (this,
		   source,
		   new String[]
		   {
			   "expr", "platform:/resource/de.evoal.languages.model.base/model/expressions.ecore#/"
		   });
	}

	/**
	 * Initializes the annotations for <b>https://evoal.de/v202704/models/core/DL-Mapping</b>.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected void createDLMappingAnnotations()
	{
		String source = "https://evoal.de/v202704/models/core/DL-Mapping";
		addAnnotation
		  (configurationEClass,
		   source,
		   new String[]
		   {
			   "type", "de.evoal.core.base.configuration"
		   });
	}

} //CorePackageImpl
