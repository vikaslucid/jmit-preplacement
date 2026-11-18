## How to use this handout
Build tiny pages as you read. Seeing a change in the browser is the fastest way to remember.

## HTML
- Use semantic tags: `header`, `nav`, `main`, `section`, `article`, `footer`. They help screen readers and search engines.
- Every `img` needs an `alt` text. Every form field needs a `label`.
- Block elements (`div`, `p`) start on a new line. Inline elements (`span`, `a`) flow within text.

## CSS
- Box model, from inside out: content, padding, border, margin. `box-sizing: border-box` makes width include padding and border.
- Selector strength: inline style, then `#id`, then `.class`, then tag. Later rules win when strength is equal.
- Layout: Flexbox for one direction (`display: flex; justify-content; align-items`), Grid for rows and columns together.
- Responsive design: `<meta name="viewport" ...>` and media queries such as `@media (max-width: 600px)`. Design for mobile first.

## JavaScript basics
- `let` and `const` are block scoped. Prefer `const`. Avoid `var`.
- `===` compares value and type. `==` converts first (`"5" == 5` is `true`).
- Falsy values: `0`, `""`, `null`, `undefined`, `NaN`, `false`.
- Arrays: `map` transforms, `filter` selects, `reduce` combines.

```js
const doubled = [1, 2, 3].map((n) => n * 2);   // [2, 4, 6]
```

## Functions, objects and async
- Functions are values: they can be passed around. Arrow functions `(a) => a + 1` do not have their own `this`.
- A closure is a function that remembers the variables around where it was created.
- JavaScript is single threaded. `Promise` and `async/await` handle waiting (for example `fetch`) without blocking.

```js
const res = await fetch("/api/topics");
const data = await res.json();
```

## DOM and events
- The DOM is the page as objects. `document.querySelector(".x")` finds an element. Change it with `textContent` or `classList`.
- `addEventListener("click", fn)` reacts to events. Events bubble up from the child to its parents.

## React basics
- A component is a function that returns what to show. Data goes in through props and is kept in state (`useState`).
- Changing state re-renders the component. Never change state directly.
- Give list items a stable `key`. `useEffect` runs code after rendering, such as loading data.

## Browser, HTTP and storage
- `localStorage` keeps data until cleared. `sessionStorage` lasts for the tab. Cookies are sent to the server with every request.
- Never store passwords or secrets in browser storage.

## Accessibility checklist
- Can you use the page with only the keyboard? Is there enough colour contrast? Do images have alt text?
