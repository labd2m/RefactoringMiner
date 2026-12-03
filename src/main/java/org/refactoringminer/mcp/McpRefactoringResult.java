package org.refactoringminer.mcp;

import java.util.List;

import gr.uom.java.xmi.diff.CodeRange;
import org.refactoringminer.api.ElixirCatalog;
import org.refactoringminer.api.Refactoring;

public record McpRefactoringResult(String type, String description, List<Location> leftSideLocations,
		List<Location> rightSideLocations) {

	public static McpRefactoringResult from(Refactoring refactoring) {
		//a refactoring of Elixir code also has its name in the catalog of Elixir refactorings
		String description = refactoring.toString() + ElixirCatalog.nameOf(refactoring).map(name -> " (Elixir catalog: " + name + ")").orElse("");
		return new McpRefactoringResult(refactoring.getName(), description,
				refactoring.leftSide().stream().map(Location::from).toList(),
				refactoring.rightSide().stream().map(Location::from).toList());
	}

	public record Location(String filePath, int startLine, int endLine, int startColumn, int endColumn,
			String codeElementType, String description, String codeElement) {

		static Location from(CodeRange range) {
			return new Location(range.getFilePath(), range.getStartLine(), range.getEndLine(),
					range.getStartColumn(), range.getEndColumn(), range.getCodeElementType().name(),
					range.getDescription(), range.getCodeElement());
		}
	}
}
