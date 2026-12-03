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
import gr.uom.java.xmi.VariableDeclarationContainer;

/**
 * A refactoring of the catalog of Elixir refactorings (https://github.com/lucasvegi/Elixir-Refactorings) inside a function,
 * i.e., Transform Nested If Into Cond, from the code before to the code after, in the original Elixir syntax.
 */
public class ElixirCatalogRefactoring extends AbstractRefactoring implements MethodLevelRefactoring {
	private final RefactoringType type;
	private final String codeBefore;
	private final String codeAfter;
	private final LocationInfo locationBefore;
	private final LocationInfo locationAfter;
	private final VariableDeclarationContainer operationBefore;
	private final VariableDeclarationContainer operationAfter;

	public ElixirCatalogRefactoring(RefactoringType type, String codeBefore, String codeAfter, LocationInfo locationBefore, LocationInfo locationAfter,
			VariableDeclarationContainer operationBefore, VariableDeclarationContainer operationAfter) {
		this.type = type;
		this.codeBefore = codeBefore;
		this.codeAfter = codeAfter;
		this.locationBefore = locationBefore;
		this.locationAfter = locationAfter;
		this.operationBefore = operationBefore;
		this.operationAfter = operationAfter;
	}

	public String getCodeBefore() {
		return codeBefore;
	}

	public String getCodeAfter() {
		return codeAfter;
	}

	@Override
	public AnnotationProvider getProviderBefore() {
		return operationBefore;
	}

	@Override
	public AnnotationProvider getProviderAfter() {
		return operationAfter;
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
	public VariableDeclarationContainer getOperationBefore() {
		return operationBefore;
	}

	@Override
	public VariableDeclarationContainer getOperationAfter() {
		return operationAfter;
	}

	@Override
	public List<CodeRange> leftSide() {
		List<CodeRange> ranges = new ArrayList<CodeRange>();
		ranges.add(locationBefore.codeRange()
				.setDescription("original code")
				.setCodeElement(codeBefore));
		ranges.add(operationBefore.codeRange()
				.setDescription("original " + operationBefore.getElementType() + " declaration")
				.setCodeElement(operationBefore.toString()));
		return ranges;
	}

	@Override
	public List<CodeRange> rightSide() {
		List<CodeRange> ranges = new ArrayList<CodeRange>();
		ranges.add(locationAfter.codeRange()
				.setDescription("refactored code")
				.setCodeElement(codeAfter));
		ranges.add(operationAfter.codeRange()
				.setDescription(operationAfter.getElementType() + " declaration with refactored code")
				.setCodeElement(operationAfter.toString()));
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
		pairs.add(new ImmutablePair<String, String>(operationBefore.getLocationInfo().getFilePath(), operationBefore.getClassName()));
		return pairs;
	}

	@Override
	public Set<ImmutablePair<String, String>> getInvolvedClassesAfterRefactoring() {
		Set<ImmutablePair<String, String>> pairs = new LinkedHashSet<ImmutablePair<String, String>>();
		pairs.add(new ImmutablePair<String, String>(operationAfter.getLocationInfo().getFilePath(), operationAfter.getClassName()));
		return pairs;
	}

	@Override
	public int hashCode() {
		return Objects.hash(type, locationBefore, locationAfter, operationBefore, operationAfter);
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;
		if (obj == null || getClass() != obj.getClass())
			return false;
		ElixirCatalogRefactoring other = (ElixirCatalogRefactoring) obj;
		return type == other.type && Objects.equals(locationBefore, other.locationBefore) && Objects.equals(locationAfter, other.locationAfter)
				&& Objects.equals(operationBefore, other.operationBefore) && Objects.equals(operationAfter, other.operationAfter);
	}
}
