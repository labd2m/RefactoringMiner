# Current precision and recall

## Java Benchmark 1
**Source**: Nikolaos Tsantalis, Ameya Ketkar, and Danny Dig, "RefactoringMiner 2.0," IEEE Transactions on Software Engineering, vol. 48, no. 3, pp. 930-950, March 2022.

**Properties**: 548 commits from 188 open-source projects

**Commit dates**: between June 8th and August 7th, 2015

**File**: [data.json](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/resources/oracle/data.json)

The original benchmark has been extended by adding newly supported refactoring types by RefactoringMiner.
As of **November 29, 2026** the precision and recall of RefactoringMiner on this benchmark is:

| Refactoring Type | TP | FP | FN | Precision | Recall |
|:-----------------------|-----------:|--------:|--------:|--------:|--------:|
|**Total**|12725  | 13  | 211  | 0.999  | 0.984|
|Extract Method|1021  |  1  | 20  | 0.999  | 0.981|
|Rename Class|56  |  0  |  2  | 1.000  | 0.966|
|Move Attribute|260  |  0  |  8  | 1.000  | 0.970|
|Move And Rename Attribute|12  |  0  |  0  | 1.000  | 1.000|
|Replace Attribute| 1  |  0  |  0  | 1.000  | 1.000|
|Rename Method|407  |  2  | 19  | 0.995  | 0.955|
|Inline Method|120  |  0  |  1  | 1.000  | 0.992|
|Move Method|391  |  3  |  5  | 0.992  | 0.987|
|Move And Rename Method|131  |  0  |  4  | 1.000  | 0.970|
|Pull Up Method|287  |  0  |  5  | 1.000  | 0.983|
|Move Class|1095  |  0  |  4  | 1.000  | 0.996|
|Move And Rename Class|38  |  0  |  1  | 1.000  | 0.974|
|Move Source Folder| 3  |  0  |  0  | 1.000  | 1.000|
|Pull Up Attribute|147  |  0  |  1  | 1.000  | 0.993|
|Push Down Attribute|35  |  0  |  0  | 1.000  | 1.000|
|Push Down Method|47  |  0  |  0  | 1.000  | 1.000|
|Extract Interface|22  |  0  |  0  | 1.000  | 1.000|
|Extract Superclass|76  |  0  |  0  | 1.000  | 1.000|
|Extract Subclass| 4  |  0  |  0  | 1.000  | 1.000|
|Extract Class|109  |  0  |  0  | 1.000  | 1.000|
|Extract And Move Method|138  |  0  | 59  | 1.000  | 0.701|
|Move And Inline Method|13  |  0  |  4  | 1.000  | 0.765|
|Replace Anonymous With Class| 8  |  0  |  0  | 1.000  | 1.000|
|Rename Package|16  |  0  |  0  | 1.000  | 1.000|
|Move Package|10  |  0  |  0  | 1.000  | 1.000|
|Extract Variable|326  |  0  |  0  | 1.000  | 1.000|
|Extract Attribute|32  |  0  |  0  | 1.000  | 1.000|
|Inline Variable|149  |  0  |  0  | 1.000  | 1.000|
|Inline Attribute| 9  |  0  |  0  | 1.000  | 1.000|
|Rename Variable|349  |  2  | 11  | 0.994  | 0.969|
|Rename Parameter|513  |  2  | 24  | 0.996  | 0.955|
|Rename Attribute|148  |  0  |  8  | 1.000  | 0.949|
|Merge Variable| 6  |  0  |  0  | 1.000  | 1.000|
|Merge Parameter|28  |  0  |  0  | 1.000  | 1.000|
|Merge Attribute| 6  |  0  |  0  | 1.000  | 1.000|
|Split Parameter| 7  |  0  |  0  | 1.000  | 1.000|
|Split Attribute| 2  |  0  |  0  | 1.000  | 1.000|
|Replace Variable With Attribute|127  |  0  |  0  | 1.000  | 1.000|
|Replace Attribute With Variable|32  |  0  |  1  | 1.000  | 0.970|
|Parameterize Variable|117  |  0  |  0  | 1.000  | 1.000|
|Localize Parameter|31  |  0  |  0  | 1.000  | 1.000|
|Parameterize Attribute|25  |  0  |  0  | 1.000  | 1.000|
|Change Return Type|445  |  0  | 12  | 1.000  | 0.974|
|Change Variable Type|820  |  1  |  7  | 0.999  | 0.992|
|Change Parameter Type|665  |  1  | 10  | 0.998  | 0.985|
|Change Attribute Type|246  |  0  |  3  | 1.000  | 0.988|
|Add Method Annotation|329  |  0  |  0  | 1.000  | 1.000|
|Remove Method Annotation|81  |  0  |  0  | 1.000  | 1.000|
|Modify Method Annotation|29  |  0  |  0  | 1.000  | 1.000|
|Add Attribute Annotation|62  |  0  |  1  | 1.000  | 0.984|
|Remove Attribute Annotation|18  |  0  |  0  | 1.000  | 1.000|
|Modify Attribute Annotation| 7  |  0  |  0  | 1.000  | 1.000|
|Add Class Annotation|49  |  0  |  0  | 1.000  | 1.000|
|Remove Class Annotation|19  |  0  |  0  | 1.000  | 1.000|
|Modify Class Annotation|35  |  0  |  0  | 1.000  | 1.000|
|Add Parameter Annotation|34  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter Annotation| 4  |  0  |  0  | 1.000  | 1.000|
|Modify Parameter Annotation| 2  |  0  |  0  | 1.000  | 1.000|
|Add Parameter|859  |  1  |  1  | 0.999  | 0.999|
|Remove Parameter|329  |  0  |  0  | 1.000  | 1.000|
|Reorder Parameter| 9  |  0  |  0  | 1.000  | 1.000|
|Add Variable Annotation| 2  |  0  |  0  | 1.000  | 1.000|
|Remove Variable Annotation| 4  |  0  |  0  | 1.000  | 1.000|
|Add Thrown Exception Type|40  |  0  |  0  | 1.000  | 1.000|
|Remove Thrown Exception Type|273  |  0  |  0  | 1.000  | 1.000|
|Change Thrown Exception Type| 9  |  0  |  0  | 1.000  | 1.000|
|Change Method Access Modifier|336  |  0  |  0  | 1.000  | 1.000|
|Change Attribute Access Modifier|234  |  0  |  0  | 1.000  | 1.000|
|Encapsulate Attribute|53  |  0  |  0  | 1.000  | 1.000|
|Add Method Modifier|92  |  0  |  0  | 1.000  | 1.000|
|Remove Method Modifier|112  |  0  |  0  | 1.000  | 1.000|
|Add Attribute Modifier|142  |  0  |  0  | 1.000  | 1.000|
|Remove Attribute Modifier|142  |  0  |  0  | 1.000  | 1.000|
|Add Variable Modifier|135  |  0  |  0  | 1.000  | 1.000|
|Add Parameter Modifier|134  |  0  |  0  | 1.000  | 1.000|
|Remove Variable Modifier|68  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter Modifier|41  |  0  |  0  | 1.000  | 1.000|
|Change Class Access Modifier|78  |  0  |  0  | 1.000  | 1.000|
|Add Class Modifier|37  |  0  |  0  | 1.000  | 1.000|
|Remove Class Modifier|45  |  0  |  0  | 1.000  | 1.000|
|Split Package| 4  |  0  |  0  | 1.000  | 1.000|
|Merge Package| 2  |  0  |  0  | 1.000  | 1.000|
|Change Type Declaration Kind| 6  |  0  |  0  | 1.000  | 1.000|
|Collapse Hierarchy| 1  |  0  |  0  | 1.000  | 1.000|
|Replace Loop With Pipeline|36  |  0  |  0  | 1.000  | 1.000|
|Replace Pipeline With Loop| 2  |  0  |  0  | 1.000  | 1.000|
|Replace Anonymous With Lambda|45  |  0  |  0  | 1.000  | 1.000|
|Merge Class| 5  |  0  |  0  | 1.000  | 1.000|
|Split Class| 3  |  0  |  0  | 1.000  | 1.000|
|Split Conditional|19  |  0  |  0  | 1.000  | 1.000|
|Invert Condition|50  |  0  |  0  | 1.000  | 1.000|
|Merge Conditional|14  |  0  |  0  | 1.000  | 1.000|
|Merge Catch| 2  |  0  |  0  | 1.000  | 1.000|
|Merge Method| 3  |  0  |  0  | 1.000  | 1.000|
|Split Method| 6  |  0  |  0  | 1.000  | 1.000|
|Move Code|26  |  0  |  0  | 1.000  | 1.000|
|Assert Throws|14  |  0  |  0  | 1.000  | 1.000|
|Try With Resources| 4  |  0  |  0  | 1.000  | 1.000|
|Replace Generic With Diamond|77  |  0  |  0  | 1.000  | 1.000|
|Replace Conditional With Ternary| 8  |  0  |  0  | 1.000  | 1.000|
|Extract Fixture| 3  |  0  |  0  | 1.000  | 1.000|
|Move Annotation|22  |  0  |  0  | 1.000  | 1.000|

## Java Benchmark 2
**Source**: Bo Liu, Hui Liu, Nan Niu, Yuxia Zhang, Guangjie Li, He Jiang, and Yanjie Jiang, "An Automated Approach to Discovering Software Refactorings by Comparing Successive Versions," IEEE Transactions on Software Engineering, 2025.

**Properties**: 400 commits from 20 open-source projects (20 commits per project)

**Commit dates**: March 28, 2024 or newer

**Files**: [tse-dataset](https://github.com/tsantalis/RefactoringMiner/tree/master/src/test/resources/oracle/tse-dataset)

The original benchmark has been re-validated and corrected by Nikolaos Tsantalis. The validation process is still in progress.
Moreover, the benchmark has been extended with valid instances for the following refactoring types:
* `Replace Variable With Attribute`
* `Replace Attribute With Variable`
* `Extract Attribute`
* `Change Type Declaration Kind`
* `Replace Pipeline With Loop`
* `Replace Loop With Pipeline`
* `Merge Method`
* `Split Method`
* `Replace Anonymous With Class`
* `Move Code`
* `Split Class`
* `Merge Variable`
* `Merge Parameter`
* `Invert Condition`

As of **November 17, 2026** the precision and recall of RefactoringMiner on this benchmark is:

| Refactoring Type | TP | FP | FN | Precision | Recall |
|:-----------------------|-----------:|--------:|--------:|--------:|--------:|
|**Total**|3591  | 26  | 52  | 0.993  | 0.986|
|Extract Method|375  |  1  |  4  | 0.997  | 0.989|
|Rename Class|233  |  0  |  1  | 1.000  | 0.996|
|Move Attribute|79  |  0  |  3  | 1.000  | 0.963|
|Move And Rename Attribute| 7  |  0  |  1  | 1.000  | 0.875|
|Rename Method|303  |  4  |  2  | 0.987  | 0.993|
|Inline Method|74  |  1  |  2  | 0.987  | 0.974|
|Move Method|270  |  1  |  0  | 0.996  | 1.000|
|Move And Rename Method|29  |  2  |  0  | 0.935  | 1.000|
|Pull Up Method|47  |  0  |  0  | 1.000  | 1.000|
|Move Class|144  |  1  |  1  | 0.993  | 0.993|
|Move And Rename Class|27  |  0  |  0  | 1.000  | 1.000|
|Pull Up Attribute|11  |  0  |  0  | 1.000  | 1.000|
|Push Down Attribute| 6  |  0  |  0  | 1.000  | 1.000|
|Push Down Method|22  |  0  |  0  | 1.000  | 1.000|
|Extract Interface|17  |  0  |  0  | 1.000  | 1.000|
|Extract Superclass| 8  |  0  |  0  | 1.000  | 1.000|
|Extract Subclass| 8  |  0  |  0  | 1.000  | 1.000|
|Extract Class|47  |  1  |  1  | 0.979  | 0.979|
|Extract And Move Method|141  |  0  |  4  | 1.000  | 0.972|
|Move And Inline Method|28  |  1  |  6  | 0.966  | 0.824|
|Replace Anonymous With Class| 5  |  0  |  0  | 1.000  | 1.000|
|Extract Variable|294  |  0  |  3  | 1.000  | 0.990|
|Extract Attribute| 7  |  0  |  0  | 1.000  | 1.000|
|Inline Variable|126  |  0  |  8  | 1.000  | 0.940|
|Rename Variable|310  |  4  |  5  | 0.987  | 0.984|
|Rename Attribute|112  |  4  |  4  | 0.966  | 0.966|
|Merge Variable| 4  |  0  |  0  | 1.000  | 1.000|
|Merge Parameter|11  |  0  |  0  | 1.000  | 1.000|
|Replace Variable With Attribute|11  |  0  |  0  | 1.000  | 1.000|
|Replace Attribute With Variable|59  |  0  |  0  | 1.000  | 1.000|
|Change Return Type|171  |  0  |  2  | 1.000  | 0.988|
|Change Variable Type|382  |  4  |  2  | 0.990  | 0.995|
|Change Attribute Type|164  |  2  |  3  | 0.988  | 0.982|
|Change Type Declaration Kind| 4  |  0  |  0  | 1.000  | 1.000|
|Replace Loop With Pipeline| 4  |  0  |  0  | 1.000  | 1.000|
|Replace Pipeline With Loop| 3  |  0  |  0  | 1.000  | 1.000|
|Split Class| 1  |  0  |  0  | 1.000  | 1.000|
|Invert Condition|23  |  0  |  0  | 1.000  | 1.000|
|Merge Method| 1  |  0  |  0  | 1.000  | 1.000|
|Split Method| 8  |  0  |  0  | 1.000  | 1.000|
|Move Code|12  |  0  |  0  | 1.000  | 1.000|
|Move Annotation| 3  |  0  |  0  | 1.000  | 1.000|

## Python Benchmark
**Source**: Hassan Atwi, Bin Lin, Nikolaos Tsantalis, Yutaro Kashiwa, Yasutaka Kamei, Naoyasu Ubayashi, Gabriele Bavota, and Michele Lanza, "PyRef: Refactoring Detection in Python Projects," 21st IEEE International Working Conference on Source Code Analysis and Manipulation (SCAM'2021), Engineering Track, Luxembourg City, Luxembourg, September 27-28, 2021.

**Properties**: 203 commits from 3 open-source projects

**Commit dates**: January 2013 - October 2020

**File**: [python-dataset](https://github.com/tsantalis/RefactoringMiner/tree/master/src/test/resources/oracle/python-dataset/data.json)

The original benchmark has been re-validated by Nikolaos Tsantalis. The validation process is still in progress.
Moreover, the benchmark has been extended with valid instances for the following refactoring types:
* `Rename Class`
* `Move Class`
* `Move And Rename Class`
* `Rename Attribute`
* `Move Attribute`
* `Pull Up Attribute`
* `Push Down Attribute`
* `Move And Rename Method`
* `Extract Class`
* `Extract Superclass`
* `Extract Subclass`
* `Extract And Move Method`
* `Rename Variable`
* `Extract Variable`
* `Inline Variable`
* `Replace Variable With Attribute`
* `Replace Attribute With Variable`
* `Parameterize Variable`
* `Localize Parameter`
* `Parameterize Attribute`
* `Change Variable Type`
* `Add Method Annotation`
* `Remove Method Annotation`
* `Add Class Annotation`
* `Reorder Parameter`
* `Split Conditional`
* `Move Code`
* `Encapsulate Attribute`
* `Invert Condition`
* `Split Parameter`

As of **December 1, 2026** the precision and recall of RefactoringMiner on this benchmark is:

| Refactoring Type | TP | FP | FN | Precision | Recall |
|:-----------------------|-----------:|--------:|--------:|--------:|--------:|
|**Total**|1169  |  3  |  2  | 0.997  | 0.998|
|Extract Method|40  |  0  |  0  | 1.000  | 1.000|
|Rename Class|13  |  0  |  0  | 1.000  | 1.000|
|Move Attribute| 7  |  0  |  0  | 1.000  | 1.000|
|Rename Method|141  |  0  |  1  | 1.000  | 0.993|
|Inline Method| 6  |  0  |  0  | 1.000  | 1.000|
|Move Method|23  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Method| 9  |  0  |  0  | 1.000  | 1.000|
|Pull Up Method| 9  |  0  |  0  | 1.000  | 1.000|
|Move Class|15  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Class|10  |  0  |  0  | 1.000  | 1.000|
|Pull Up Attribute| 4  |  0  |  0  | 1.000  | 1.000|
|Push Down Attribute| 1  |  0  |  0  | 1.000  | 1.000|
|Push Down Method| 3  |  0  |  0  | 1.000  | 1.000|
|Extract Superclass| 4  |  0  |  0  | 1.000  | 1.000|
|Extract Subclass| 2  |  0  |  0  | 1.000  | 1.000|
|Extract Class| 3  |  0  |  0  | 1.000  | 1.000|
|Extract And Move Method|15  |  0  |  0  | 1.000  | 1.000|
|Extract Variable|69  |  0  |  0  | 1.000  | 1.000|
|Inline Variable|20  |  0  |  0  | 1.000  | 1.000|
|Rename Variable|121  |  0  |  1  | 1.000  | 0.992|
|Rename Parameter|136  |  1  |  0  | 0.993  | 1.000|
|Rename Attribute|28  |  0  |  0  | 1.000  | 1.000|
|Split Parameter| 3  |  0  |  0  | 1.000  | 1.000|
|Replace Variable With Attribute| 3  |  0  |  0  | 1.000  | 1.000|
|Replace Attribute With Variable| 2  |  0  |  0  | 1.000  | 1.000|
|Parameterize Variable|17  |  0  |  0  | 1.000  | 1.000|
|Localize Parameter|11  |  0  |  0  | 1.000  | 1.000|
|Parameterize Attribute| 1  |  0  |  0  | 1.000  | 1.000|
|Change Variable Type|33  |  2  |  0  | 0.943  | 1.000|
|Add Method Annotation|26  |  0  |  0  | 1.000  | 1.000|
|Remove Method Annotation|19  |  0  |  0  | 1.000  | 1.000|
|Add Class Annotation| 1  |  0  |  0  | 1.000  | 1.000|
|Add Parameter|258  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter|81  |  0  |  0  | 1.000  | 1.000|
|Reorder Parameter|18  |  0  |  0  | 1.000  | 1.000|
|Encapsulate Attribute| 3  |  0  |  0  | 1.000  | 1.000|
|Split Conditional| 3  |  0  |  0  | 1.000  | 1.000|
|Invert Condition| 2  |  0  |  0  | 1.000  | 1.000|
|Move Code| 9  |  0  |  0  | 1.000  | 1.000|

**Important notes**:
Commit [asyml/texar@36f4b18](https://github.com/asyml/texar/commit/36f4b18340e2974cfee80e5c347bf7ae7459ab88) has a parsing error,
i.e., a missing comma after parameter `w_ppl=1.` of function `append` in file `examples/tsf/stats.py`
```python
def append(self, loss, g, ppl, d, d0, d1,
             w_loss=1., w_g=1., w_ppl=1. w_d=1, w_d0=1., w_d1=1.):
```
RefactoringMiner repairs such missing commas between two items in brackets, as long as the repair reduces the parsing errors, and prints a message in the `System.error` logs for each repair.
The same commit has also parsing errors that cannot be repaired in file `txtgen/models/tsf/tsf.py` (a missing colon after the signature of `eval_step`, and a missing closing bracket), which affect only refactoring types that are not part of the benchmark.

Commit [asyml/texar@151bd0b](https://github.com/asyml/texar/commit/151bd0b30ac2a967607d9f9aa7d16a6ec7114929) has a parsing error in file `examples/tsf/tsf_trainer.py`,
i.e., a dictionary entry passed as an argument without its braces and the `feed_dict` keyword, which causes the false negative `Rename Variable fetches_ to batch in method public train() from class tsf.tsf_trainer.TSFTrainer`.
The other refactorings of the commit are in files without parsing errors, and are detected.
```python
batch = sess.run([input_tensors],
                 tx.global_mode(): tf.estimator.ModeKeys.EVAL)
```
Python commits may not always be syntactically valid, leading to parsing errors. Make sure to consult the `System.error` logs printed by the tool for parsing errors, as commits with parsing errors may include incorrect refactoring information.

## Kotlin Benchmark
**Source**: Iman Hemati Moghadam, Mohammad Mehdi Afkhami, Parsa Kamalipour, and Vadim Zaytsev, "Extending Refactoring Detection to Kotlin: A Dataset and Comparative Study," 2024 IEEE International Conference on Software Analysis, Evolution and Reengineering (SANER), Rovaniemi, Finland, 2024, pp. 267-271, doi: 10.1109/SANER60148.2024.00034

**Properties**: 63 commits from 4 open-source projects

**Commit dates**: between November 8th, 2017 and August 7th, 2023

**File**: [kotlin-dataset](https://github.com/tsantalis/RefactoringMiner/tree/master/src/test/resources/oracle/kotlin-dataset/data.json)

As of **November 29, 2026** the precision and recall of RefactoringMiner on this benchmark is:

| Refactoring Type | TP | FP | FN | Precision | Recall |
|:-----------------------|-----------:|--------:|--------:|--------:|--------:|
|**Total**|2107  |  4  |  0  | 0.998  | 1.000|
|Extract Method|10  |  0  |  0  | 1.000  | 1.000|
|Rename Class|43  |  0  |  0  | 1.000  | 1.000|
|Move Attribute|53  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Attribute| 3  |  0  |  0  | 1.000  | 1.000|
|Rename Method|144  |  0  |  0  | 1.000  | 1.000|
|Inline Method|15  |  0  |  0  | 1.000  | 1.000|
|Move Method|79  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Method| 8  |  0  |  0  | 1.000  | 1.000|
|Pull Up Method|46  |  0  |  0  | 1.000  | 1.000|
|Move Class|179  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Class|18  |  0  |  0  | 1.000  | 1.000|
|Pull Up Attribute|17  |  0  |  0  | 1.000  | 1.000|
|Push Down Attribute| 4  |  0  |  0  | 1.000  | 1.000|
|Push Down Method|16  |  0  |  0  | 1.000  | 1.000|
|Extract Interface| 5  |  0  |  0  | 1.000  | 1.000|
|Extract Superclass| 9  |  0  |  0  | 1.000  | 1.000|
|Extract Subclass| 2  |  0  |  0  | 1.000  | 1.000|
|Extract Class|13  |  0  |  0  | 1.000  | 1.000|
|Extract And Move Method|25  |  1  |  0  | 0.962  | 1.000|
|Move And Inline Method|25  |  0  |  0  | 1.000  | 1.000|
|Rename Package| 3  |  0  |  0  | 1.000  | 1.000|
|Move Package| 5  |  0  |  0  | 1.000  | 1.000|
|Extract Variable|15  |  0  |  0  | 1.000  | 1.000|
|Extract Attribute| 2  |  0  |  0  | 1.000  | 1.000|
|Inline Variable|15  |  1  |  0  | 0.938  | 1.000|
|Inline Attribute| 3  |  0  |  0  | 1.000  | 1.000|
|Rename Variable|64  |  0  |  0  | 1.000  | 1.000|
|Rename Parameter|76  |  0  |  0  | 1.000  | 1.000|
|Rename Attribute|80  |  1  |  0  | 0.988  | 1.000|
|Merge Parameter| 1  |  0  |  0  | 1.000  | 1.000|
|Merge Attribute| 2  |  0  |  0  | 1.000  | 1.000|
|Split Parameter| 1  |  0  |  0  | 1.000  | 1.000|
|Replace Variable With Attribute| 3  |  0  |  0  | 1.000  | 1.000|
|Replace Attribute With Variable| 3  |  0  |  0  | 1.000  | 1.000|
|Parameterize Variable|12  |  0  |  0  | 1.000  | 1.000|
|Localize Parameter| 9  |  0  |  0  | 1.000  | 1.000|
|Parameterize Attribute| 1  |  0  |  0  | 1.000  | 1.000|
|Change Return Type|118  |  0  |  0  | 1.000  | 1.000|
|Change Variable Type|148  |  0  |  0  | 1.000  | 1.000|
|Change Parameter Type|153  |  0  |  0  | 1.000  | 1.000|
|Change Attribute Type|72  |  1  |  0  | 0.986  | 1.000|
|Add Method Annotation|24  |  0  |  0  | 1.000  | 1.000|
|Remove Method Annotation|16  |  0  |  0  | 1.000  | 1.000|
|Add Attribute Annotation|11  |  0  |  0  | 1.000  | 1.000|
|Remove Attribute Annotation| 5  |  0  |  0  | 1.000  | 1.000|
|Add Class Annotation|21  |  0  |  0  | 1.000  | 1.000|
|Remove Class Annotation| 7  |  0  |  0  | 1.000  | 1.000|
|Add Parameter Annotation| 1  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter Annotation| 4  |  0  |  0  | 1.000  | 1.000|
|Add Parameter|143  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter|118  |  0  |  0  | 1.000  | 1.000|
|Reorder Parameter| 2  |  0  |  0  | 1.000  | 1.000|
|Remove Variable Annotation| 1  |  0  |  0  | 1.000  | 1.000|
|Remove Thrown Exception Type|34  |  0  |  0  | 1.000  | 1.000|
|Change Method Access Modifier|51  |  0  |  0  | 1.000  | 1.000|
|Change Attribute Access Modifier|82  |  0  |  0  | 1.000  | 1.000|
|Encapsulate Attribute| 1  |  0  |  0  | 1.000  | 1.000|
|Remove Method Modifier| 3  |  0  |  0  | 1.000  | 1.000|
|Remove Variable Modifier|10  |  0  |  0  | 1.000  | 1.000|
|Change Class Access Modifier|34  |  0  |  0  | 1.000  | 1.000|
|Add Class Modifier| 7  |  0  |  0  | 1.000  | 1.000|
|Remove Class Modifier| 2  |  0  |  0  | 1.000  | 1.000|
|Change Type Declaration Kind|13  |  0  |  0  | 1.000  | 1.000|
|Replace Loop With Pipeline| 9  |  0  |  0  | 1.000  | 1.000|
|Merge Class| 1  |  0  |  0  | 1.000  | 1.000|
|Invert Condition| 2  |  0  |  0  | 1.000  | 1.000|
|Merge Conditional| 2  |  0  |  0  | 1.000  | 1.000|
|Move Code| 3  |  0  |  0  | 1.000  | 1.000|

## JavaScript Benchmark
**Source**: Mosabbir Khan Shiblu, "JsDiffer: Refactoring Detection in JavaScript," Master's thesis, Department of Computer Science and Software Engineering, Concordia University, November 2022. 

**Properties**: 25 commits from project Chart.js

**Commit dates**: between 2016-2017

**File**: [data.json](https://github.com/tsantalis/RefactoringMiner/blob/master/src/test/resources/oracle/javascript-dataset/data.json)

The original benchmark has been extended by adding newly supported refactoring types by RefactoringMiner.
As of **November 13, 2026** the precision and recall of RefactoringMiner on this benchmark is:

| Refactoring Type | TP | FP | FN | Precision | Recall |
|:-----------------------|-----------:|--------:|--------:|--------:|--------:|
|**Total**|171  |  2  |  0  | 0.988  | 1.000|
|Extract Method|24  |  0  |  0  | 1.000  | 1.000|
|Rename Class| 1  |  0  |  0  | 1.000  | 1.000|
|Rename Method|10  |  0  |  0  | 1.000  | 1.000|
|Move Method| 6  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Method|13  |  0  |  0  | 1.000  | 1.000|
|Move Class| 2  |  0  |  0  | 1.000  | 1.000|
|Move And Rename Class| 1  |  0  |  0  | 1.000  | 1.000|
|Extract And Move Method| 1  |  0  |  0  | 1.000  | 1.000|
|Extract Variable|22  |  1  |  0  | 0.957  | 1.000|
|Inline Variable|10  |  0  |  0  | 1.000  | 1.000|
|Rename Variable|33  |  1  |  0  | 0.971  | 1.000|
|Rename Parameter| 7  |  0  |  0  | 1.000  | 1.000|
|Rename Attribute| 4  |  0  |  0  | 1.000  | 1.000|
|Parameterize Variable| 3  |  0  |  0  | 1.000  | 1.000|
|Localize Parameter| 2  |  0  |  0  | 1.000  | 1.000|
|Add Parameter|14  |  0  |  0  | 1.000  | 1.000|
|Remove Parameter| 4  |  0  |  0  | 1.000  | 1.000|
|Change Method Access Modifier| 8  |  0  |  0  | 1.000  | 1.000|
|Merge Conditional| 2  |  0  |  0  | 1.000  | 1.000|
|Move Code| 1  |  0  |  0  | 1.000  | 1.000|
|Replace Conditional With Ternary| 3  |  0  |  0  | 1.000  | 1.000|

## Elixir
There is no Elixir benchmark with an oracle yet, so the recall of the Elixir support is not known, and its precision is known only for the refactoring types of the [catalog of Elixir refactorings](https://github.com/lucasvegi/Elixir-Refactorings) that are new in RefactoringMiner.
The Elixir support is an initial version, developed by [Lucas Vegi](https://github.com/lucasvegi) with Claude, and its detections still need a systematic manual validation.

Each refactoring of the catalog that RefactoringMiner covers is detected on its example in the catalog, and not detected on code that changes in another way ([TestElixirCatalogRefactorings](https://github.com/labd2m/RefactoringMiner/blob/master/src/test/java/org/refactoringminer/test/TestElixirCatalogRefactorings.java)).

### Detections on the 10 most popular Elixir repositories
**Properties**: the last 1000 commits of the default branch of the 10 Elixir repositories with the most stars on GitHub on December 3, 2026 (without [h4cc/awesome-elixir](https://github.com/h4cc/awesome-elixir), a list of links), without merge commits

**Files**: [repos.csv](elixir-benchmark/repos.csv), [by_type.csv](elixir-benchmark/by_type.csv) and [manual_check.csv](elixir-benchmark/manual_check.csv); to run it again, [run.sh](elixir-benchmark/run.sh) and [ElixirRunner.java](elixir-benchmark/ElixirRunner.java)

For each commit, RefactoringMiner 3.3.0 was given the Elixir files (`.ex` and `.exs`) that the commit changed, before and after, with a limit of 5 minutes for each commit, which no commit reached. On Phoenix, this gives the same Elixir refactorings as the command line with all the files (487 against 486, one more Move Source Folder of a folder that holds only Elixir files), and it avoids the compiled JavaScript bundles that stopped the analysis of some commits of Phoenix LiveView. As of **December 3, 2026**, RefactoringMiner detected **14,093** refactorings in Elixir files, in **8,670** commits, and no commit failed:

| Repository | Stars | Commits | With refactorings | Refactorings | New catalog types | Move Code |
|:-----------|------:|--------:|------------------:|-------------:|------------------:|----------:|
|[anoma/anoma](https://github.com/anoma/anoma)|33,509|635|178|1,128|445|1|
|[plausible/analytics](https://github.com/plausible/analytics)|29,995|999|326|5,589|33|2,701|
|[openai/symphony](https://github.com/openai/symphony)|28,276|46|18|254|2|1|
|[elixir-lang/elixir](https://github.com/elixir-lang/elixir)|26,834|999|318|1,506|27|28|
|[phoenixframework/phoenix](https://github.com/phoenixframework/phoenix)|23,308|996|93|488|1|57|
|[teslamate-org/teslamate](https://github.com/teslamate-org/teslamate)|9,353|999|65|455|5|3|
|[firezone/firezone](https://github.com/firezone/firezone)|9,214|999|175|1,347|17|18|
|[supabase/realtime](https://github.com/supabase/realtime)|7,698|999|234|1,952|24|5|
|[phoenixframework/phoenix_live_view](https://github.com/phoenixframework/phoenix_live_view)|6,840|999|102|545|7|5|
|[elixir-ecto/ecto](https://github.com/elixir-ecto/ecto)|6,508|999|216|829|17|8|
|**Total**| |8,670|1,725|14,093|578|2,827|

openai/symphony has only 46 commits, and the last 1000 commits of anoma/anoma hold 365 merge commits, which are skipped.

The most detected refactoring types, with their name in the catalog where it has one:

| Refactoring Type | Name in the catalog | Detections | Repositories |
|:-----------------|:--------------------|-----------:|-------------:|
|Move Code||2,827|10|
|Rename Method|Rename an identifier|1,887|10|
|Extract Method|Extract function|1,056|10|
|Add Parameter|Add or remove a parameter|966|10|
|Rename Variable|Rename an identifier|891|10|
|Extract Variable|Extract expressions|809|10|
|Rename Parameter|Rename an identifier|771|10|
|Move Method|Moving a definition|692|10|
|Remove Parameter|Add or remove a parameter|534|10|
|Add Function Specification|Typing parameters and return values|499|9|
|Change Return Type||427|8|
|Extract And Move Method||360|10|
|Inline Variable|Temporary variable elimination|274|10|
|Change Method Access Modifier||253|10|
|Parameterize Variable||230|10|

Of the 57 refactoring types that are new for the catalog, 15 were detected at least once, in 578 detections, and nearly all of these are Add Function Specification. The other 42 catalog types were not detected: in real code these refactorings mostly come with other changes, and their detectors require the rest of the code to stay the same.

### Manual check of the new catalog types
Every detection of the new catalog types was checked by hand: those of Add Function Specification by a script that looks for the new `@spec` in the diff of the commit, and the others by their description and, when in doubt, by the diff. The refactoring types that RefactoringMiner already had (Rename, Extract Method, Move Method, and others) were not checked.

| Refactoring Type | Detections | Correct | Debatable | Wrong | Note |
|:-----------------|-----------:|--------:|----------:|------:|:-----|
|**Total**|578|554|24|0|precision 0.958, counting the debatable ones as wrong|
|Add Function Specification|499|485|14|0|14 debatable: functions with default arguments that already had a @spec for a smaller arity|
|Introduce Overloading|32|23|9|0|9 debatable: private helper functions with an accumulator|
|Remove Single Pipe|11|11|0|0||
|Alias Expansion|9|9|0|0||
|Replace Pipeline With Function|8|8|0|0||
|Replace Function Call With Raw Value In Pipeline Start|5|5|0|0||
|Move With Clauses Without Pattern Matching|4|4|0|0||
|Eliminate Struct Field Access|2|2|0|0||
|Introduce Import|2|2|0|0||
|Remove Import|1|1|0|0||
|Group Parameters In Tuple|1|1|0|0||
|Transform Nested If Into Cond|1|1|0|0||
|Turn Anonymous Into Local Function|1|1|0|0||
|Add Tag To Messages|1|1|0|0||
|Pipeline Using With|1|0|1|0|debatable: the with also adds a check (evaluator when is_pid), so the behavior changes|

What to read with care:
* The numbers count detections, not confirmed refactorings, except for the new catalog types above.
* Nearly all the Move Code of plausible/analytics comes from two commits that copy whole test files to "legacy" versions and rewrite the originals. RefactoringMiner sees the old tests going to the copies, which is debatable as a refactoring and inflates this type.
* Add Function Specification leads because anoma/anoma typed its code in several commits, i.e., "Add return types to all the functions in ENock".

A first run of this benchmark found 5 wrong detections of the new catalog types (4 Introduce Overloading of an arity that a default argument already defined, and 1 Introduce Duplicate Definition of `_ = render(lv)`, a call for its side effects), 67 commits that failed with a NullPointerException in the mappers, and Elixir syntax that the parser did not read (a struct name such as `%^type{}`, the atoms `:+++` and `:---`, a field named `in`, keys such as `a@host:`, and a `\"""` inside a heredoc). The parser errors also made a whole file of Phoenix LiveView a generic module of its file, and so 79 false refactorings in two small commits. All of them are fixed in the results above. Of the 5,251 Elixir files of these repositories, 7, all in elixir-lang/elixir, still do not parse, for syntax found only in the tests of its tokenizer and in the definition of `@` in `Kernel`.

### Official Elixir parser
RefactoringMiner can read Elixir files with the official Elixir parser, through Sourceror, instead of its hand-written parser ([how to](how-to.md#how-to-read-elixir-files-with-the-official-elixir-parser)). The two were compared on the same 10 repositories, with Elixir 1.18.4, in three ways, with the tools in [elixir-benchmark](elixir-benchmark/): `ParserDiff.java` compares the trees of the two parsers file by file, and `file_versions.py` writes every version of the Elixir files that the 8,670 commits changed.

**Trees.** The official tree is turned into the tree of the hand-written parser, so the two can be compared node by node (kind, value, positions, children):

| Files | Compared | Same tree | Different | Read by the hand-written parser as a fallback | With errors of the hand-written parser |
|---|---|---|---|---|---|
| Current versions (`.ex` and `.exs`, outside `deps`) | 5,581 | 5,566 (99.7%) | 15 | 1 | 6 |
| Every version changed by the 8,670 commits | 21,094 | 20,969 (99.4%) | 125 | 646 | 77 |

Of the 125 differences in the versions, 113 are errors of the hand-written parser that the official parser gets right, as Elixir itself reads the code:
* 76: `=>` binds looser than `|`, i.e., `optional(:scope) => String.t() | nil` in a type;
* 16: a do block given to `@foo quote do ... end` (Elixir gives it to `foo`);
* 14: a heredoc right after a name, as in `@doc"""` and `Mix.shell().info"""`;
* 7: `assert << ... >> = x`, `!if a do ... end || ...`, and `@unquote(label)(...)`.

The other 12 are details of the conversion: 6 versions of `fn () when ... ->` (the official tree has no empty parentheses), and 6 of a string with a lone combining accent, whose column Elixir counts in graphemes. The 646 fallbacks are 641 templates of the generators of Phoenix, which hold EEx tags and are not Elixir code, 1 broken file in a commit of Phoenix LiveView, and 4 versions of a test of Elixir that writes `@1`, which the conversion does not support.

**Tests.** The 84 Elixir tests pass with `RM_ELIXIR_PARSER=official`, and the examples of the catalog (80 pairs) give the same refactorings with the two parsers; 3 of their files are not valid Elixir, so the hand-written parser reads them as a fallback.

**Refactorings.** With the official parser, the benchmark above detects 14,054 refactorings instead of 14,093, and every difference comes from a file that the hand-written parser misread:
* 42 detections are gone, all false: 37 in a commit that only adds a test (33 Rename Method, 2 Move Method and 2 Add Method Modifier) to `quoted_ast_test.exs` of Elixir (an anonymous call with a do block, `callback.(arg) do ... end`, that the hand-written parser cannot read), 4 Move Method and Remove Method Modifier from a whole file read as a generic module (`interval.ex` of Plausible), and 1 Inline Method in Anoma, where `@spec(f(x) :: t, :error)` closed the module too early;
* 3 detections are new: 2 Add Function Specification in `kernel.ex` of Elixir, which the hand-written parser cannot read, and 1 Rename Method of a test in Ecto, after `assert << ... >> = x`;
* 8 detections are the same, with the right module: `Kernel` and `Plausible.Stats.Interval` instead of a generic module of the file.

The run reads 35,108 files with the official parser and 1,232 with the hand-written parser as a fallback (1,224 templates of Phoenix, 2 of the broken file of Phoenix LiveView, and 6 of the test with `@1`), with no file timed out and no failed commit. It takes 64 minutes instead of 25.
