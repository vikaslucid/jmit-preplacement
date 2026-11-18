from qlib import B, I, A, q
SECTIONS2 = [
("tricky", "Placement Special: Tricky Output", [
 q(B,"What is the output?","ab2",["2","ab","ab0"],"printf returns the number of characters it printed, here 2. The inner printf runs first.",'int main(void){\n    printf("%d", printf("ab"));\n    return 0;\n}',True),
 q(B,"What is the output?","97",["a","A","Error"],"A character constant has the type int in C, so %d shows its code.",'int main(void){\n    printf("%d", \'a\');\n    return 0;\n}',True),
 q(B,"What is the output?","C",["A","67","Error"],"'A' + 2 is the code of 'C'.",'int main(void){\n    char c = \'A\' + 2;\n    printf("%c", c);\n    return 0;\n}',True),
 q(I,"What is the output?","4.0",["4","5.0","2.5"],"5/2 is 2 (integer division) and 2 * 2.0 is 4.0.",'int main(void){\n    printf("%.1f", 5 / 2 * 2.0);\n    return 0;\n}',True),
 q(I,"What is the output?","F",["T","TF","Nothing"],"printf(\"\") prints nothing and returns 0, which is false.",'int main(void){\n    if (printf(""))\n        printf("T");\n    else\n        printf("F");\n    return 0;\n}',True),
 q(I,"What is the output?","4",["3","8","Error"],"sizeof of a string literal includes the terminating null: a, b, c and \\0.",'int main(void){\n    printf("%d", (int)sizeof("abc"));\n    return 0;\n}',True),
 q(A,"What is the output?","4",["3","5","Error"],"a[i] is *(a+i), which is the same as i[a]. So 1[a] is a[1].",'int main(void){\n    int a[3] = {1, 2, 3};\n    printf("%d", a[1] + 1[a]);\n    return 0;\n}',True),
 q(A,"What is the output?","1",["11","0","10"],"The ?: operator has very low precedence: x==5 ? 1 : (0+10).",'int main(void){\n    int x = 5;\n    printf("%d", x == 5 ? 1 : 0 + 10);\n    return 0;\n}',True),
 q(A,"What is the output?","-1",["1","0","255"],"A plain char may be signed. 255 does not fit, so it wraps to -1 on typical compilers.",'int main(void){\n    signed char c = (signed char)255;\n    printf("%d", c);\n    return 0;\n}',True),
]),
("misc", "Enums, Typedef & Function Pointers", [
 q(B,"What is the value of B in enum { A, B, C }?","1",["0","2","B"],"Enum constants count up from 0."),
 q(B,"What does typedef do?","Gives a new name to an existing type",["Creates a new variable","Allocates memory","Defines a function"],"typedef unsigned int uint;"),
 q(B,"In main(int argc, char *argv[]), what is argc?","The number of command-line arguments",["The first argument","The program name","The return value"],"argc counts the program name too."),
 q(I,"What is the output?","7",["5","6","C"],"After A=5, the next constants are 6 and 7.",'enum { A = 5, B, C };\nint main(void){\n    printf("%d", C);\n    return 0;\n}',True),
 q(I,"What is the output?","5",["3","2","Error"],"A function pointer can call the function it points to.",'int add(int a, int b){ return a + b; }\nint main(void){\n    int (*f)(int, int) = add;\n    printf("%d", f(2, 3));\n    return 0;\n}',True),
 q(I,"What is argv[0] normally?","The name used to run the program",["The first user argument","The number of arguments","NULL"],"User arguments start at argv[1]."),
 q(A,"What does const int *p mean?","p points to an int that cannot be changed through p",["p cannot point elsewhere","p is a constant number","p is NULL"],"int *const p is the version where p itself is fixed."),
 q(A,"What does the volatile keyword tell the compiler?","The value may change unexpectedly, so do not optimise away reads",["The value is constant","The value is stored on the heap","The value is private"],"Used for hardware registers and shared flags."),
 q(A,"What is a void pointer?","A pointer that can hold the address of any type",["A pointer to nothing at all","A pointer that cannot be used","A function pointer"],"You must cast it back before dereferencing."),
]),
]
