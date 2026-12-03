package org.refactoringminer.util;

import gr.uom.java.xmi.Constants;

public class PathFileUtils {
    public static boolean isSupportedFile(String path){
        return isJavaFile(path) || isPythonFile(path) || isKotlinFile(path) || isTypeScriptFile(path) || isCFile(path) || isCppFile(path) || isElixirFile(path);
    }

    public static boolean isJavaFile(String path){
        return path.endsWith(".java");
    }

    public static boolean isPythonFile(String path){
        return path.endsWith(".py");
    }

    public static boolean isElixirFile(String path){
        return path.endsWith(".ex") || path.endsWith(".exs");
    }

    public static boolean isKotlinFile(String path){
        return path.endsWith(".kt");
    }

    public static boolean isTypeScriptFile(String path){
        return path.endsWith(".ts") || path.endsWith(".tsx") || isJavaScriptFile(path);
    }

    public static boolean isJavaScriptFile(String path){
        return path.endsWith(".js") || path.endsWith(".jsx");
    }

    public static boolean isCFile(String path){
        return path.endsWith(".c");
    }

    public static boolean isCppFile(String path){
        return path.endsWith(".cpp") || path.endsWith(".h") || path.endsWith(".hpp") || path.endsWith(".cc");
    }

    public static boolean isLangSupportedFile(String path){
        // Add new languages in the future
        return isPythonFile(path) || isElixirFile(path);
    }

    public static String filePathWithoutExtension(String path) {
        if(path.contains("."))
            return path.substring(0, path.lastIndexOf("."));
        return path;
    }

    public static Constants getLang(String path) {
        if (isJavaFile(path))
            return Constants.JAVA;
        else if (isPythonFile(path))
            return Constants.PYTHON;
        //Elixir is a dynamic language like Python, whose code is flattened like Python code, and whose types are inferred as Object
        else if (isElixirFile(path))
            return Constants.PYTHON;
        else if (isKotlinFile(path))
            return Constants.KOTLIN;
        else if (isTypeScriptFile(path))
            return Constants.TYPESCRIPT;
        else if (isCppFile(path) || isCFile(path))
            return Constants.CPP;
        return Constants.JAVA;
    }
}
