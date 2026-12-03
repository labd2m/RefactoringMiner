package gr.uom.java.xmi.diff;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import org.apache.commons.lang3.tuple.ImmutablePair;
import org.refactoringminer.api.RefactoringType;

import gr.uom.java.xmi.AnnotationProvider;
import gr.uom.java.xmi.LocationInfo;
import gr.uom.java.xmi.UMLAbstractClass;

/**
 * A refactoring of the catalog of Elixir refactorings (https://github.com/lucasvegi/Elixir-Refactorings) in the body of a module,
 * outside of its functions, i.e., Alias Expansion, from the code before to the code after, in the original Elixir syntax.
 */
public class ElixirCatalogModuleRefactoring extends AbstractRefactoring {
	private final RefactoringType type;
	private final String codeBefore;
	private final String codeAfter;
	private final LocationInfo locationBefore;
	private final LocationInfo locationAfter;
	private final UMLAbstractClass moduleBefore;
	private final UMLAbstractClass moduleAfter;

	public ElixirCatalogModuleRefactoring(RefactoringType type, String codeBefore, String codeAfter, LocationInfo locationBefore, LocationInfo locationAfter,
			UMLAbstractClass moduleBefore, UMLAbstractClass moduleAfter) {
		this.type = type;
		this.codeBefore = codeBefore;
		this.codeAfter = codeAfter;
		this.locationBefore = locationBefore;
		this.locationAfter = locationAfter;
		this.moduleBefore = moduleBefore;
		this.moduleAfter = moduleAfter;
	}

	public String getCodeBefore() {
		return codeBefore;
	}

	public String getCodeAfter() {
		return codeAfter;
	}

	public UMLAbstractClass getModuleBefore() {
		return moduleBefore;
	}

	public UMLAbstractClass getModuleAfter() {
		return moduleAfter;
	}

	@Override
	public AnnotationProvider getProviderBefore() {
		return moduleBefore;
	}

	@Override
	public AnnotationProvider getProviderAfter() {
		return moduleAfter;
	}

	@Override
	public Optional<String> getTemplateParameterBefore() {
		return Optional.of(codeBefore);
	}

	@Override
	public String getTemplateParameterAfter() {
		return codeAfter;
	}

	@Override
	public List<CodeRange> leftSide() {
		List<CodeRange> ranges = new ArrayList<CodeRange>();
		ranges.add(locationBefore.codeRange()
				.setDescription("original code")
				.setCodeElement(codeBefore));
		ranges.add(moduleBefore.codeRange()
				.setDescription("original module declaration")
				.setCodeElement(moduleBefore.getName()));
		return ranges;
	}

	@Override
	public List<CodeRange> rightSide() {
		List<CodeRange> ranges = new ArrayList<CodeRange>();
		ranges.add(locationAfter.codeRange()
				.setDescription("refactored code")
				.setCodeElement(codeAfter));
		ranges.add(moduleAfter.codeRange()
				.setDescription("module declaration with refactored code")
				.setCodeElement(moduleAfter.getName()));
		return ranges;
	}

	@Override
	public RefactoringType getRefactoringType() {
		return type;
	}

	@Override
	public String getName() {
		return type.getDisplayName();
	}

	@Override
	public Set<ImmutablePair<String, String>> getInvolvedClassesBeforeRefactoring() {
		Set<ImmutablePair<String, String>> pairs = new LinkedHashSet<ImmutablePair<String, String>>();
		pairs.add(new ImmutablePair<String, String>(moduleBefore.getLocationInfo().getFilePath(), moduleBefore.getName()));
		return pairs;
	}

	@Override
	public Set<ImmutablePair<String, String>> getInvolvedClassesAfterRefactoring() {
		Set<ImmutablePair<String, String>> pairs = new LinkedHashSet<ImmutablePair<String, String>>();
		pairs.add(new ImmutablePair<String, String>(moduleAfter.getLocationInfo().getFilePath(), moduleAfter.getName()));
		return pairs;
	}

	@Override
	public int hashCode() {
		return Objects.hash(type, locationBefore, locationAfter, moduleBefore, moduleAfter);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		ElixirCatalogModuleRefactoring other = (ElixirCatalogModuleRefactoring) obj;
		return type == other.type && Objects.equals(locationBefore, other.locationBefore) && Objects.equals(locationAfter, other.locationAfter)
				&& Objects.equals(moduleBefore, other.moduleBefore) && Objects.equals(moduleAfter, other.moduleAfter);
	}
}
