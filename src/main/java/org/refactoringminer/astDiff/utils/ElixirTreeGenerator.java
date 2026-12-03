package org.refactoringminer.astDiff.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.github.gumtreediff.tree.Tree;
import com.github.gumtreediff.tree.TreeContext;
import com.github.gumtreediff.tree.TypeSet;

import extension.base.lang.elixir.ElixirLexer;
import extension.base.lang.elixir.ElixirNode;

/**
 * Generates the GumTree tree of an Elixir file from its Elixir syntax tree, for the AST diff.
 * The nodes are typed after the kinds of the Elixir syntax tree, i.e., call, binary_operator, atom,
 * and the names, literals and operators are the labels of the leaves.
 */
public class ElixirTreeGenerator {

	public static TreeContext generate(String content, ElixirNode file, List<ElixirLexer.Comment> comments) {
		TreeContext context = new TreeContext();
		Tree root = context.createTree(TypeSet.type("source_file"));
		root.setPos(0);
		root.setLength(content.length());
		for (ElixirNode child : file.children) {
			root.addChild(toTree(child, context, content));
		}
		for (ElixirLexer.Comment comment : comments) {
			Tree tree = context.createTree(TypeSet.type("comment"), comment.text());
			tree.setPos(comment.start());
			tree.setLength(comment.end() - comment.start());
			insertByPosition(root, tree);
		}
		context.setRoot(root);
		return context;
	}

	//the comment is a child of the deepest node that contains it, among its siblings in the order of the source
	private static void insertByPosition(Tree parent, Tree comment) {
		for (Tree child : parent.getChildren()) {
			if (child.getPos() <= comment.getPos() && comment.getEndPos() <= child.getEndPos() && !child.getChildren().isEmpty()) {
				insertByPosition(child, comment);
				return;
			}
		}
		int index = 0;
		List<Tree> children = parent.getChildren();
		while (index < children.size() && children.get(index).getPos() < comment.getPos()) {
			index++;
		}
		parent.insertChild(comment, index);
	}

	private static String type(ElixirNode node) {
		return switch (node.kind) {
			case VAR -> "identifier";
			case ALIAS -> "alias";
			case CALL -> node.anonymous ? "anonymous_call" : node.receiver != null ? "remote_call" : "call";
			case BINARY -> "binary_operator";
			case UNARY -> "unary_operator";
			case KW_LIST -> "keywords";
			case KW_PAIR -> "pair";
			case FN -> "anonymous_function";
			case CLAUSE -> "stab_clause";
			case ACCESS -> "access_call";
			case ATTRIBUTE -> "module_attribute";
			default -> node.kind.name().toLowerCase();
		};
	}

	private static boolean isLeaf(ElixirNode node) {
		return switch (node.kind) {
			case VAR, ALIAS, ATOM, NUMBER, CHAR, SIGIL, BOOL, NIL, CAPTURE_ARG, ERROR -> true;
			case STRING, CHARLIST -> node.interpolations == null || node.interpolations.isEmpty();
			default -> false;
		};
	}

	private static Tree leaf(TreeContext context, String type, String label, int start, int end) {
		Tree tree = context.createTree(TypeSet.type(type), label);
		tree.setPos(Math.max(start, 0));
		tree.setLength(Math.max(end - start, 0));
		return tree;
	}

	private static Tree toTree(ElixirNode node, TreeContext context, String content) {
		int start = Math.max(0, Math.min(node.start, content.length()));
		int end = Math.max(start, Math.min(node.end, content.length()));
		if (isLeaf(node)) {
			return leaf(context, type(node), content.substring(start, end), start, end);
		}
		Tree tree = context.createTree(TypeSet.type(type(node)));
		tree.setPos(start);
		tree.setLength(end - start);
		List<ElixirNode> children = new ArrayList<>();
		if (node.receiver != null) children.add(node.receiver);
		switch (node.kind) {
			case CALL -> {
				if (node.receiver != null) tree.addChild(toTree(node.receiver, context, content));
				if (node.value != null && !node.anonymous) {
					int nameStart = node.receiver != null ? Math.min(node.receiver.end + 1, end) : start;
					tree.addChild(leaf(context, "identifier", node.value, nameStart, Math.min(nameStart + node.value.length(), end)));
				}
				children.clear();
				children.addAll(node.children);
			}
			case BINARY, UNARY -> {
				children.addAll(node.children);
				//the operator between the operands, or before the operand
				int operatorStart = node.kind == ElixirNode.Kind.BINARY && !node.children.isEmpty() ? content.indexOf(node.value, node.children.get(0).end) : start;
				if (operatorStart < 0 || operatorStart > end) operatorStart = start;
				Tree operator = leaf(context, "operator", node.value, operatorStart, Math.min(operatorStart + node.value.length(), end));
				if (node.kind == ElixirNode.Kind.UNARY) {
					tree.addChild(operator);
				}
				else {
					if (!children.isEmpty()) tree.addChild(toTree(children.remove(0), context, content));
					tree.addChild(operator);
				}
			}
			case KW_PAIR -> {
				tree.addChild(leaf(context, "keyword", node.value, start, Math.min(start + node.value.length() + 1, end)));
				if (node.body != null) children.add(node.body);
			}
			case CLAUSE -> {
				children.addAll(node.children);
				if (node.guard != null) children.add(node.guard);
				if (node.body != null) children.add(node.body);
			}
			case STRING, CHARLIST -> children.addAll(node.interpolations);
			default -> children.addAll(node.children);
		}
		if (node.kind != ElixirNode.Kind.CALL && node.receiver != null) {
			tree.addChild(toTree(node.receiver, context, content));
			children.remove(node.receiver);
		}
		for (ElixirNode child : children) {
			tree.addChild(toTree(child, context, content));
		}
		if (node.doBlock != null) {
			for (Map.Entry<String, ElixirNode> section : node.doBlock.entrySet()) {
				Tree sectionTree = context.createTree(TypeSet.type(section.getKey() + "_block"));
				ElixirNode block = section.getValue();
				sectionTree.setPos(Math.max(0, Math.min(block.start, content.length())));
				sectionTree.setLength(Math.max(0, Math.min(block.end, content.length()) - sectionTree.getPos()));
				for (ElixirNode child : block.children) {
					sectionTree.addChild(toTree(child, context, content));
				}
				tree.addChild(sectionTree);
			}
		}
		return tree;
	}
}
