package gr.uom.java.xmi;

import java.util.ArrayList;
import java.util.List;

import org.refactoringminer.astDiff.utils.ElixirTreeGenerator;

import extension.ast.builder.elixir.ElixirASTBuilder;
import extension.ast.node.LangASTNode;
import extension.base.lang.elixir.ElixirLexer;
import extension.base.lang.elixir.ElixirNode;
import extension.base.lang.elixir.ElixirParser;
import extension.umladapter.UMLAdapterUtil;
import extension.umladapter.UMLModelAdapter;
import gr.uom.java.xmi.LocationInfo.CodeElementType;

/**
 * Extracts the modules, functions and attributes of an Elixir file (.ex or .exs) into the UML model,
 * through its Lang AST, like the Python files.
 */
public class ElixirFileProcessor {
	private UMLModel umlModel;

	public ElixirFileProcessor(UMLModel umlModel) {
		this.umlModel = umlModel;
	}

	public void processElixirFile(String filePath, String fileContent, boolean astDiff) {
		ElixirParser parser = new ElixirParser(fileContent);
		ElixirNode tree = parser.parseFile();
		for(String error : parser.getErrors()) {
			System.err.println(error + " syntax error in " + filePath);
		}
		LangASTNode ast = new ElixirASTBuilder(fileContent).build(tree);
		//the # line comments, which are distributed to the modules and functions that contain them or follow them
		String sourceFolder = UMLAdapterUtil.extractSourceFolder(filePath);
		List<UMLComment> comments = new ArrayList<UMLComment>();
		for(ElixirLexer.Comment comment : parser.getComments()) {
			LocationInfo location = new LocationInfo(sourceFolder, filePath, comment.start(), comment.end() - comment.start(), comment.end(), CodeElementType.LINE_COMMENT, fileContent);
			comments.add(new UMLComment(comment.text(), location));
		}
		this.umlModel.getCommentMap().put(filePath, comments);
		this.umlModel.getElixirSourceMap().put(filePath, fileContent);
		if(astDiff) {
			this.umlModel.getTreeContextMap().put(filePath, ElixirTreeGenerator.generate(fileContent, tree, parser.getComments()));
		}
		UMLModelAdapter.extractUMLEntities(ast, umlModel, filePath, fileContent);
	}
}
