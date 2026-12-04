# Refactoring Support History
Currently, it supports the detection of the following refactorings:

**<ins>supported by RefactoringMiner 1.0 and newer versions</ins>**

1. Extract Method
2. Inline Method
3. Rename Method
4. Move Method
5. Move Attribute
6. Pull Up Method
7. Pull Up Attribute
8. Push Down Method
9. Push Down Attribute
10. Extract Superclass
11. Extract Interface
12. Move Class
13. Rename Class
14. Extract and Move Method
15. Rename Package ~~Change Package (Move, Rename, Split, Merge)~~

**<ins>supported by RefactoringMiner 2.0 and newer versions</ins>**

16. Move and Rename Class
17. Extract Class
18. Extract Subclass
19. Extract Variable
20. Inline Variable
21. Parameterize Variable
22. Rename Variable
23. Rename Parameter
24. Rename Attribute
25. Move and Rename Attribute
26. Replace Variable with Attribute
27. Replace Attribute (with Attribute)
28. Merge Variable
29. Merge Parameter
30. Merge Attribute
31. Split Variable
32. Split Parameter
33. Split Attribute
34. Change Variable Type
35. Change Parameter Type
36. Change Return Type
37. Change Attribute Type
38. Extract Attribute
39. Move and Rename Method
40. Move and Inline Method

**<ins>supported by RefactoringMiner 2.1 and newer versions</ins>**

41. Add Method Annotation
42. Remove Method Annotation
43. Modify Method Annotation
44. Add Attribute Annotation
45. Remove Attribute Annotation
46. Modify Attribute Annotation
47. Add Class Annotation
48. Remove Class Annotation
49. Modify Class Annotation
50. Add Parameter Annotation
51. Remove Parameter Annotation
52. Modify Parameter Annotation
53. Add Variable Annotation
54. Remove Variable Annotation
55. Modify Variable Annotation
56. Add Parameter
57. Remove Parameter
58. Reorder Parameter
59. Add Thrown Exception Type
60. Remove Thrown Exception Type
61. Change Thrown Exception Type
62. Change Method Access Modifier

**<ins>supported by RefactoringMiner 2.2 and newer versions</ins>**

63. Change Attribute Access Modifier
64. Encapsulate Attribute
65. Parameterize Attribute
66. Replace Attribute with Variable
67. Add Method Modifier (`final`, `static`, `abstract`, `synchronized`)
68. Remove Method Modifier (`final`, `static`, `abstract`, `synchronized`)
69. Add Attribute Modifier (`final`, `static`, `transient`, `volatile`)
70. Remove Attribute Modifier (`final`, `static`, `transient`, `volatile`)
71. Add Variable Modifier (`final`)
72. Add Parameter Modifier (`final`)
73. Remove Variable Modifier (`final`)
74. Remove Parameter Modifier (`final`)
75. Change Class Access Modifier
76. Add Class Modifier (`final`, `static`, `abstract`)
77. Remove Class Modifier (`final`, `static`, `abstract`)
78. Move Package
79. Split Package
80. Merge Package
81. Localize Parameter
82. Change Type Declaration Kind (`class`, `interface`, `enum`, `annotation`, `record`)
83. Collapse Hierarchy
84. Replace Loop with Pipeline
85. Replace Anonymous with Lambda

**<ins>supported by RefactoringMiner 2.3 and newer versions</ins>**

86. Merge Class
87. Inline Attribute
88. Replace Pipeline with Loop

**<ins>supported by RefactoringMiner 2.4 and newer versions</ins>**

89. Split Class
90. Split Conditional
91. Invert Condition
92. Merge Conditional
93. Merge Catch
94. Merge Method
95. Split Method

**<ins>supported by RefactoringMiner 3.0 and newer versions</ins>**

96. Move Code (between methods)
97. Replace Anonymous with Class
98. Parameterize Test (JUnit 5 @ParameterizedTest with @ValueSource, @CsvSource, @CsvFileSource, @EnumSource, @MethodSource, @ArgumentsSource, @NullSource, @EmptySource, @NullAndEmptySource, or a custom @...Source)
99. Assert Throws
100. Replace Generic With Diamond
101. Try With Resources
102. Replace Conditional With Ternary
103. Assert Timeout
104. Replace Conditional with Assumption
105. Extract Fixture
106. Replace Assertion with Assumption
107. Replace Ignore with Assumption

**<ins>supported by RefactoringMiner 3.1 and newer versions</ins>**

108. Move Annotation

**<ins>supported by RefactoringMiner 3.2 and newer versions</ins>**

109. Migrate Parameterized Test (JUnit 4 @RunWith(Parameterized.class) to JUnit 5 @ParameterizedTest)
110. Split Fixture
111. Extract Type Alias (TypeScript inline object type to a type alias)

**<ins>supported by RefactoringMiner 3.3 and newer versions</ins>**

Elixir support (initial version, developed with Claude, still needs manual validation): the refactorings of the [catalog of Elixir refactorings](https://github.com/lucasvegi/Elixir-Refactorings), with their name in the catalog in parentheses. The output of a refactoring of Elixir code also has its name in the catalog (`catalogName` in the JSON output), including the refactorings of the types above that the catalog names too, i.e., Extract Attribute is "Extract constant" and Inline Variable is "Temporary variable elimination".

112. Transform Nested If Into Cond (Transform nested "if" statements into a "cond")
113. Transform If With Pattern Matching Into Case (Transform "if" statements using pattern matching into a "case")
114. Transform Negated Unless Into If (Transform "unless" with negated conditions into "if")
115. Remove Single Pipe (Remove single pipe)
116. Replace Function Call With Raw Value In Pipeline Start (Replace function call with raw value in a pipeline start)
117. Replace Enum With Stream (Replace "Enum" collections with "Stream")
118. Default Value For Absent Key In Map (Default value for an absent key in a Map)
119. Simplify Check By Using Truthness Condition (Simplifying checks by using truthness condition)
120. Reduce Boolean Equality Expression (Reducing a boolean equality expression)
121. Alias Expansion (Alias expansion)
122. Introduce Pattern Matching Over Parameter (Introduce pattern matching over a parameter)
123. Function Clauses To Case Clauses (Function clauses to/from case clauses)
124. Struct Guard To Matching (Struct guard to matching)
125. Turn Anonymous Into Local Function (Turning anonymous into local functions)
126. Transform To List Comprehension (Transform to list comprehension)
127. Nested List Functions To Comprehension (Nested list functions to comprehension)
128. List Comprehension Simplification (List comprehension simplifications)
129. Move With Clauses Without Pattern Matching (Moving "with" clauses without pattern matching)
130. Remove Redundant Last Clause In With (Remove redundant last clause in "with")
131. Move Expression Out Of Case (Move expression out of case)
132. Eliminate Single Branch (Eliminate single branch)
133. Replace Nested Conditional In Case With Guards (Replace a nested conditional in a "case" statement with guards)
134. Transform List Appends And Subtracts (Transforming list appends and subtracts)
135. Improve List Appending Performance (Improving list appending performance)
136. Replace Pipeline With Function (Replace pipeline with a function)
137. Replace Meta With Normal Function Application (From meta to normal function application)
138. Remove Unnecessary Length (Remove unnecessary calls to length/1)
139. Remove Import (Remove import attributes)
140. Introduce Import (Introduce import)
141. Add Function Specification (Typing parameters and return values)
142. Equality Guard To Pattern Matching (Equality guard to pattern matching)
143. Simplify Guard Sequence (Simplifying guard sequences)
144. Eliminate Struct Field Access (Struct field access elimination)
145. Simplify Nested Struct Matching (Simplifying pattern matching with nested structs)
146. Introduce Enum Map (Introduce Enum.map/2)
147. Merge Matches Into List Pattern (Merging match expressions into a list pattern)
148. Remove Nested Conditional In Function Call (Remove nested conditional statements in function calls)
149. Simplify Ecto Schema Fields (Simplifying Ecto schema fields validation)
150. Remove Dead Code (Remove dead code)
151. Introduce Duplicate Definition (Introduce a temporary duplicate definition)
152. Introduce Overloading (Introduce overloading)
153. Reuse Static Structure (Static structure reuse)
154. Widen Definition Scope (Widen or narrow definition scope)
155. Convert Closure (Closure conversion)
156. Define Map Subset (Defining a subset of a Map)
157. Modify Map Keys (Modifying keys in a Map)
158. Pipeline Using With (Pipeline using "with")
159. Group Parameters In Tuple (Grouping parameters in tuple)
160. Inline Macro (Inline macro)
161. Tuple To Struct (From tuple to struct)
162. Guards To Conditionals (Converts guards to conditionals)
163. Add Type Declaration (Add type declarations and contracts)
164. Introduce Process (Introduce processes)
165. Add Tag To Messages (Add a tag to messages)
166. Register Process (Register a process)
167. Extract Behaviour (Behaviour extraction)
168. Inline Behaviour (Behaviour inlining)

Elixir files can also be read with the official Elixir parser (Elixir 1.18 or later), with `-Drm.elixir.parser=official`; on the 10 most popular Elixir repositories, its trees are the same as those of the hand-written parser for 99.4% of the files, and it detects the same refactorings, except 42 false ones that the hand-written parser finds in files it misreads, and 3 that only the official parser finds (see [the comparison](accuracy.md#official-elixir-parser), [how to](how-to.md#how-to-read-elixir-files-with-the-official-elixir-parser)).
