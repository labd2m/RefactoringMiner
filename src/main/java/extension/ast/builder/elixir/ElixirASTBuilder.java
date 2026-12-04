package extension.ast.builder.elixir;

import extension.ast.node.LangASTNode;
import extension.ast.node.OperatorEnum;
import extension.ast.node.PositionInfo;
import extension.ast.node.declaration.LangMethodDeclaration;
import extension.ast.node.declaration.LangSingleVariableDeclaration;
import extension.ast.node.declaration.LangTypeDeclaration;
import extension.ast.node.expression.*;
import extension.ast.node.literal.*;
import extension.ast.node.metadata.LangAnnotation;
import extension.ast.node.metadata.comment.LangComment;
import extension.ast.node.statement.*;
import extension.ast.node.unit.LangCompilationUnit;
import extension.base.LangSupportedEnum;
import extension.base.lang.elixir.ElixirNode;
import extension.base.lang.elixir.ElixirNode.Kind;
import extension.base.lang.elixir.ElixirParser;
import extension.base.lang.elixir.ElixirParsing;
import extension.base.lang.elixir.ElixirToken.StringPart;
import gr.uom.java.xmi.Visibility;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the language-neutral Lang AST of an Elixir file from its Elixir syntax tree.
 * <ul>
 * <li>each defmodule (also a nested one) is a type declaration, named with its full module name, i.e., MyApp.Accounts.User</li>
 * <li>the clauses of a def, defp, defmacro, ... with the same name and arity are one method,
 * whose body is a switch of the clauses when there are several, i.e., def f(0) and def f(n) are one method f(n)</li>
 * <li>module attributes and struct fields are attributes, @doc is the documentation and @spec gives the return type</li>
 * <li>alias, import, require and use are imports</li>
 * <li>ExUnit test, describe and setup blocks are methods, named after their description, i.e., test_creates_a_user</li>
 * <li>if, unless, case, cond, with, for, try, receive and raise are statements, pipes are calls with the piped value as first argument</li>
 * </ul>
 */
public class ElixirASTBuilder {

    private static final Set<String> FUNCTION_DEFINITIONS = Set.of("def", "defp", "defmacro", "defmacrop", "defguard", "defguardp", "defn", "defnp");
    private static final Set<String> IMPORTS = Set.of("alias", "import", "require", "use");
    private static final Set<String> IGNORED_ATTRIBUTES = Set.of("type", "typep", "opaque", "callback", "macrocallback", "optional_callbacks",
            "typedoc", "behaviour", "derive", "dialyzer", "compile", "on_load", "before_compile", "after_compile", "on_definition",
            "external_resource", "vsn", "deprecated", "since", "nifs",
            //the ExUnit tags of all the tests of a module or a describe block, which are not attributes of the module
            "moduletag", "describetag");

    private final String src;
    private final int[] lineStarts;
    private LangCompilationUnit compilationUnit;

    public ElixirASTBuilder(String src) {
        this.src = src;
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int i = 0; i < src.length(); i++) {
            if (src.charAt(i) == '\n') starts.add(i + 1);
        }
        lineStarts = starts.stream().mapToInt(Integer::intValue).toArray();
    }

    public static LangCompilationUnit parse(String src) {
        ElixirNode file = ElixirParsing.parseTree(src);
        return new ElixirASTBuilder(src).build(file);
    }

    // ---------------------------------------------------------------- positions

    private int line(int offset) {
        int lo = 0, hi = lineStarts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (lineStarts[mid] <= offset) lo = mid;
            else hi = mid - 1;
        }
        return lo + 1;
    }

    private int column(int offset) {
        return offset - lineStarts[line(offset) - 1];
    }

    /** the position of the source from start to end (exclusive) */
    private PositionInfo pos(int start, int end) {
        start = Math.max(0, Math.min(start, Math.max(0, src.length() - 1)));
        if (end <= start) end = Math.min(src.length(), start + 1);
        if (end <= start) end = start + 1;
        return new PositionInfo(line(start), line(end - 1), start, end - 1, column(start), column(end));
    }

    private PositionInfo pos(ElixirNode node) {
        return pos(node.start, node.end);
    }

    private static <T extends LangASTNode> T own(LangASTNode parent, T child) {
        if (child != null && child.getParent() == null && child != parent) {
            child.setParent(parent);
        }
        return child;
    }

    private LangSimpleName name(String identifier, int start, int end) {
        return new LangSimpleName(identifier, pos(start, end));
    }

    // ---------------------------------------------------------------- compilation unit and modules

    public LangCompilationUnit build(ElixirNode file) {
        compilationUnit = new LangCompilationUnit(pos(0, Math.max(1, src.length())));
        compilationUnit.setLanguage(LangSupportedEnum.ELIXIR);
        FunctionCollector topLevelFunctions = new FunctionCollector();
        for (ElixirNode statement : file.children) {
            if (statement.isCall("defmodule")) {
                buildModule(statement, null);
            }
            else if (isImport(statement)) {
                addImports(statement);
            }
            else if (statement.kind == Kind.CALL && statement.receiver == null && FUNCTION_DEFINITIONS.contains(statement.value)) {
                topLevelFunctions.add(statement, null, List.of());
            }
            else {
                for (LangASTNode s : toStatements(statement, false)) {
                    compilationUnit.addStatement(s);
                }
            }
        }
        for (LangMethodDeclaration method : topLevelFunctions.build()) {
            compilationUnit.addMethod(method);
        }
        return compilationUnit;
    }

    private static boolean isImport(ElixirNode node) {
        return node.kind == Kind.CALL && node.receiver == null && IMPORTS.contains(node.value) && !node.children.isEmpty();
    }

    private void addImports(ElixirNode node) {
        List<LangImportStatement.LangImportItem> items = new ArrayList<>();
        ElixirNode target = node.child(0);
        String alias = null;
        ElixirNode as = node.keyword("as");
        if (as != null && as.kind == Kind.ALIAS) {
            alias = as.value;
        }
        if (target.kind == Kind.CALL && "{}".equals(target.value) && target.receiver != null) {
            //alias MyApp.{Accounts, Repo}
            String prefix = text(target.receiver);
            for (ElixirNode child : target.children) {
                String name = prefix + "." + text(child);
                items.add(new LangImportStatement.LangImportItem(name, "alias".equals(node.value) ? lastSegment(name) : null, pos(child)));
            }
        }
        else {
            String name = text(target);
            if (alias == null && "alias".equals(node.value)) {
                alias = lastSegment(name);
            }
            items.add(new LangImportStatement.LangImportItem(name, alias, pos(target)));
        }
        LangImportStatement importStatement = new LangImportStatement(pos(node), items);
        for (LangImportStatement.LangImportItem item : items) {
            own(importStatement, item);
        }
        compilationUnit.addImport(importStatement);
    }

    private static String lastSegment(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot + 1) : name;
    }

    private String text(ElixirNode node) {
        if (node.kind == Kind.ALIAS || node.kind == Kind.VAR) return node.value;
        return src.substring(node.start, Math.min(node.end, src.length())).strip();
    }

    private ElixirNode doBody(ElixirNode call) {
        if (call.doBlock != null && call.doBlock.containsKey("do")) {
            return call.doBlock.get("do");
        }
        return call.keyword("do");
    }

    private void buildModule(ElixirNode call, String parentName) {
        ElixirNode nameNode = call.child(0);
        String name = nameNode != null ? text(nameNode) : "Unknown";
        if (parentName != null) {
            name = name.startsWith("__MODULE__.") ? parentName + name.substring("__MODULE__".length()) : parentName + "." + name;
        }
        LangTypeDeclaration type = new LangTypeDeclaration(pos(call));
        type.setName(name);
        type.setVisibility(Visibility.PUBLIC);
        type.setTopLevel(true);
        type.setActualSignature("defmodule " + name);
        //nested modules are modules of their own, named after the enclosing module
        compilationUnit.addType(type);
        ElixirNode body = doBody(call);
        FunctionCollector functions = new FunctionCollector();
        if (body != null) {
            List<ElixirNode> statements = body.kind == Kind.BLOCK ? body.children : List.of(body);
            processModuleBody(type, statements, functions, "");
        }
        for (LangMethodDeclaration method : functions.build()) {
            type.addMethod(method);
        }
    }

    private void processModuleBody(LangTypeDeclaration type, List<ElixirNode> statements, FunctionCollector functions, String testPrefix) {
        ElixirNode pendingDoc = null;
        String pendingSpecName = null;
        ElixirNode pendingSpec = null;
        List<ElixirNode> pendingAnnotations = new ArrayList<>();
        for (ElixirNode statement : statements) {
            if (statement.kind == Kind.ATTRIBUTE) {
                String attribute = statement.value;
                ElixirNode value = statement.child(0);
                switch (attribute) {
                    case "moduledoc" -> {
                        if (value != null && docText(value) != null) {
                            type.addComment(new LangComment(docText(value), false, true, pos(statement)));
                        }
                    }
                    case "doc" -> pendingDoc = value != null && docText(value) != null ? statement : null;
                    case "spec" -> {
                        pendingSpec = value;
                        pendingSpecName = specName(value);
                    }
                    //@tag is metadata of the following ExUnit test, i.e., @tag database: :mssql, like @impl of the following function
                    case "impl", "tag" -> pendingAnnotations.add(statement);
                    default -> {
                        if (IGNORED_ATTRIBUTES.contains(attribute)) {
                            continue;
                        }
                        if (value != null) {
                            LangSimpleName attributeName = name(attribute, statement.start + 1, statement.start + 1 + attribute.length());
                            LangASTNode right = toExpression(value);
                            LangAssignment assignment = new LangAssignment("=", attributeName, right, pos(statement));
                            own(assignment, attributeName);
                            own(assignment, right);
                            type.addAssignment(assignment);
                        }
                        else {
                            for (LangASTNode s : toStatements(statement, false)) type.addStatement(s);
                        }
                    }
                }
                continue;
            }
            if (statement.kind == Kind.CALL && statement.receiver == null) {
                String call = statement.value;
                if (FUNCTION_DEFINITIONS.contains(call) || "defdelegate".equals(call)) {
                    String functionName = functionName(statement);
                    ElixirNode spec = pendingSpec != null && functionName != null && functionName.equals(pendingSpecName) ? pendingSpec : null;
                    functions.add(statement, pendingDoc, pendingAnnotations).spec = spec;
                    pendingDoc = null;
                    pendingAnnotations = new ArrayList<>();
                    continue;
                }
                if ("defmodule".equals(call)) {
                    buildModule(statement, type.getName());
                    continue;
                }
                if ("defstruct".equals(call) || "defexception".equals(call)) {
                    addStructFields(type, statement);
                    continue;
                }
                if (isImport(statement)) {
                    addImports(statement);
                    continue;
                }
                if ("describe".equals(call) && doBody(statement) != null && statement.child(0) != null) {
                    ElixirNode body = doBody(statement);
                    String prefix = testPrefix + identifier(literalText(statement.child(0))) + "_";
                    processModuleBody(type, body.kind == Kind.BLOCK ? body.children : List.of(body), functions, prefix);
                    continue;
                }
                if (("test".equals(call) || "setup".equals(call) || "setup_all".equals(call) || "property".equals(call)) && doBody(statement) != null) {
                    functions.addTest(statement, testPrefix, pendingAnnotations);
                    pendingAnnotations = new ArrayList<>();
                    continue;
                }
            }
            for (LangASTNode s : toStatements(statement, false)) {
                type.addStatement(s);
            }
        }
    }

    private void addStructFields(LangTypeDeclaration type, ElixirNode call) {
        ElixirNode fields = call.child(0);
        if (fields == null) return;
        List<ElixirNode> items = new ArrayList<>();
        if (fields.kind == Kind.LIST) {
            for (ElixirNode item : fields.children) {
                if (item.kind == Kind.KW_LIST) items.addAll(item.children);
                else items.add(item);
            }
        }
        else if (fields.kind == Kind.KW_LIST) {
            items.addAll(fields.children);
        }
        for (ElixirNode item : items) {
            String field;
            int nameStart = item.start;
            LangASTNode value;
            if (item.kind == Kind.ATOM) {
                field = item.value.substring(1);
                nameStart = item.start + 1;
                value = new LangNullLiteral(pos(item));
            }
            else if (item.kind == Kind.KW_PAIR) {
                field = item.value;
                value = toExpression(item.body);
            }
            else {
                continue;
            }
            LangSimpleName fieldName = name(field, nameStart, nameStart + field.length());
            LangAssignment assignment = new LangAssignment("=", fieldName, value, pos(item));
            own(assignment, fieldName);
            own(assignment, value);
            type.addAssignment(assignment);
        }
    }

    private String docText(ElixirNode value) {
        if (value.kind == Kind.BOOL || value.kind == Kind.NIL) return null;
        if (value.kind == Kind.STRING || value.kind == Kind.CHARLIST) return literalText(value);
        return text(value);
    }

    private static String literalText(ElixirNode string) {
        if (string.parts == null) return string.value;
        StringBuilder sb = new StringBuilder();
        for (StringPart part : string.parts) {
            sb.append(part.interpolation ? part.text : part.text);
        }
        return sb.toString();
    }

    private static String identifier(String text) {
        String id = text.strip().replaceAll("[^\\p{L}\\p{N}_?!]+", "_");
        return id.replaceAll("^_+|_+$", "");
    }

    private static String specName(ElixirNode spec) {
        ElixirNode head = spec;
        while (head != null && head.kind == Kind.BINARY && (head.value.equals("::") || head.value.equals("when"))) {
            head = head.child(0);
        }
        return head != null && (head.kind == Kind.CALL || head.kind == Kind.VAR) ? head.value : null;
    }

    /** the return type written in the spec, i.e., User.t for @spec get(integer) :: User.t() */
    private String specReturnType(ElixirNode spec) {
        ElixirNode node = spec;
        if (node.isBinary("when")) node = node.child(0);
        if (!node.isBinary("::")) return null;
        String type = text(node.child(1));
        type = type.replaceAll("\\s+", " ").replace("()", "").replace("%", "").replace(":", "")
                .replace("{", "tuple[").replace("}", "]");
        return type.isBlank() ? null : type;
    }

    // ---------------------------------------------------------------- functions

    private static String functionName(ElixirNode definition) {
        ElixirNode head = definition.child(0);
        if (head == null) return null;
        if (head.isBinary("when")) head = head.child(0);
        if (head.kind == Kind.CALL || head.kind == Kind.VAR) return head.value;
        if (head.kind == Kind.BINARY || head.kind == Kind.UNARY) return head.value;
        return null;
    }

    private class Clause {
        ElixirNode definition;
        String name;
        List<ElixirNode> parameters = new ArrayList<>();
        ElixirNode guard;
        ElixirNode body;
        int bodyStart;
        Map<String, ElixirNode> sections = new LinkedHashMap<>();
        ElixirNode doc;
        ElixirNode spec;
        List<ElixirNode> annotations = new ArrayList<>();
        Visibility visibility = Visibility.PUBLIC;
        boolean test;
    }

    /** Collects the clauses of the functions of a module, and merges the clauses with the same name and arity. */
    private class FunctionCollector {
        private final Map<String, List<Clause>> clauses = new LinkedHashMap<>();

        Clause add(ElixirNode definition, ElixirNode doc, List<ElixirNode> annotations) {
            Clause clause = new Clause();
            clause.definition = definition;
            clause.doc = doc;
            clause.annotations.addAll(annotations);
            clause.visibility = definition.value.endsWith("p") && !definition.value.equals("defdelegate") ? Visibility.PRIVATE : Visibility.PUBLIC;
            ElixirNode head = definition.child(0);
            if (head != null && head.isBinary("when")) {
                clause.guard = head.child(1);
                head = head.child(0);
            }
            if (head == null) {
                clause.name = "unknown";
            }
            else if (head.kind == Kind.CALL || head.kind == Kind.VAR) {
                clause.name = head.value;
                if (head.kind == Kind.CALL) clause.parameters.addAll(head.children);
            }
            else if (head.kind == Kind.BINARY || head.kind == Kind.UNARY) {
                //the definition of an operator, i.e., def left <~> right
                clause.name = head.value;
                clause.parameters.addAll(head.children);
            }
            else {
                clause.name = text(head);
            }
            if (definition.doBlock != null) {
                clause.body = definition.doBlock.get("do");
                clause.bodyStart = definition.doStart + 1;
                for (Map.Entry<String, ElixirNode> section : definition.doBlock.entrySet()) {
                    if (!section.getKey().equals("do")) clause.sections.put(section.getKey(), section.getValue());
                }
            }
            else {
                ElixirNode keywords = definition.children.size() > 1 ? definition.children.get(definition.children.size() - 1) : null;
                if (keywords != null && (keywords.kind == Kind.KW_LIST || keywords.kind == Kind.LIST)) {
                    for (ElixirNode pair : keywords.children) {
                        if (pair.kind != Kind.KW_PAIR) continue;
                        if (pair.value.equals("do")) {
                            clause.body = pair.body;
                            clause.bodyStart = pair.start + 2;
                        }
                        else if (Set.of("rescue", "catch", "after", "else").contains(pair.value)) {
                            clause.sections.put(pair.value, pair.body);
                        }
                    }
                }
            }
            String key = clause.name + "/" + clause.parameters.size();
            clauses.computeIfAbsent(key, k -> new ArrayList<>()).add(clause);
            return clause;
        }

        void addTest(ElixirNode call, String prefix, List<ElixirNode> annotations) {
            Clause clause = new Clause();
            clause.definition = call;
            clause.test = true;
            clause.annotations.addAll(annotations);
            String description = call.child(0) != null && (call.child(0).kind == Kind.STRING || call.child(0).kind == Kind.ATOM)
                    ? identifier(literalText(call.child(0))) : "";
            clause.name = call.value + "_" + prefix + description;
            clause.name = clause.name.replaceAll("_+$", "");
            //the test context, i.e., %{conn: conn} in test "x", %{conn: conn} do
            if ("test".equals(call.value) || "property".equals(call.value)) {
                if (call.children.size() > 1 && call.child(1).kind != Kind.KW_LIST) clause.parameters.add(call.child(1));
            }
            else if (!call.children.isEmpty() && call.child(0).kind != Kind.KW_LIST) {
                clause.parameters.add(call.child(0));
            }
            clause.body = doBody(call);
            clause.bodyStart = call.doStart >= 0 ? call.doStart + 1 : call.start;
            String key = clause.name + "/" + clause.parameters.size();
            //tests with the same name are distinct methods
            while (clauses.containsKey(key)) key = key + "'";
            clauses.computeIfAbsent(key, k -> new ArrayList<>()).add(clause);
        }

        List<LangMethodDeclaration> build() {
            List<LangMethodDeclaration> methods = new ArrayList<>();
            for (List<Clause> group : clauses.values()) {
                methods.add(buildMethod(group));
            }
            return methods;
        }
    }

    private LangMethodDeclaration buildMethod(List<Clause> group) {
        Clause first = group.get(0);
        Clause last = group.get(group.size() - 1);
        LangMethodDeclaration method = new LangMethodDeclaration(pos(first.definition.start, last.definition.end));
        method.setName(first.name);
        method.setVisibility(first.visibility);
        method.setStatic(false);
        //the parameters are named after the first clause that has a variable in their position, i.e., n for def f(0) and def f(n)
        int arity = first.parameters.size();
        for (int i = 0; i < arity; i++) {
            ElixirNode chosen = first.parameters.get(i);
            String parameterName = parameterName(chosen);
            //a name without the underscore of an unused variable is preferred, i.e., opts over _opts
            boolean found = false;
            for (int pass = 0; pass < 2 && !found; pass++) {
                for (Clause clause : group) {
                    String candidate = parameterName(clause.parameters.get(i));
                    if (candidate != null && !candidate.equals("_") && (pass == 1 || !candidate.startsWith("_"))) {
                        chosen = clause.parameters.get(i);
                        parameterName = candidate;
                        found = true;
                        break;
                    }
                }
            }
            //no clause names the parameter, i.e., def kind(0) and def kind(_): a synthetic name, which a Rename Parameter does not report
            if (parameterName == null) parameterName = syntheticParameterName(i);
            LangASTNode defaultValue = null;
            if (chosen.isBinary("\\\\")) {
                defaultValue = toExpression(chosen.child(1));
            }
            ElixirNode nameNode = variableOf(chosen);
            LangSimpleName simpleName = nameNode != null ? name(parameterName, nameNode.start, nameNode.end) : name(parameterName, chosen.start, chosen.end);
            LangSingleVariableDeclaration parameter = new LangSingleVariableDeclaration(simpleName, defaultValue, pos(chosen));
            parameter.setParameter(true);
            method.addParameter(parameter);
        }
        for (Clause clause : group) {
            for (ElixirNode annotation : clause.annotations) {
                LangSimpleName annotationName = name(annotation.value, annotation.start + 1, annotation.start + 1 + annotation.value.length());
                List<LangASTNode> arguments = new ArrayList<>();
                for (ElixirNode argument : annotation.children) arguments.add(toExpression(argument));
                LangAnnotation langAnnotation = new LangAnnotation(annotationName, arguments, pos(annotation));
                own(langAnnotation, annotationName);
                for (LangASTNode argument : arguments) own(langAnnotation, argument);
                method.addChild(langAnnotation);
            }
            if (clause.doc != null) {
                method.addComment(new LangComment(docText(clause.doc.child(0)), false, true, pos(clause.doc)));
            }
            if (clause.spec != null && method.getReturnTypeAnnotation() == null) {
                method.setReturnTypeAnnotation(specReturnType(clause.spec));
            }
        }
        LangBlock body;
        if (group.size() == 1) {
            body = clauseBody(first, first.bodyStart);
        }
        else {
            //the clauses are the cases of a switch of the parameters, i.e., case {a, b} do
            int start = first.bodyStart > 0 ? first.bodyStart : first.definition.start;
            body = new LangBlock(pos(start, last.definition.end));
            List<LangASTNode> subject = new ArrayList<>();
            for (LangSingleVariableDeclaration parameter : method.getParameters()) {
                LangSimpleName parameterName = parameter.getLangSimpleName();
                subject.add(new LangSimpleName(parameterName.getIdentifier(), parameterName.getPositionInfo()));
            }
            LangASTNode expression = subject.size() == 1 ? subject.get(0) : tuple(subject, first.definition.start, first.definition.end);
            List<LangCaseStatement> cases = new ArrayList<>();
            for (Clause clause : group) {
                List<LangASTNode> patterns = new ArrayList<>();
                for (ElixirNode parameter : clause.parameters) patterns.add(toExpression(parameter));
                int headEnd = clause.bodyStart > 0 ? clause.bodyStart + 1 : clause.definition.end;
                LangASTNode pattern = patterns.size() == 1 ? patterns.get(0) : tuple(patterns, clause.definition.start, headEnd);
                LangASTNode guard = clause.guard != null ? toExpression(clause.guard) : null;
                LangCaseStatement caseStatement = new LangCaseStatement(pos(clause.definition.start, headEnd), pattern, guard, null);
                caseStatement.setClauseBody(clauseBody(clause, clause.bodyStart));
                cases.add(caseStatement);
            }
            LangSwitchStatement switchStatement = new LangSwitchStatement(pos(start, last.definition.end), expression, cases);
            body.addStatement(switchStatement);
        }
        method.setBody(body);
        return method;
    }

    /** the name of a parameter that no clause names, i.e., __arg1__ for the first parameter of def kind(0) and def kind(_) */
    public static String syntheticParameterName(int index) {
        return "__arg" + (index + 1) + "__";
    }

    public static boolean isSyntheticParameterName(String name) {
        return name != null && name.matches("__arg\\d+__");
    }

    private LangTupleLiteral tuple(List<LangASTNode> elements, int start, int end) {
        LangTupleLiteral tuple = new LangTupleLiteral(pos(start, end), elements);
        for (LangASTNode element : elements) own(tuple, element);
        return tuple;
    }

    /** the variable bound by a parameter, i.e., user for user, %User{} = user and opts \\ [] */
    private static ElixirNode variableOf(ElixirNode parameter) {
        if (parameter == null) return null;
        if (parameter.kind == Kind.VAR && !parameter.value.equals("_") && !parameter.value.startsWith("__")) return parameter;
        if (parameter.isBinary("\\\\")) return variableOf(parameter.child(0));
        if (parameter.isBinary("=")) {
            ElixirNode right = parameter.child(1);
            if (right != null && right.kind == Kind.VAR && !right.value.equals("_")) return right;
            ElixirNode left = parameter.child(0);
            if (left != null && left.kind == Kind.VAR && !left.value.equals("_")) return left;
        }
        return null;
    }

    private static String parameterName(ElixirNode parameter) {
        ElixirNode variable = variableOf(parameter);
        return variable != null ? variable.value : null;
    }

    private LangBlock clauseBody(Clause clause, int bodyStart) {
        int start = bodyStart > 0 ? bodyStart : clause.definition.start;
        int end = clause.definition.end;
        LangBlock block = new LangBlock(pos(start, end));
        List<LangASTNode> statements = clause.body != null ? statementsOf(clause.body, true) : new ArrayList<>();
        if (clause.definition.isCall("defdelegate")) {
            //the delegation is a call of the function of the other module, i.e., defdelegate get(id), to: Repo
            ElixirNode to = clause.definition.keyword("to");
            ElixirNode head = clause.definition.child(0);
            if (to != null && head != null) {
                LangMethodInvocation invocation = new LangMethodInvocation(pos(head));
                ElixirNode as = clause.definition.keyword("as");
                String target = as != null && as.kind == Kind.ATOM ? as.value.substring(1) : clause.name;
                LangFieldAccess callee = new LangFieldAccess(toExpression(to), name(target, head.start, head.start + clause.name.length()), pos(head));
                invocation.setExpression(callee);
                invocation.setName(target);
                for (ElixirNode parameter : clause.parameters) invocation.addArgument(toExpression(parameter));
                LangReturnStatement returnStatement = new LangReturnStatement(pos(head));
                returnStatement.setExpression(invocation);
                statements.add(returnStatement);
            }
        }
        if (!clause.sections.isEmpty() && clause.sections.keySet().stream().anyMatch(s -> !s.equals("else"))) {
            //an implicit try, i.e., def f do ... rescue e -> ... end
            LangBlock tryBlock = new LangBlock(pos(start, clause.body != null ? clause.body.end : end));
            for (LangASTNode statement : statements) tryBlock.addStatement(statement);
            LangASTNode tryStatement = buildTry(tryBlock, clause.sections, start, end, true);
            block.addStatement(tryStatement);
        }
        else {
            for (LangASTNode statement : statements) block.addStatement(statement);
        }
        return block;
    }

    // ---------------------------------------------------------------- statements

    private List<LangASTNode> statementsOf(ElixirNode body, boolean tail) {
        List<LangASTNode> statements = new ArrayList<>();
        if (body == null) return statements;
        List<ElixirNode> expressions = body.kind == Kind.BLOCK && !body.clauses ? body.children : List.of(body);
        for (int i = 0; i < expressions.size(); i++) {
            statements.addAll(toStatements(expressions.get(i), tail && i == expressions.size() - 1));
        }
        return statements;
    }

    private LangBlock block(ElixirNode body, boolean tail, int start, int end) {
        if (body != null && body.end > body.start) {
            start = body.start;
            end = body.end;
        }
        LangBlock block = new LangBlock(pos(start, end));
        for (LangASTNode statement : statementsOf(body, tail)) {
            block.addStatement(statement);
        }
        return block;
    }

    private ElixirNode section(ElixirNode call, String name) {
        if (call.doBlock != null && call.doBlock.containsKey(name)) {
            return call.doBlock.get(name);
        }
        return call.keyword(name);
    }

    /** the statements of an expression in a block, where the last expression of a function body is returned */
    private List<LangASTNode> toStatements(ElixirNode node, boolean tail) {
        List<LangASTNode> statements = new ArrayList<>();
        LangASTNode control = controlStructure(node, tail, statements);
        if (control != null) {
            statements.add(0, control);
            return statements;
        }
        if (node.isBinary("=")) {
            LangExpressionStatement statement = new LangExpressionStatement(pos(node));
            statement.setExpression(toExpression(node));
            statements.add(statement);
            return statements;
        }
        LangASTNode expression = toExpression(node);
        if (tail) {
            LangReturnStatement returnStatement = new LangReturnStatement(pos(node));
            returnStatement.setExpression(expression);
            statements.add(returnStatement);
        }
        else {
            LangExpressionStatement statement = new LangExpressionStatement(pos(node));
            statement.setExpression(expression);
            statements.add(statement);
        }
        return statements;
    }

    /**
     * The statement of a control structure, i.e., if, case, cond, with, for, try, receive, raise, or a call with a do block,
     * or null for other expressions. The statements following the control structure, i.e., the else clauses of a with, are added to following.
     */
    private LangASTNode controlStructure(ElixirNode node, boolean tail, List<LangASTNode> following) {
        if (node.kind != Kind.CALL || node.receiver != null || node.anonymous) return null;
        switch (node.value) {
            case "if", "unless" -> {
                ElixirNode then = section(node, "do");
                if (node.children.isEmpty() || then == null) return null;
                LangASTNode condition = toExpression(node.child(0));
                if (node.value.equals("unless")) {
                    LangPrefixExpression not = new LangPrefixExpression(condition.getPositionInfo());
                    not.setOperator(OperatorEnum.NOT);
                    not.setOperand(condition);
                    condition = not;
                }
                LangBlock body = block(then, tail, node.start, node.end);
                ElixirNode otherwise = section(node, "else");
                LangBlock elseBody = otherwise != null ? block(otherwise, tail, node.start, node.end) : null;
                LangIfStatement ifStatement = new LangIfStatement(condition, body, elseBody, pos(node));
                own(ifStatement, condition);
                own(ifStatement, body);
                own(ifStatement, elseBody);
                return ifStatement;
            }
            case "case" -> {
                ElixirNode clauses = section(node, "do");
                if (node.children.isEmpty() || clauses == null) return null;
                return switchOf(toExpression(node.child(0)), clauses, null, tail, node);
            }
            case "receive" -> {
                ElixirNode clauses = section(node, "do");
                if (clauses == null) return null;
                LangSimpleName subject = name("receive", node.start, node.start + "receive".length());
                return switchOf(subject, clauses, section(node, "after"), tail, node);
            }
            case "cond" -> {
                ElixirNode clauses = section(node, "do");
                if (clauses == null || !clauses.clauses) return null;
                return condChain(clauses.children, 0, tail, node);
            }
            case "with" -> {
                ElixirNode body = section(node, "do");
                if (body == null) return null;
                List<LangASTNode> items = new ArrayList<>();
                for (ElixirNode argument : node.argumentsWithoutDoKeywords()) {
                    if (argument.kind == Kind.KW_LIST) continue;
                    LangWithContextItem item;
                    if (argument.isBinary("<-")) {
                        LangASTNode pattern = toExpression(argument.child(0));
                        LangASTNode expression = toExpression(argument.child(1));
                        item = new LangWithContextItem(pos(argument), expression, pattern);
                        own(item, pattern);
                        own(item, expression);
                    }
                    else {
                        LangASTNode expression = toExpression(argument);
                        item = new LangWithContextItem(pos(argument), expression);
                        own(item, expression);
                    }
                    items.add(item);
                }
                LangBlock block = block(body, tail, node.start, node.end);
                LangWithStatement with = new LangWithStatement(pos(node), items, block);
                own(with, block);
                ElixirNode otherwise = section(node, "else");
                if (otherwise != null && otherwise.clauses) {
                    LangSimpleName subject = name("else", otherwise.start, otherwise.start + 1);
                    following.add(switchOf(subject, otherwise, null, tail, otherwise));
                }
                return with;
            }
            case "for" -> {
                ElixirNode body = section(node, "do");
                if (body == null) return null;
                return comprehension(node, node.argumentsWithoutDoKeywords(), 0, body, tail);
            }
            case "try" -> {
                ElixirNode body = section(node, "do");
                if (body == null) return null;
                LangBlock tryBlock = block(body, tail, node.start, node.end);
                Map<String, ElixirNode> sections = new LinkedHashMap<>();
                if (node.doBlock != null) {
                    for (Map.Entry<String, ElixirNode> entry : node.doBlock.entrySet()) {
                        if (!entry.getKey().equals("do")) sections.put(entry.getKey(), entry.getValue());
                    }
                }
                return buildTry(tryBlock, sections, node.start, node.end, tail);
            }
            case "raise", "reraise", "throw", "exit" -> {
                if (node.children.isEmpty() || node.doBlock != null) return null;
                List<LangASTNode> expressions = new ArrayList<>();
                LangMethodInvocation invocation = invocation(node, node.end);
                expressions.add(invocation);
                LangThrowStatement throwStatement = new LangThrowStatement(pos(node), expressions);
                own(throwStatement, invocation);
                return throwStatement;
            }
            default -> {
                if (node.doBlock != null && node.doBlock.containsKey("do") && !FUNCTION_DEFINITIONS.contains(node.value) && !node.value.equals("defmodule")) {
                    //a macro with a do block, i.e., schema "users" do ... end or quote do ... end, whose body is a block of statements
                    ElixirNode body = node.doBlock.get("do");
                    if (body.clauses) return null;
                    int headEnd = node.doStart > node.start ? node.doStart : node.end;
                    LangMethodInvocation head = invocation(node, headEnd);
                    LangWithContextItem item = new LangWithContextItem(pos(node.start, headEnd), head);
                    own(item, head);
                    List<LangASTNode> items = new ArrayList<>();
                    items.add(item);
                    LangBlock block = block(body, false, node.doStart, node.end);
                    LangWithStatement with = new LangWithStatement(pos(node), items, block);
                    own(with, block);
                    return with;
                }
                return null;
            }
        }
    }

    private LangSwitchStatement switchOf(LangASTNode subject, ElixirNode clauses, ElixirNode after, boolean tail, ElixirNode node) {
        List<LangCaseStatement> cases = new ArrayList<>();
        List<ElixirNode> clauseList = new ArrayList<>(clauses.clauses ? clauses.children : List.of());
        if (after != null && after.clauses) clauseList.addAll(after.children);
        for (ElixirNode clause : clauseList) {
            List<LangASTNode> patterns = new ArrayList<>();
            for (ElixirNode pattern : clause.children) patterns.add(toExpression(pattern));
            int headEnd = clause.body != null && clause.body.start > clause.start ? Math.min(clause.body.start, clause.end) : clause.end;
            LangASTNode pattern = patterns.isEmpty() ? new LangNullLiteral(pos(clause.start, headEnd)) :
                    patterns.size() == 1 ? patterns.get(0) : tuple(patterns, clause.start, headEnd);
            LangASTNode guard = clause.guard != null ? toExpression(clause.guard) : null;
            LangCaseStatement caseStatement = new LangCaseStatement(pos(clause.start, headEnd), pattern, guard, null);
            caseStatement.setClauseBody(block(clause.body, tail, headEnd, clause.end));
            cases.add(caseStatement);
        }
        LangSwitchStatement switchStatement = new LangSwitchStatement(pos(node), subject, cases);
        own(switchStatement, subject);
        return switchStatement;
    }

    private LangASTNode condChain(List<ElixirNode> clauses, int index, boolean tail, ElixirNode node) {
        ElixirNode clause = clauses.get(index);
        LangBlock body = block(clause.body, tail, clause.start, clause.end);
        ElixirNode condition = clause.child(0);
        boolean isElse = condition == null || (condition.kind == Kind.BOOL && condition.value.equals("true")) || condition.kind == Kind.ATOM;
        if (isElse && index > 0) {
            return body;
        }
        LangASTNode elseBody = index + 1 < clauses.size() ? condChain(clauses, index + 1, tail, node) : null;
        LangASTNode langCondition = condition != null ? toExpression(condition) : new LangBooleanLiteral(pos(clause), true);
        int end = clauses.get(clauses.size() - 1).end;
        LangIfStatement ifStatement = new LangIfStatement(langCondition, body, elseBody, pos(index == 0 ? node.start : clause.start, index == 0 ? node.end : end));
        own(ifStatement, langCondition);
        own(ifStatement, body);
        own(ifStatement, elseBody);
        return ifStatement;
    }

    /** a for comprehension, as a for statement of each generator, and an if statement of each filter */
    private LangASTNode comprehension(ElixirNode node, List<ElixirNode> arguments, int index, ElixirNode body, boolean tail) {
        if (index >= arguments.size()) {
            return block(body, false, node.start, node.end);
        }
        ElixirNode argument = arguments.get(index);
        if (argument.kind == Kind.KW_LIST) {
            return comprehension(node, arguments, index + 1, body, tail);
        }
        LangASTNode inner = comprehension(node, arguments, index + 1, body, tail);
        LangBlock innerBlock = inner instanceof LangBlock b ? b : wrap(inner);
        if (argument.isBinary("<-")) {
            List<LangSingleVariableDeclaration> initializers = new ArrayList<>();
            for (ElixirNode variable : variables(argument.child(0))) {
                LangSimpleName simpleName = name(variable.value, variable.start, variable.end);
                initializers.add(new LangSingleVariableDeclaration(simpleName, null, pos(variable)));
            }
            if (initializers.isEmpty()) {
                ElixirNode pattern = argument.child(0);
                initializers.add(new LangSingleVariableDeclaration(name("_", pattern.start, pattern.end), null, pos(pattern)));
            }
            LangASTNode enumerable = toExpression(argument.child(1));
            int start = index == 0 ? node.start : argument.start;
            LangForStatement forStatement = new LangForStatement(initializers, enumerable, new ArrayList<>(), innerBlock, null, pos(start, node.end));
            for (LangSingleVariableDeclaration initializer : initializers) own(forStatement, initializer);
            own(forStatement, enumerable);
            own(forStatement, innerBlock);
            return forStatement;
        }
        //a filter
        LangASTNode condition = toExpression(argument);
        LangIfStatement ifStatement = new LangIfStatement(condition, innerBlock, null, pos(argument.start, node.end));
        own(ifStatement, condition);
        own(ifStatement, innerBlock);
        return ifStatement;
    }

    private LangBlock wrap(LangASTNode statement) {
        LangBlock block = new LangBlock(statement.getPositionInfo());
        block.addStatement(statement);
        return block;
    }

    private LangASTNode buildTry(LangBlock tryBlock, Map<String, ElixirNode> sections, int start, int end, boolean tail) {
        List<LangCatchClause> catchClauses = new ArrayList<>();
        for (String kind : List.of("rescue", "catch")) {
            ElixirNode section = sections.get(kind);
            if (section == null) continue;
            List<ElixirNode> clauses = section.clauses ? section.children : List.of();
            for (ElixirNode clause : clauses) {
                LangCatchClause catchClause = new LangCatchClause(pos(clause));
                ElixirNode pattern = clause.child(clause.children.size() - 1);
                if (kind.equals("rescue") && pattern != null) {
                    //e in [ArgumentError, KeyError], e in ArgumentError, ArgumentError or e
                    if (pattern.isBinary("in")) {
                        ElixirNode variable = pattern.child(0);
                        if (variable.kind == Kind.VAR) catchClause.setExceptionVariable(name(variable.value, variable.start, variable.end));
                        ElixirNode types = pattern.child(1);
                        for (ElixirNode type : types.kind == Kind.LIST ? types.children : List.of(types)) {
                            catchClause.addExceptionType(name(text(type), type.start, type.end));
                        }
                    }
                    else if (pattern.kind == Kind.ALIAS) {
                        catchClause.addExceptionType(name(pattern.value, pattern.start, pattern.end));
                    }
                    else if (pattern.kind == Kind.VAR) {
                        catchClause.setExceptionVariable(name(pattern.value, pattern.start, pattern.end));
                    }
                }
                else if (pattern != null && pattern.kind == Kind.VAR) {
                    catchClause.setExceptionVariable(name(pattern.value, pattern.start, pattern.end));
                }
                catchClause.setBody(block(clause.body, tail, clause.start, clause.end));
                catchClauses.add(catchClause);
            }
        }
        LangBlock elseBlock = null;
        ElixirNode otherwise = sections.get("else");
        if (otherwise != null) {
            elseBlock = new LangBlock(pos(otherwise));
            if (otherwise.clauses) {
                for (ElixirNode clause : otherwise.children) {
                    for (LangASTNode statement : statementsOf(clause.body, tail)) elseBlock.addStatement(statement);
                }
            }
        }
        LangBlock finallyBlock = sections.containsKey("after") ? block(sections.get("after"), false, start, end) : null;
        LangTryStatement tryStatement = new LangTryStatement(pos(start, end), tryBlock, catchClauses, elseBlock, finallyBlock);
        own(tryStatement, tryBlock);
        own(tryStatement, elseBlock);
        own(tryStatement, finallyBlock);
        return tryStatement;
    }

    /** the variables bound by a pattern, i.e., key and value in {key, value} */
    private static List<ElixirNode> variables(ElixirNode pattern) {
        List<ElixirNode> variables = new ArrayList<>();
        collectVariables(pattern, variables, new LinkedHashSet<>());
        return variables;
    }

    private static void collectVariables(ElixirNode node, List<ElixirNode> variables, Set<String> names) {
        if (node == null) return;
        switch (node.kind) {
            case VAR -> {
                if (!node.value.startsWith("_") && names.add(node.value)) variables.add(node);
            }
            case UNARY -> {
                //a pinned variable is not bound, i.e., ^id
                if (!node.value.equals("^")) node.children.forEach(c -> collectVariables(c, variables, names));
            }
            case KW_PAIR -> collectVariables(node.body, variables, names);
            case CALL, ATTRIBUTE -> {
            }
            default -> node.children.forEach(c -> collectVariables(c, variables, names));
        }
    }

    // ---------------------------------------------------------------- expressions

    private LangASTNode toExpression(ElixirNode node) {
        if (node == null) {
            return new LangNullLiteral(pos(0, 1));
        }
        switch (node.kind) {
            case VAR, ALIAS, CAPTURE_ARG:
                return name(node.value, node.start, node.end);
            case ATOM, SIGIL:
                return new LangStringLiteral(pos(node), node.value);
            case NUMBER, CHAR:
                return new LangNumberLiteral(pos(node), node.value);
            case BOOL:
                return new LangBooleanLiteral(pos(node), node.value.equals("true"));
            case NIL:
                return new LangNullLiteral(pos(node));
            case STRING, CHARLIST:
                return string(node);
            case LIST, BITSTRING: {
                if (node.kind == Kind.LIST && node.children.size() == 1 && node.child(0).kind == Kind.KW_LIST) {
                    return toExpression(node.child(0));
                }
                List<LangASTNode> elements = new ArrayList<>();
                for (ElixirNode child : node.children) elements.add(toExpression(child));
                LangListLiteral list = new LangListLiteral(pos(node), elements);
                for (LangASTNode element : elements) own(list, element);
                return list;
            }
            case TUPLE: {
                List<LangASTNode> elements = new ArrayList<>();
                for (ElixirNode child : node.children) elements.add(toExpression(child));
                LangTupleLiteral tuple = tuple(elements, node.start, node.end);
                tuple.setParenthesized(true);
                return tuple;
            }
            case KW_LIST, KW_PAIR, MAP:
                return dictionary(node);
            case STRUCT: {
                //a struct is the creation of an object of the struct type, i.e., %User{name: name}
                LangMethodInvocation creation = new LangMethodInvocation(pos(node));
                ElixirNode structName = node.receiver;
                LangSimpleName type = name(structName.kind == Kind.ATTRIBUTE ? "@" + structName.value : text(structName), structName.start, structName.end);
                creation.setExpression(type);
                creation.setName(type.getIdentifier());
                List<ElixirNode> entries = new ArrayList<>();
                for (ElixirNode child : node.children) {
                    if (child.isBinary("|") && child.children.size() == 1) creation.addArgument(toExpression(child.child(0)));
                    else entries.add(child);
                }
                ElixirNode fields = new ElixirNode(Kind.MAP, null, structName.end, node.end);
                fields.children.addAll(entries);
                creation.addArgument(dictionary(fields));
                return creation;
            }
            case CALL:
                return call(node);
            case BINARY:
                return binary(node);
            case UNARY: {
                LangASTNode operand = toExpression(node.child(0));
                LangPrefixExpression prefix = new LangPrefixExpression(pos(node));
                prefix.setOperator(switch (node.value) {
                    case "-" -> OperatorEnum.MINUS;
                    case "+" -> OperatorEnum.PLUS;
                    case "!" -> OperatorEnum.BANG;
                    case "not" -> OperatorEnum.NOT;
                    case "^" -> OperatorEnum.PIN;
                    case "~~~" -> OperatorEnum.BITWISE_NOT_ALT;
                    default -> OperatorEnum.CAPTURE;
                });
                prefix.setOperand(operand);
                return prefix;
            }
            case ACCESS: {
                LangASTNode target = toExpression(node.receiver);
                LangASTNode key = toExpression(node.child(0));
                LangIndexAccess access = new LangIndexAccess(pos(node), target, key);
                own(access, target);
                own(access, key);
                return access;
            }
            case ATTRIBUTE: {
                //a module attribute is read like an attribute of the module, i.e., @timeout is self.timeout
                if (!node.children.isEmpty()) {
                    LangSimpleName attributeName = name("@" + node.value, node.start, node.start + 1 + node.value.length());
                    LangASTNode value = toExpression(node.child(0));
                    LangAssignment assignment = new LangAssignment("=", attributeName, value, pos(node));
                    own(assignment, attributeName);
                    own(assignment, value);
                    return assignment;
                }
                LangSimpleName self = name("self", node.start, node.start + 1);
                LangSimpleName attributeName = name(node.value, node.start + 1, node.end);
                return new LangFieldAccess(self, attributeName, pos(node));
            }
            case FN:
                return lambda(node);
            case BLOCK: {
                if (node.children.size() == 1 && !node.clauses) return toExpression(node.child(0));
                if (node.clauses) return name(text(node).replaceAll("\\s+", " "), node.start, node.end);
                LangBlock block = new LangBlock(pos(node));
                for (LangASTNode statement : statementsOf(node, false)) block.addStatement(statement);
                return block;
            }
            default:
                return name(text(node).replaceAll("\\s+", " "), node.start, node.end);
        }
    }

    private LangASTNode string(ElixirNode node) {
        List<StringPart> parts = node.parts != null ? node.parts : List.of();
        boolean interpolated = parts.stream().anyMatch(p -> p.interpolation);
        if (!interpolated) {
            StringBuilder sb = new StringBuilder();
            for (StringPart part : parts) sb.append(part.text);
            return new LangStringLiteral(pos(node), sb.toString());
        }
        List<LangTemplateExpressionPart> templateParts = new ArrayList<>();
        int interpolation = 0;
        for (StringPart part : parts) {
            LangASTNode expression;
            if (part.interpolation) {
                expression = interpolation < node.interpolations.size() ? toExpression(node.interpolations.get(interpolation)) : new LangNullLiteral(pos(part.start, part.end));
                interpolation++;
            }
            else {
                expression = new LangStringLiteral(pos(part.start, part.end), part.text);
            }
            LangTemplateExpressionPart templatePart = new LangTemplateExpressionPart(pos(part.start, part.end), expression, null);
            own(templatePart, expression);
            templateParts.add(templatePart);
        }
        LangTemplateStringExpression template = new LangTemplateStringExpression(pos(node), LangTemplateStringExpression.TemplateStringKind.FSTRING, templateParts);
        for (LangTemplateExpressionPart part : templateParts) own(template, part);
        return template;
    }

    private LangASTNode dictionary(ElixirNode node) {
        LangDictionaryLiteral dictionary = new LangDictionaryLiteral(pos(node));
        List<ElixirNode> entries = node.kind == Kind.KW_PAIR ? List.of(node) : node.children;
        for (ElixirNode entry : entries) {
            if (entry.kind == Kind.KW_PAIR) {
                LangStringLiteral key = new LangStringLiteral(pos(entry.start, entry.start + Math.max(1, entry.value.length())), entry.value);
                dictionary.addEntry(key, toExpression(entry.body), pos(entry));
            }
            else if (entry.isBinary("=>")) {
                dictionary.addEntry(toExpression(entry.child(0)), toExpression(entry.child(1)), pos(entry));
            }
            else if (entry.kind == Kind.KW_LIST) {
                for (ElixirNode pair : entry.children) {
                    LangStringLiteral key = new LangStringLiteral(pos(pair.start, pair.start + Math.max(1, pair.value.length())), pair.value);
                    dictionary.addEntry(key, toExpression(pair.body), pos(pair));
                }
            }
            else {
                LangASTNode value = toExpression(entry);
                dictionary.addEntry(value, value, pos(entry));
            }
        }
        if (node.kind == Kind.MAP && node.receiver != null) {
            //an update of a map, i.e., %{user | name: name}, as the map with the new entries
            LangASTNode map = toExpression(node.receiver);
            LangInfixExpression update = new LangInfixExpression(map, OperatorEnum.BITWISE_OR, dictionary, pos(node));
            own(update, map);
            own(update, dictionary);
            return update;
        }
        return dictionary;
    }

    /** the invocation of a call, without its do block, ending at end */
    private LangMethodInvocation invocation(ElixirNode node, int end) {
        LangMethodInvocation invocation = new LangMethodInvocation(pos(node.start, end));
        String functionName = node.value != null ? node.value : "fun";
        if (node.anonymous) {
            //fun.(x) is a call of the function bound to fun
            LangASTNode callee = node.receiver.kind == Kind.VAR ? name(node.receiver.value, node.receiver.start, node.receiver.end) : toExpression(node.receiver);
            invocation.setExpression(callee);
            invocation.setName(functionName);
        }
        else if (node.receiver != null) {
            LangASTNode receiver = toExpression(node.receiver);
            int nameStart = Math.max(node.receiver.end + 1, node.start);
            int nameEnd = Math.min(nameStart + functionName.length(), Math.max(end, nameStart + 1));
            LangFieldAccess callee = new LangFieldAccess(receiver, name(functionName, nameStart, nameEnd), pos(node.start, nameEnd));
            invocation.setExpression(callee);
            invocation.setName(functionName);
        }
        else {
            invocation.setExpression(name(functionName, node.start, node.start + functionName.length()));
            invocation.setName(functionName);
        }
        for (ElixirNode argument : node.children) {
            invocation.addArgument(toExpression(argument));
        }
        if (invocation.getArguments() == null) {
            invocation.setArguments(new ArrayList<>());
        }
        return invocation;
    }

    private LangASTNode call(ElixirNode node) {
        if ("{}".equals(node.value) && node.receiver != null) {
            //a multi alias, i.e., MyApp.{A, B}
            return name(text(node), node.start, node.end);
        }
        if (node.receiver != null && !node.anonymous && !node.parens && node.children.isEmpty() && node.doBlock == null
                && node.receiver.kind != Kind.ALIAS && node.receiver.kind != Kind.ATOM) {
            //a field access, i.e., user.name
            LangASTNode receiver = toExpression(node.receiver);
            int nameStart = Math.max(node.end - node.value.length(), node.start);
            return new LangFieldAccess(receiver, name(node.value, nameStart, node.end), pos(node));
        }
        List<LangASTNode> following = new ArrayList<>();
        LangASTNode control = controlStructure(node, false, following);
        if (control != null && following.isEmpty()) {
            //an if as a value, i.e., x = if a, do: b, else: c
            if (control instanceof LangIfStatement ifStatement && ifStatement.getElseBody() instanceof LangBlock elseBlock
                    && ifStatement.getBody() instanceof LangBlock thenBlock && thenBlock.getStatements().size() == 1 && elseBlock.getStatements().size() == 1
                    && thenBlock.getStatements().get(0) instanceof LangExpressionStatement thenStatement
                    && elseBlock.getStatements().get(0) instanceof LangExpressionStatement elseStatement) {
                LangASTNode condition = ifStatement.getCondition();
                LangASTNode thenExpression = thenStatement.getExpression();
                LangASTNode elseExpression = elseStatement.getExpression();
                condition.setParent(null);
                thenExpression.setParent(null);
                elseExpression.setParent(null);
                LangTernaryExpression ternary = new LangTernaryExpression(pos(node), condition, thenExpression, elseExpression);
                own(ternary, condition);
                own(ternary, thenExpression);
                own(ternary, elseExpression);
                return ternary;
            }
            return control;
        }
        int end = node.doStart > node.start ? node.doStart : node.end;
        LangMethodInvocation invocation = invocation(node, end);
        if (node.doBlock != null && node.doBlock.containsKey("do")) {
            //the do block of a call as a value is a function argument, i.e., quote do ... end
            ElixirNode body = node.doBlock.get("do");
            LangBlock block = block(body, true, node.doStart, node.end);
            LangLambdaExpression lambda = new LangLambdaExpression(pos(node.doStart, node.end), new ArrayList<>(), block);
            invocation.addArgument(lambda);
        }
        return invocation;
    }

    private LangASTNode binary(ElixirNode node) {
        String op = node.value;
        ElixirNode left = node.child(0);
        ElixirNode right = node.child(1);
        if (op.equals("|>")) {
            //a pipe is a call with the piped value as first argument, i.e., user |> Repo.preload(:posts) is Repo.preload(user, :posts)
            if (right != null && (right.kind == Kind.CALL || right.kind == Kind.VAR) && !"{}".equals(right.value)) {
                ElixirNode call = right;
                if (right.kind == Kind.VAR) {
                    call = new ElixirNode(Kind.CALL, right.value, right.start, right.end);
                }
                int end = call.doStart > call.start ? call.doStart : call.end;
                LangMethodInvocation invocation = invocation(call, end);
                LangASTNode piped = toExpression(left);
                List<LangASTNode> arguments = new ArrayList<>();
                arguments.add(piped);
                arguments.addAll(invocation.getArguments());
                LangMethodInvocation pipe = new LangMethodInvocation(pos(node));
                LangASTNode callee = invocation.getExpression();
                callee.setParent(null);
                pipe.setExpression(callee);
                pipe.setName(invocation.getName());
                for (LangASTNode argument : arguments) {
                    argument.setParent(null);
                    pipe.addArgument(argument);
                }
                return pipe;
            }
        }
        LangASTNode leftExpression = toExpression(left);
        LangASTNode rightExpression = toExpression(right);
        if (op.equals("=")) {
            LangAssignment assignment = new LangAssignment("=", leftExpression, rightExpression, pos(node));
            own(assignment, leftExpression);
            own(assignment, rightExpression);
            return assignment;
        }
        OperatorEnum operator = switch (op) {
            case "+" -> OperatorEnum.PLUS;
            case "-" -> OperatorEnum.MINUS;
            case "*" -> OperatorEnum.MULTIPLY;
            case "/" -> OperatorEnum.DIVIDE;
            case "**" -> OperatorEnum.POWER;
            case "//" -> OperatorEnum.FLOOR_DIVIDE;
            case "==" -> OperatorEnum.EQUAL;
            case "!=" -> OperatorEnum.NOT_EQUAL;
            case "===" -> OperatorEnum.STRICT_EQUAL;
            case "!==" -> OperatorEnum.STRICT_NOT_EQUAL;
            case "<" -> OperatorEnum.LESS_THAN;
            case ">" -> OperatorEnum.GREATER_THAN;
            case "<=" -> OperatorEnum.LESS_EQUAL;
            case ">=" -> OperatorEnum.GREATER_EQUAL;
            case "=~" -> OperatorEnum.MATCH_REGEX;
            case "and" -> OperatorEnum.AND;
            case "or" -> OperatorEnum.OR;
            case "&&" -> OperatorEnum.SHORT_CIRCUIT_AND;
            case "||" -> OperatorEnum.SHORT_CIRCUIT_OR;
            case "in" -> OperatorEnum.IN;
            case "not in" -> OperatorEnum.NOT_IN;
            case "<>" -> OperatorEnum.NOT_EQUAL_ALT;
            case "++" -> OperatorEnum.INCREMENT;
            case "--" -> OperatorEnum.DECREMENT;
            case "+++" -> OperatorEnum.LIST_CONCAT_ALT;
            case "---" -> OperatorEnum.LIST_SUBTRACT_ALT;
            case ".." -> OperatorEnum.RANGE;
            case "|>" -> OperatorEnum.PIPE;
            case "|" -> OperatorEnum.BITWISE_OR;
            case "when" -> OperatorEnum.WHEN;
            case "::" -> OperatorEnum.TYPE_OPERATOR;
            case "<-" -> OperatorEnum.LEFT_ARROW;
            case "\\\\" -> OperatorEnum.DEFAULT_ARGUMENT;
            case "=>" -> OperatorEnum.FAT_ARROW;
            case "&&&" -> OperatorEnum.BITWISE_AND_ALT;
            case "|||" -> OperatorEnum.BITWISE_OR_ALT;
            case "^^^" -> OperatorEnum.BITWISE_XOR_ALT;
            case "<<<" -> OperatorEnum.LEFT_SHIFT_ALT;
            case ">>>" -> OperatorEnum.RIGHT_SHIFT_ALT;
            case "~>" -> OperatorEnum.CUSTOM_RIGHT_ARROW;
            case "<~" -> OperatorEnum.CUSTOM_LEFT_ARROW;
            case "~>>" -> OperatorEnum.CUSTOM_DOUBLE_RIGHT_ARROW;
            case "<<~" -> OperatorEnum.CUSTOM_DOUBLE_LEFT_ARROW;
            case "<~>" -> OperatorEnum.CUSTOM_BOTH_ARROWS;
            case "<|>" -> OperatorEnum.CUSTOM_PIPE_ARROWS;
            default -> OperatorEnum.PIPE;
        };
        LangInfixExpression infix = new LangInfixExpression(leftExpression, operator, rightExpression, pos(node));
        own(infix, leftExpression);
        own(infix, rightExpression);
        return infix;
    }

    private LangASTNode lambda(ElixirNode fn) {
        List<ElixirNode> clauses = fn.children;
        if (clauses.isEmpty()) {
            return new LangLambdaExpression(pos(fn), new ArrayList<>(), new LangBlock(pos(fn)));
        }
        ElixirNode first = clauses.get(0);
        List<LangASTNode> parameters = new ArrayList<>();
        int arity = first.children.size();
        for (int i = 0; i < arity; i++) {
            ElixirNode chosen = first.children.get(i);
            String parameterName = parameterName(chosen);
            for (ElixirNode clause : clauses) {
                if (clause.children.size() > i && parameterName(clause.child(i)) != null) {
                    chosen = clause.child(i);
                    parameterName = parameterName(chosen);
                    break;
                }
            }
            if (parameterName == null && clauses.size() == 1) {
                //a destructuring parameter declares its variables, i.e., key and value in fn {key, value} -> ... end
                for (ElixirNode variable : variables(chosen)) {
                    parameters.add(new LangSingleVariableDeclaration(name(variable.value, variable.start, variable.end), null, pos(variable)));
                }
                continue;
            }
            if (parameterName == null) parameterName = "arg" + (i + 1);
            ElixirNode variable = variableOf(chosen);
            LangSimpleName simpleName = variable != null ? name(parameterName, variable.start, variable.end) : name(parameterName, chosen.start, chosen.end);
            LangSingleVariableDeclaration parameter = new LangSingleVariableDeclaration(simpleName, null, pos(chosen));
            parameter.setParameter(true);
            parameters.add(parameter);
        }
        LangASTNode body;
        if (clauses.size() == 1) {
            ElixirNode clauseBody = first.body;
            List<ElixirNode> expressions = clauseBody != null ? clauseBody.children : List.of();
            if (expressions.size() == 1 && controlStructure(expressions.get(0), true, new ArrayList<>()) == null && !expressions.get(0).isBinary("=")) {
                body = toExpression(expressions.get(0));
                if (!(body instanceof LangExpression)) {
                    body = block(clauseBody, true, fn.start, fn.end);
                }
            }
            else {
                body = block(clauseBody, true, first.end, fn.end);
            }
        }
        else {
            List<LangASTNode> subject = new ArrayList<>();
            for (LangASTNode parameter : parameters) {
                LangSimpleName parameterName = ((LangSingleVariableDeclaration) parameter).getLangSimpleName();
                subject.add(new LangSimpleName(parameterName.getIdentifier(), parameterName.getPositionInfo()));
            }
            LangASTNode expression = subject.size() == 1 ? subject.get(0) : tuple(subject, first.start, first.end);
            ElixirNode clauseBlock = new ElixirNode(Kind.BLOCK, null, first.start, fn.end);
            clauseBlock.clauses = true;
            clauseBlock.children.addAll(clauses);
            LangBlock block = new LangBlock(pos(first.start, fn.end));
            block.addStatement(switchOf(expression, clauseBlock, null, true, clauseBlock));
            body = block;
        }
        LangLambdaExpression lambda = new LangLambdaExpression(pos(fn), parameters, body);
        return lambda;
    }
}
