## How to use this handout
Learn the idea, then check yourself with the chapter quiz. In interviews, always explain with a short example.

## Basics, types and operators
- Eight primitives: `byte`, `short`, `int`, `long`, `float`, `double`, `char`, `boolean`. Everything else is an object.
- `int / int` is integer division. `5 / 2` is `2`.
- `char` is a number: `'a' + 1` is `98` (an `int`). Cast to get a letter: `(char)('a' + 1)`.
- `==` on objects compares references. Use `.equals()` to compare contents.

## Strings
- `String` is immutable. Methods such as `toUpperCase()` return a new string and leave the old one alone.
- String literals are shared in the string pool, so `"hi" == "hi"` is `true`, but `new String("hi") == "hi"` is `false`.
- For many appends use `StringBuilder`, which is mutable and faster in loops.

## Classes and the four pillars
- **Encapsulation:** private fields, public getters and setters.
- **Inheritance:** `class Dog extends Animal`. Java allows one parent class but many interfaces.
- **Polymorphism:** a parent reference can hold a child object, and the child's overridden method runs (runtime polymorphism).
- **Abstraction:** hide the "how" behind an abstract class or interface.
- Overloading: same name, different parameters, chosen at compile time. Overriding: same signature in the child, chosen at run time.

```java
Animal a = new Dog();
a.sound();   // runs Dog's sound()
```

## Constructors, static, final
- A constructor has the class name and no return type. `super(...)` calls the parent constructor and must be the first line.
- `static` belongs to the class, not to an object. `final` on a variable means assign once, on a method means cannot override, on a class means cannot extend.
- An abstract class can have both implemented and abstract methods. An interface lists what a class can do.

## Exceptions
- Checked exceptions (such as `IOException`) must be handled or declared. Unchecked (`RuntimeException`, such as `NullPointerException`) need not be.
- `finally` runs whether or not an exception happens. Try-with-resources closes resources automatically.
- Catch the specific exception first, the general one last.

## Collections
- `List` keeps order and allows duplicates (`ArrayList` is fast to read, `LinkedList` is fast to insert in the middle).
- `Set` has no duplicates (`HashSet` unordered, `TreeSet` sorted, `LinkedHashSet` insertion order).
- `Map` stores key-value pairs (`HashMap`, `TreeMap`). Keys must be unique.
- If you put your own class in a `HashSet` or as a `HashMap` key, override both `equals` and `hashCode`.

## Wrappers and generics
- `Integer` wraps `int`. Autoboxing converts automatically. `Integer` values from -128 to 127 are cached, so `==` can surprise you outside that range.
- Generics (`List<String>`) catch type errors at compile time.

## Placement traps checklist
- A `finally` with `return` overrides earlier returns.
- A static method cannot be overridden, only hidden.
- `main` must be `public static void main(String[] args)`.
- Know why `String` is immutable: security, caching and thread safety.
