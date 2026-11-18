from qlib import B, I, A, q
LANG = "js"
SECTIONS = [
("html", "HTML", [
 q(B,"What does HTML stand for?","HyperText Markup Language",["High Text Machine Language","HyperTool Markup Logic","Home Tool Markup Language"],"HTML describes the structure of a web page."),
 q(B,"Which tag creates a hyperlink?","<a>",["<link>","<href>","<url>"],"<a href=\"...\">text</a>"),
 q(B,"Which tag is the largest heading?","<h1>",["<head>","<h6>","<title>"],"h1 is the top-level heading; h6 is the smallest."),
 q(I,"Which attribute gives an image text for screen readers?","alt",["title only","src","name"],"alt text also shows if the image fails to load."),
 q(I,"Which tag should hold the main navigation links?","<nav>",["<div class=\"x\"> only","<menu> only","<section> only"],"Semantic tags like <nav>, <header>, <main> and <footer> describe meaning."),
 q(I,"What is the difference between <div> and <span>?","div is a block element; span is inline",["div is inline; span is block","They are the same","span is only for images"],"A block starts on a new line; inline flows with text."),
 q(A,"Why use semantic tags like <article> instead of many <div>s?","They help accessibility, search engines and readability",["They are faster to download","They add colours automatically","Browsers refuse to show divs"],"Meaningful tags describe the page structure."),
 q(A,"What does the viewport meta tag do for mobile pages?","Lets the page width follow the device width",["Hides the address bar","Blocks zooming always","Loads the desktop version"],"Without it, phones show a zoomed-out desktop layout."),
 q(A,"Which input type shows a masked text box for secrets?","password",["secret","hidden","mask"],"type=\"hidden\" is invisible; type=\"password\" hides the characters."),
]),
("css", "CSS", [
 q(B,"What does CSS stand for?","Cascading Style Sheets",["Creative Style System","Computer Style Sheets","Colorful Style Syntax"],"CSS styles how HTML looks."),
 q(B,"Which property changes the text colour?","color",["font-color","text-style","fg"],"color: red;"),
 q(B,"How do you select an element with id=\"box\" in CSS?","#box",[".box","box","*box"],"# is for ids; . is for classes."),
 q(I,"Which CSS property controls the space inside an element's border?","padding",["margin","spacing","gap only"],"margin is outside the border."),
 q(I,"What does display: flex do?","Lays out children in a flexible row or column",["Hides the element","Makes text bold","Makes the element float"],"Flexbox aligns and spaces items easily."),
 q(I,"What does a media query like @media (max-width: 600px) do?","Applies styles only on screens up to 600px wide",["Loads a video","Limits the file size","Blocks the page on desktops"],"It is the core of responsive design."),
 q(A,"Which rule wins when two selectors target the same element with the same specificity?","The one written later",["The one written first","The shorter one","The one with more properties"],"This is the 'cascade'. Specificity is checked first."),
 q(A,"Which has the highest specificity?","An inline style attribute",["A class selector","An element selector","A universal selector (*)"],"Order: inline > id > class > element."),
 q(A,"What does box-sizing: border-box change?","Width includes padding and border",["Adds a box shadow","Makes the border thicker","Removes the margin"],"It makes sizing more predictable."),
]),
("jsbasics", "JavaScript Basics", [
 q(B,"Which keyword declares a variable that cannot be reassigned?","const",["let","var","static"],"const prevents reassignment of the variable."),
 q(B,"Which symbol means strict equality in JavaScript?","===",["==","=","!="],"=== compares value and type."),
 q(B,"Which method adds an item to the end of an array?","push()",["add()","append()","insert()"],"arr.push(4)."),
 q(I,"What is the output?","3",["12","1 2","NaN"],"Both are numbers, so + adds them.","console.log(1 + 2);",True),
 q(I,"What is the output?","12",["3","NaN","Error"],"A string with + joins instead of adding.","console.log('1' + 2);",True),
 q(I,"What is the output?","[ 2, 4, 6 ]",["[ 1, 2, 3 ]","[ 2, 3, 4 ]","2,4,6"],"map returns a new array with each value doubled.","console.log([1, 2, 3].map(x => x * 2));",True),
 q(A,"What is the output?","true",["false","undefined","Error"],"== converts types before comparing, so '5' == 5 is true.","console.log('5' == 5);",True),
 q(A,"What is the output?","false",["true","undefined","Error"],"=== does not convert types.","console.log('5' === 5);",True),
 q(A,"What is the output?","undefined",["null","0","Error"],"A variable declared with var is hoisted and starts as undefined.","console.log(typeof x === 'undefined' ? 'undefined' : 'defined');\nvar x = 5;",True),
]),
("jsdeep", "JavaScript: Functions, Objects & Async", [
 q(B,"Which syntax is an arrow function?","(a, b) => a + b",["function => (a, b)","a, b -> a + b","fn(a, b) { a + b }"],"Arrow functions are a short way to write functions."),
 q(B,"How do you read the property name of object p?","p.name",["p->name","p::name","name(p)"],"Dot notation (or p['name'])."),
 q(B,"Which JavaScript method turns an object into JSON text?","JSON.stringify()",["JSON.parse()","JSON.text()","toJSON.string()"],"JSON.parse does the opposite."),
 q(I,"What is the output?","10",["5","undefined","Error"],"The function uses its parameter.","const f = x => x * 2;\nconsole.log(f(5));",True),
 q(I,"What is the output?","Asha",["undefined","{}","Error"],"Object destructuring picks a property into a variable.","const { name } = { name: 'Asha', age: 20 };\nconsole.log(name);",True),
 q(I,"What is the output?","[ 1, 2, 3, 4 ]",["[ 1, 2, 3 ]","[ [ 1, 2, 3 ], 4 ]","4"],"The spread operator copies the items into a new array.","const a = [1, 2, 3];\nconsole.log([...a, 4]);",True),
 q(A,"What is the output?","1 3 2",["1 2 3","3 1 2","2 3 1"],"setTimeout callbacks run after the current code finishes, even with 0 delay.","process.stdout.write('1 ');\nsetTimeout(() => process.stdout.write('2'), 0);\nprocess.stdout.write('3 ');",True),
 q(A,"What does a Promise represent?","A value that will be available later (or an error)",["A guarantee that code is fast","A kind of loop","A variable that never changes"],"It is used with then/catch or async/await."),
 q(A,"What is the output?","10",["5","Error","undefined"],"A closure remembers the variable from its outer function.","function make() {\n  let n = 5;\n  return () => n * 2;\n}\nconsole.log(make()());",True),
]),
("react", "React Basics", [
 q(B,"What is React?","A JavaScript library for building user interfaces",["A database","A CSS framework","A web server"],"React builds UIs from components."),
 q(B,"What is a component in React?","A reusable piece of the user interface",["A CSS file","A database table","A server route"],"Components are usually functions that return JSX."),
 q(B,"What is JSX?","HTML-like syntax inside JavaScript",["A new database language","A CSS preprocessor","A test tool"],"It is compiled to JavaScript function calls."),
 q(I,"Which hook stores a value that makes the component re-render when it changes?","useState",["useEffect only","useRef only","useMemo only"],"const [n, setN] = useState(0)."),
 q(I,"What are props?","Inputs passed from a parent component to a child",["Private variables inside a component","CSS properties","Database fields"],"Props are read-only for the child."),
 q(I,"Why does a list in React need a key on each item?","So React can track which items changed",["To style the items","To sort the items","To make the items clickable"],"Use a stable unique id, not a changing index."),
 q(A,"When does useEffect(() => {...}, []) run?","Once, after the first render",["On every render","Never","Before the first render"],"An empty dependency list means 'only on mount'."),
 q(A,"Why should you not change state directly, like state.count++?","React would not know it changed, so the screen may not update",["It is a syntax error","It deletes the component","It runs twice"],"Use the setter function from useState."),
 q(A,"What is the virtual DOM used for?","Updating only the parts of the page that changed",["Storing user passwords","Replacing HTML","Running a server"],"React compares the old and new trees and updates the real DOM minimally."),
]),
]

from bank_web2 import SECTIONS2
SECTIONS = SECTIONS + SECTIONS2
