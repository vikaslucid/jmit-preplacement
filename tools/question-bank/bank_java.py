from qlib import B, I, A, q
LANG = "java"
def M(body):  # a full runnable program shown to the student
    return "public class Main {\n    public static void main(String[] args) {\n" + "\n".join("        "+l for l in body.split("\n")) + "\n    }\n}"
SECTIONS = [
("basics", "Basics, Types & Operators", [
 q(B,"Which method is the entry point of a Java program?","public static void main(String[] args)",["public void start()","static int main()","void run(String[] args)"],"The JVM looks for exactly this signature."),
 q(B,"Which of these is a primitive type in Java?","int",["String","Integer","ArrayList"],"int is primitive; Integer is its wrapper class and String is a class."),
 q(B,"What is the file extension of compiled Java code?",".class",[".java",".exe",".jar only"],"javac turns .java source into .class bytecode."),
 q(I,"What is the output?","3",["3.5","4","2"],"Both operands are int, so the division is an integer division.",M("System.out.println(7 / 2);"),True),
 q(I,"What is the output?","3.5",["3","4.0","3.50"],"One operand is a double, so the result is a double.",M("System.out.println(7 / 2.0);"),True),
 q(I,"What is the output?","7",["52","25","Error"],"Both operands are ints, so + adds them: 5 + 2 = 7.",M("System.out.println(5 + 2);"),True),
 q(A,"What is the output?","52",["7","25","Error"],"The string \"\" makes + a concatenation from the left: \"\" + 5 gives \"5\", then \"52\".",M('System.out.println("" + 5 + 2);'),True),
 q(A,"What is the output?","-128",["128","0","Error"],"A byte holds -128 to 127. Casting 128 to byte wraps around.",M("System.out.println((byte) 128);"),True),
 q(A,"What is the output?","6 6",["5 6","6 5","5 5"],"i starts at 4. i++ makes it 5 and ++i makes it 6; the same value 6 is then printed twice.",M("int i = 4;\ni++;\n++i;\nSystem.out.println(i + \" \" + i);"),True),
]),
("control", "Control Flow & Arrays", [
 q(B,"What is the index of the first element of a Java array?","0",["1","-1","Depends on the type"],"Arrays are zero-based."),
 q(B,"Which loop is best when you know how many times to repeat?","for",["do-while","switch","if"],"for(init; condition; update) packs the counter in one line."),
 q(B,"What does int[] a = new int[5]; put in every element?","0",["null","Garbage","1"],"Numeric arrays start with zeros."),
 q(I,"What is the output?","0 1 2",["1 2 3","0 1 2 3","0 1"],"The loop prints i for 0, 1, 2.",M("for (int i = 0; i < 3; i++) System.out.print(i + \" \");"),True),
 q(I,"What is the output?","3",["2","4","Error"],"length (no brackets) gives the size of an array.",M("int[] a = {5, 6, 7};\nSystem.out.println(a.length);"),True),
 q(I,"What is the output?","23",["2","3","123"],"Without break, switch falls through to the next case.",M("int n = 2;\nswitch (n) {\n    case 1: System.out.print(\"1\");\n    case 2: System.out.print(\"2\");\n    case 3: System.out.print(\"3\"); break;\n    default: System.out.print(\"d\");\n}"),True),
 q(A,"What happens when you access a[5] in an array of length 5?","ArrayIndexOutOfBoundsException at run time",["Returns 0","Compile error","Returns null"],"Java checks array bounds at run time, unlike C."),
 q(A,"What is the output?","6",["9","3","0"],"Of the 9 pairs, 3 have j == i and are skipped.",M("int c = 0;\nfor (int i = 0; i < 3; i++)\n    for (int j = 0; j < 3; j++) {\n        if (i == j) continue;\n        c++;\n    }\nSystem.out.println(c);"),True),
 q(A,"What is the output?","[1, 2, 3]",["[I@1b6d3586","1 2 3","Error"],"Arrays.toString gives a readable text for an array. Printing the array directly would show a hash-like text.",M("int[] a = {1, 2, 3};\nSystem.out.println(Arrays.toString(a));"),True),
]),
("strings", "Strings", [
 q(B,"Are Java strings mutable?","No, they are immutable",["Yes","Only if declared final","Only if they are short"],"Methods like toUpperCase return a new string."),
 q(B,"Which method gives the number of characters in a string?","length()",["size()","count()","len()"],"s.length() with brackets, unlike an array's length."),
 q(B,"Which method compares the contents of two strings?","equals()",["==","compare()","same()"],"== compares references, equals() compares text."),
 q(I,"What is the output?","ell",["hel","llo","el"],"substring(1, 4) takes indexes 1, 2, 3.",M('System.out.println("hello".substring(1, 4));'),True),
 q(I,"What is the output?","HELLO",["hello","Hello","Error"],"toUpperCase returns the converted string.",M('System.out.println("hello".toUpperCase());'),True),
 q(I,"What is the output?","2",["1","3","-1"],"indexOf returns the first index of the character.",M('System.out.println("hello".indexOf(\'l\'));'),True),
 q(A,"What is the output?","true false",["true true","false false","false true"],"The same literal is reused from the string pool, but new String creates another object.",M('String a = "hi";\nString b = "hi";\nString c = new String("hi");\nSystem.out.println((a == b) + " " + (a == c));'),True),
 q(A,"What is the output?","true",["false","Error","null"],"equals compares the characters, so it is true even for a different object.",M('String a = new String("hi");\nSystem.out.println(a.equals("hi"));'),True),
 q(A,"What is the output?","olleh",["hello","Error","h"],"StringBuilder has a reverse method that changes the builder.",M('System.out.println(new StringBuilder("hello").reverse());'),True),
]),
("oop", "Classes, Inheritance & Polymorphism", [
 q(B,"Which keyword creates an object?","new",["create","object","make"],"Student s = new Student();"),
 q(B,"Which keyword makes a class inherit from another?","extends",["implements","inherits","super"],"class Dog extends Animal."),
 q(B,"What is a constructor?","A special method that runs when an object is created",["A method that deletes objects","A static variable","A loop"],"It has the same name as the class and no return type."),
 q(I,"What is the output?","Dog barks",["Animal sound","Error","Dog"],"The Dog version runs, because the object is a Dog.","public class Main {\n    static class Animal { String speak() { return \"Animal sound\"; } }\n    static class Dog extends Animal { String speak() { return \"Dog barks\"; } }\n    public static void main(String[] args) {\n        Animal a = new Dog();\n        System.out.println(a.speak());\n    }\n}",True),
 q(I,"What is the output?","Hi, Asha",["Hi, null","Hi,","Error"],"The constructor stores the name; the method uses it.","public class Main {\n    static class P {\n        String name;\n        P(String name) { this.name = name; }\n        String hi() { return \"Hi, \" + name; }\n    }\n    public static void main(String[] args) {\n        System.out.println(new P(\"Asha\").hi());\n    }\n}",True),
 q(I,"What does the final keyword on a class mean?","The class cannot be extended",["The class cannot have methods","The class is deleted after use","The class has no constructor"],"For example, String is final."),
 q(A,"What is the output?","Parent Child",["Child Parent","Parent","Child"],"The parent constructor always runs before the child's.","public class Main {\n    static class P { P() { System.out.print(\"Parent \"); } }\n    static class C extends P { C() { System.out.print(\"Child\"); } }\n    public static void main(String[] args) {\n        new C();\n    }\n}",True),
 q(A,"What is the output?","2",["1","0","Error"],"A static field belongs to the class and is shared by all objects.","public class Main {\n    static class C {\n        static int count = 0;\n        C() { count++; }\n    }\n    public static void main(String[] args) {\n        new C();\n        new C();\n        System.out.println(C.count);\n    }\n}",True),
 q(A,"Which is true about an interface in Java?","A class can implement many interfaces",["A class can extend many classes","An interface can hold object state like instance fields","An interface is created with new"],"Java allows only single class inheritance but many interfaces."),
]),
("exceptions", "Exceptions & Collections", [
 q(B,"Which block always runs, whether or not an exception happens?","finally",["catch","try","throw"],"It is used for cleanup like closing files."),
 q(B,"Which collection keeps items in insertion order and allows duplicates?","ArrayList",["HashSet","TreeSet","HashMap"],"A list keeps order and duplicates."),
 q(B,"Which collection stores key-value pairs?","HashMap",["ArrayList","HashSet","Stack"],"A Map maps keys to values."),
 q(I,"What is the output?","3",["4","2","[1, 2, 3]"],"A HashSet keeps each value only once.",M("Set<Integer> s = new HashSet<>(List.of(1, 2, 2, 3, 3));\nSystem.out.println(s.size());"),True),
 q(I,"What is the output?","20",["10","null","Error"],"get returns the value stored for the key.",M('Map<String, Integer> m = new HashMap<>();\nm.put("a", 10);\nm.put("b", 20);\nSystem.out.println(m.get("b"));'),True),
 q(I,"What is the output?","caught",["Nothing","Error","caught done"],"ArithmeticException is thrown by integer division by zero.",M('try {\n    int x = 5 / 0;\n} catch (ArithmeticException e) {\n    System.out.println("caught");\n}'),True),
 q(A,"What is the output?","caught done",["caught","done","done caught"],"catch runs first, then finally.",M('try {\n    int x = 5 / 0;\n} catch (ArithmeticException e) {\n    System.out.print("caught ");\n} finally {\n    System.out.println("done");\n}'),True),
 q(A,"What is the difference between a checked and an unchecked exception?","Checked exceptions must be handled or declared; unchecked ones need not be",["Checked ones never happen at run time","Unchecked ones can only be thrown by the JVM","There is no difference"],"IOException is checked; NullPointerException is unchecked."),
 q(A,"What is the output?","[a, b, c]",["[c, b, a]","a b c","Error"],"A TreeSet keeps its items sorted.",M('Set<String> s = new TreeSet<>(List.of("c", "a", "b"));\nSystem.out.println(s);'),True),
]),
]

from bank_java2 import SECTIONS2
SECTIONS = SECTIONS + SECTIONS2
