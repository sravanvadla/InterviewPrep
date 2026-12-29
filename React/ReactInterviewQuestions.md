# React Interview Questions

## Q) What is `key` in React? Why do we need it? What if we don't have it?

**A)** In React, a `key` is a special attribute that helps React identify which item in a list corresponds to which item in the previous render.

Keys are important during reconciliation, especially when list items are added, removed, or reordered.

### 1. What is a key in React?

Suppose you want to display a list of users:

```jsx
function Users() {
  const users = [
    { id: 101, name: "Ravi" },
    { id: 102, name: "Priya" },
    { id: 103, name: "Kiran" }
  ];

  return (
    <div>
      {users.map(user => (
        <p key={user.id}>{user.name}</p>
      ))}
    </div>
  );
}
```

Here, `key={user.id}` gives each list item a stable, unique identity among its siblings.

### Why keys are needed

In React, reconciliation is the process React uses to compare the previous UI representation with the new one and determine what needs to change in the DOM. Keys help React match list items between renders so it can update, insert, remove, or move the right items efficiently.

In simple words, React avoids rebuilding the entire page whenever state changes. It figures out which parts of the UI need updating.

### Reconciliation vs. rendering vs. DOM updates

| Concept | Meaning |
|---|---|
| Rendering | React calls your component to calculate its next UI representation. |
| Reconciliation | React compares the previous and next representations to determine what changed. |
| Commit / DOM update | React applies the required changes to the DOM. |

These are related stages, but they are not the same thing.

React renders first, then reconciliation determines what changed, and then React commits the necessary changes to the DOM.

The word **rendering** can be confusing because it has two meanings: calling a component to calculate its UI, and displaying that UI in the browser.

### Correct sequence

1. **State or props change**  
   Example: `count` changes from `0` to `1`.
2. **Render**  
   React calls the component to calculate the new UI representation.
3. **Reconciliation**  
   React compares the previous and new UI representations.
4. **Commit**  
   React applies the necessary DOM changes.

## Q) Can we sometimes use `useEffect` as a post-update callback?

**A)** Yes. In functional components, `useEffect` can handle many tasks that you might perform in a class component's post-update callback.

### 1. Class component — post-update callback

```jsx
this.setState(
  { count: 1 },
  () => {
    console.log("Updated count:", this.state.count);
  }
);
```

The callback runs after React commits the state update.

### 2. Functional component — `useEffect`

```jsx
const [count, setCount] = useState(0);

useEffect(() => {
  console.log("Updated count:", count);
}, [count]);
```

Whenever `count` changes and the effect runs, it logs the updated value.

## Q) What does the dependency array of `useEffect` affect?

**A)** The dependency list controls when React re-synchronizes an Effect with the reactive values used by its setup function.

### Introduction to `useEffect`

The `useEffect` Hook is used to perform side effects in functional components. These can include data fetching, subscriptions, or manually changing the DOM. It takes a setup function and an optional dependency array.

### Dependency array

The dependency array is the second argument to `useEffect`. It lists the reactive values that the Effect depends on:

```jsx
useEffect(() => {
  // Side effect logic here
}, [dependency1, dependency2]);
```

The three common dependency-list forms produce different setup and cleanup schedules.

### Empty dependency array (`[]`)

The Effect setup runs after the initial commit. Its cleanup runs when the component is removed from the screen.

This is roughly analogous to `componentDidMount` plus `componentWillUnmount`, with an important caveat: at a Strict Mode root in development, React performs an extra Effect setup-and-cleanup cycle before the real setup. This stress-tests cleanup; it does not represent a second production mount.

```jsx
useEffect(() => {
  // Setup runs after the initial commit
  return () => {
    // Cleanup runs when the component is removed
  };
}, []);
```

### Dependency array with values

The Effect setup runs after the initial commit and again when any listed dependency changes. React compares each dependency with its previous value using `Object.is`. This is an identity/value comparison, not a deep comparison; inline objects, arrays, and functions have a new identity on each render unless memoized.

When a dependency changes, React first runs the previous cleanup (if provided), then runs the setup with the new values.

```jsx
useEffect(() => {
  // Setup runs after the initial commit and when either dependency changes
  return () => {
    // Cleanup runs before the next setup, and when the component is removed
  };
}, [dependency1, dependency2]);
```

### No dependency array

Without a dependency array, the Effect setup runs after every commit. If a cleanup is provided, React runs it before the next setup and when the component is removed. An expensive Effect can cause performance issues.

```jsx
useEffect(() => {
  // Setup runs after every commit
  return () => {
    // Cleanup runs before the next setup and when the component is removed
  };
});
```

### Flow summary

- **No dependency array:** run setup after every commit.
- **Empty array:** run setup after the initial commit; skip it on later commits.
- **Values listed:** run setup after the initial commit, then compare dependencies with `Object.is` after each commit. If any changed, run the previous cleanup and then the new setup; otherwise, skip the Effect.
- **Removal:** run the latest cleanup, if one was provided.

## Q) What is the React event loop? Can you explain it clearly?

**A)** React does not have its own separate event loop. React runs as JavaScript in the browser, which uses the JavaScript event loop to coordinate synchronous code, asynchronous callbacks, and opportunities to update the screen. React also has its own scheduler for coordinating rendering work.

### 1. What happens when you click a button?

Imagine this React component:

```jsx
function Counter() {
  const [count, setCount] = useState(0);

  function handleClick() {
    console.log("A");

    setCount(count + 1);

    console.log("B");
  }

  return (
    <button onClick={handleClick}>
      Count: {count}
    </button>
  );
}
```

When you click the button:

1. The browser detects the click and calls `handleClick`.
2. JavaScript runs the handler synchronously: it logs `A`, requests a state update, then logs `B`.
3. After the handler, React processes the update, renders the component, and commits the necessary DOM change.
4. The button displays `Count: 1`.

The logs from the handler are:

```text
A
B
```

`setCount` requests a state update; it does not synchronously replace the displayed UI in the middle of the handler. React typically batches updates from an event handler and processes them after the handler completes.

### 2. What is the JavaScript event loop?

JavaScript usually executes code on the browser's main thread. The event loop coordinates when queued work can run after the current JavaScript execution finishes.

- **Call stack:** Executes the current JavaScript functions.
- **Queues:** Hold callbacks waiting to execute, including tasks and microtasks.
- **Event loop:** Coordinates queued work with the call stack and browser execution.

This is a simplified model; browsers have additional scheduling and rendering rules.

For example:

```js
console.log("1");

setTimeout(() => console.log("2"), 0);

Promise.resolve().then(() => console.log("3"));

console.log("4");
```

Output:

```text
1
4
3
2
```

Why:

1. `"1"` prints immediately.
2. The timer callback is queued as a task.
3. The Promise callback is queued as a microtask.
4. `"4"` prints before the current JavaScript execution finishes.
5. The Promise microtask runs before the timer task.
6. The timer callback runs afterward. `setTimeout(..., 0)` does not mean the callback runs immediately.

### 3. How does this relate to React?

React uses the JavaScript runtime to handle event handlers and asynchronous work, while its own scheduler coordinates rendering work.

```jsx
function Example() {
  const [count, setCount] = useState(0);

  function handleClick() {
    console.log("A");

    setCount(c => c + 1);

    Promise.resolve().then(() => {
      console.log("B");
    });

    console.log("C");
  }

  return (
    <button onClick={handleClick}>
      {count}
    </button>
  );
}
```

When you click once, the handler's synchronous output is:

```text
A
C
```

The Promise callback later logs:

```text
B
```

React schedules the state update and typically batches updates made in the event handler. Do not infer the exact timing of the render and commit relative to the Promise callback from these logs alone; React's scheduling and batching rules determine that.

### 4. What happens when a React component calls an API?

Consider a React application calling an API:

```jsx
function Users() {
  const [users, setUsers] = useState([]);

  useEffect(() => {
    fetch("/api/users")
      .then(response => response.json())
      .then(data => setUsers(data));
  }, []);

  return <div>{users.length} users</div>;
}
```

The flow is:

1. React renders the component.
2. After the initial commit, `useEffect` runs and starts the API request.
3. The browser handles the network operation without synchronously blocking the JavaScript main thread while waiting for the response.
4. When the response arrives, the Promise callbacks process the data.
5. `setUsers(data)` requests a React state update.
6. React renders the component with the new users and commits the necessary DOM changes.

Waiting for an API response does not mean JavaScript must sit idle and block the main thread.

## Q) Explain `useRef`

**A)** In React, `useRef` is a Hook that lets you store a value between renders without causing the component to re-render when that value changes. It is also commonly used to access DOM elements, such as an input field.

### Example: Store a value without re-rendering

Suppose you want to count how many times a button is clicked, but you don't need that count to appear in the UI.

```jsx
import React, { useRef } from "react";

function ClickCounter() {
  const countRef = useRef(0);

  const handleClick = () => {
    countRef.current++;
    console.log(countRef.current);
  };

  return (
    <button onClick={handleClick}>
      Click Me
    </button>
  );
}

export default ClickCounter;
```

### Real-world scenario: Prevent duplicate employee creation

Imagine a user submits an employee form. The API takes 2 seconds to respond. During those 2 seconds, the user clicks Submit five times.

Without protection, the frontend might send multiple requests and create duplicate employee records.

We can use `useRef` to track whether a submission is already in progress.

```jsx
import { useRef, useState } from "react";

function CreateEmployee() {
  const isSubmitting = useRef(false);
  const [message, setMessage] = useState("");

  async function handleSubmit() {
    // Prevent duplicate submissions
    if (isSubmitting.current) {
      return;
    }

    isSubmitting.current = true;
    setMessage("Creating employee...");

    try {
      const response = await fetch(
        "http://localhost:8080/api/employees",
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json"
          },
          body: JSON.stringify({
            name: "Sravan",
            department: "Engineering"
          })
        }
      );

      if (!response.ok) {
        throw new Error("Failed to create employee");
      }

      setMessage("Employee created successfully!");
    } catch (error) {
      setMessage("Failed to create employee.");
    } finally {
      isSubmitting.current = false;
    }
  }

  return (
    <div>
      <h2>Create Employee</h2>

      <button onClick={handleSubmit}>
        Submit
      </button>

      <p>{message}</p>
    </div>
  );
}
```

## Q) What is `useMemo()` in React?

**A)** `useMemo()` in React is a Hook used to cache the result of a calculation so React can reuse that result on subsequent renders instead of recalculating it when its dependencies have not changed. It is most useful for expensive calculations.

### 1. Real-world example: Search employees

Imagine your application has 10,000 employees. The user searches by name, and React filters the employee list.

Without `useMemo`, the filtering calculation runs on every render, even if the employee list and search text have not changed.

With `useMemo`, React can reuse the previous filtered result until its dependencies change.

An employee directory might display a search field, a theme toggle, and matching employees:

```text
Employee directory
Search name or role...
4 employees found

Sravan — Java Developer
Rahul — React Developer
Priya — QA Engineer
Sandeep — Java Developer
```

In a React implementation, `useMemo` can reuse the filtered array when only the theme changes.

### 2. How to implement it in React

```jsx
import { useMemo, useState } from "react";

function EmployeeList({ employees }) {
  const [search, setSearch] = useState("");
  const [darkMode, setDarkMode] = useState(false);

  const filteredEmployees = useMemo(() => {
    console.log("Filtering employees...");

    return employees.filter(employee =>
      employee.name
        .toLowerCase()
        .includes(search.toLowerCase())
    );
  }, [employees, search]);

  return (
    <div className={darkMode ? "dark" : "light"}>
      <input
        value={search}
        onChange={e => setSearch(e.target.value)}
        placeholder="Search employees"
      />

      <button onClick={() => setDarkMode(!darkMode)}>
        Toggle theme
      </button>

      {filteredEmployees.map(employee => (
        <p key={employee.id}>{employee.name}</p>
      ))}
    </div>
  );
}
```

### Understand this line

```jsx
const filteredEmployees = useMemo(() => {
  return employees.filter(employee =>
    employee.name.toLowerCase().includes(search.toLowerCase())
  );
}, [employees, search]);
```

- **First argument:** The calculation React should execute.
- **Second argument:** The dependencies that determine when to recalculate.

If `employees` or `search` changes, React recalculates the filtered list. If only `darkMode` changes, React can reuse the cached result.

`employees` should have a stable reference between renders for this optimization to work effectively. If a parent creates a new array on every render, its reference changes and the calculation runs again.

### 3. What happens without `useMemo` vs. with `useMemo`?

Suppose the user toggles dark mode but does not change the search text.

**Without `useMemo`:** The theme changes, React renders the component, and the employees are filtered again.

**With `useMemo`:** The theme changes and React still renders the component, but it can reuse the cached filtered list because the dependencies have not changed.

**Important:** `useMemo` does not prevent the component from rendering. It only memoizes the calculation's result.

## Q) Show a central state store diagram where components dispatch updates and read shared state

**A)** This central store architecture is similar to Redux architecture. You can implement a simpler version using React's `useReducer` and Context.

### E-commerce: Central state store

```mermaid
flowchart TD
  Product["Product Component: Add to cart"]
  Cart["Cart Component: Change quantity"]
  Order["Order Component: Place order"]
  Payment["Payment Component: Pay for order"]

  Product --> Dispatch["dispatch(action): Request a state update"]
  Cart --> Dispatch
  Order --> Dispatch
  Payment --> Dispatch

  Dispatch --> Reducer["Reducer function: Calculate the next state"]
  Reducer --> State["Central state: Cart, order, payment status"]
  State --> Provider["Context.Provider: Expose the current state"]
  Provider --> Read["useContext(): Read shared state"]

  Read --> Product
  Read --> Cart
  Read --> Order
  Read --> Payment
```

Components send actions to request updates. The reducer handles the action and calculates the next state without mutating the existing state. The provider exposes the current state, and components read it with `useContext()` to render the updated UI.

### How it works

1. The Product component calls `dispatch({ type: "ADD_TO_CART", product })`.
2. The reducer calculates the updated cart and returns the next state.
3. React updates the state managed by `useReducer`.
4. The provider supplies the updated state to descendant components.
5. Components consuming the changed context value re-render with the updated state.

**Important:** Components dispatch actions to request changes; they do not directly modify the central state. The reducer must be pure; API calls for placing orders or making payments belong outside the reducer, with their results dispatched as actions.

### Which React APIs are involved?

| API | Purpose |
|---|---|
| `useReducer()` | Manages state transitions using a reducer and returns the current state and `dispatch`. |
| `dispatch()` | Sends actions to request a state update through the reducer. |
| `Context.Provider` | Makes state and dispatch available to descendant components. |
| `useContext()` | Lets components read shared state and access dispatch from context. |

In Redux, components typically use `useDispatch()` to dispatch actions and `useSelector()` to read selected state. With `useReducer` and Context, `useContext()` accesses whichever state or dispatch values the provider exposes.

## Q) What are React Fragments used for?

**A)** React Fragments are used to group multiple elements without adding extra nodes to the DOM. This is useful when you want to return multiple elements from a component's render method without wrapping them in an additional HTML element. You can use the shorthand syntax `<>...</>` or the `React.Fragment` syntax.

```jsx
return (
  <>
    <ChildComponent1 />
    <ChildComponent2 />
  </>
);
```

## Q) How do you debug React applications?

**A)** For a Senior Java Developer interview, you can explain React debugging as a systematic process: reproduce the issue, identify the cause using browser tools and React Developer Tools, fix it, and verify the result.

Let's understand it with practical examples.

### 1. Tools I use to debug React applications

#### Browser DevTools: Console

I check JavaScript errors, React warnings, failed API calls logged by the application, and stack traces.

Example: `Cannot read properties of undefined`.

#### Network tab

I inspect API requests, status codes, request payloads, response bodies, headers, and request timing.

Example: A Spring Boot API returns HTTP `500` or `401`.

#### React Developer Tools

I inspect the component tree, props, state, and component rendering behavior.

Example: API data exists, but the component displays nothing.

#### VS Code debugger

I set breakpoints, step through code, inspect variables, and follow the call stack.

Example: An event handler receives an unexpected value.

### 2. Real example: React page is not displaying employee data

Suppose your React application calls a Spring Boot API to retrieve employees, but the page is blank.

```jsx
import { useEffect, useState } from "react";

function EmployeeList() {
  const [employees, setEmployees] = useState([]);

  useEffect(() => {
    fetch("/api/employees")
      .then(response => response.json())
      .then(data => setEmployees(data))
      .catch(error => console.error(error));
  }, []);

  return (
    <ul>
      {employees.map(employee => (
        <li key={employee.id}>
          {employee.name}
        </li>
      ))}
    </ul>
  );
}
```

Here is how I would debug it.

#### Step 1: Check the Console

Look for JavaScript errors, such as `employees.map is not a function`, or warnings about missing keys.

#### Step 2: Check the Network tab

Open DevTools > Network > Fetch/XHR > select `/api/employees`.

| HTTP status | What to check |
|---|---|
| `200` | Request succeeded; inspect the response. |
| `401` or `403` | Check authentication or authorization. |
| `404` | Check the API URL and routing. |
| `500` | Investigate the backend error. |

#### Step 3: Add a breakpoint or log

```jsx
.then(data => {
  console.log("Employee response:", data);
  setEmployees(data);
})
```

Verify whether the API returns an array or an object containing an array.

#### Step 4: Inspect component state

Use React Developer Tools to confirm that `employees` contains the expected data and check whether the component renders correctly.

For example, the backend might return:

```json
{
  "employees": [
    { "id": 1, "name": "Ravi" }
  ]
}
```

But the component expects an array. In that case, this line is wrong:

```jsx
setEmployees(data);
```

It should be:

```jsx
setEmployees(data.employees);
```

The key debugging skill is to identify exactly where the data stops matching expectations rather than randomly changing the code.

## Q) Optimizations in React

**A)** React optimization means making your application render faster, respond quickly to user interactions, and avoid unnecessary work.

Let's understand this with a real-time e-commerce application, which is a good example for a Senior Full Stack Developer interview.

### 1. Common React optimization techniques

| Technique | Purpose | Example |
|---|---|---|
| `React.memo` | Avoid unnecessary component re-renders when props are unchanged | Product card |
| `useMemo` | Cache an expensive calculation | Filter 10,000 products |
| `useCallback` | Keep a function reference stable between renders | Passing callbacks to child components |
| Code splitting | Load code only when needed | Load checkout page on demand |
| Virtualization | Render only visible items in a large list | Product catalog with thousands of items |
| Debouncing | Reduce how often an operation runs | Search products while typing |
| State optimization | Avoid updating unrelated components | Keep cart state separate from modal state |
| Lazy loading | Load images or components when needed | Product images below the fold |
| Avoid unnecessary effects | Prevent redundant state updates and render cycles | Derive filtered data directly |
| API optimization | Reduce network latency and duplicate requests | Pagination and caching |

### 2. Understand the most important techniques

#### A. `React.memo`: Prevent unnecessary child renders

Imagine an e-commerce page with a product list and a cart counter. When the cart count changes, the product cards should not all re-render if their props remain unchanged.

Without memoization:

```jsx
function ProductCard({ product }) {
  console.log("ProductCard rendered");

  return <div>{product.name}</div>;
}
```

With `React.memo`:

```jsx
const ProductCard = React.memo(function ProductCard({ product }) {
  console.log("ProductCard rendered");

  return <div>{product.name}</div>;
});
```

React can skip rendering `ProductCard` when its props are unchanged, even if its parent renders again.

**Interview point:** `React.memo` is useful when a component renders frequently with the same props. It is not a guarantee that the component will never render again.

#### B. `useMemo`: Avoid recalculating expensive values

Suppose your application has 10,000 products. Whenever the user changes the cart count, you don't want to filter all products again if the search term and product list haven't changed.

```jsx
const filteredProducts = useMemo(() => {
  console.log("Filtering products");

  return products.filter(product =>
    product.name.toLowerCase().includes(search.toLowerCase())
  );
}, [products, search]);
```

React recalculates `filteredProducts` when `products` or `search` changes. Otherwise, it can reuse the cached result.

Remember:

- `React.memo` memoizes a component's render result.
- `useMemo` memoizes a calculated value.

#### C. `useCallback`: Keep callback references stable

Consider passing a function to a memoized child component.

```jsx
const ProductCard = React.memo(function ProductCard({ onAddToCart }) {
  return <button onClick={onAddToCart}>Add to cart</button>;
});

function ShoppingPage() {
  const [cartCount, setCartCount] = useState(0);

  const handleAddToCart = useCallback(() => {
    setCartCount(count => count + 1);
  }, []);

  return <ProductCard onAddToCart={handleAddToCart} />;
}
```

Without `useCallback`, a new function reference would ordinarily be created on every render. That could cause `ProductCard` to render again despite being wrapped in `React.memo`.

**Important:** `useCallback` is most useful when function identity matters, such as when passing callbacks to memoized children or using them as Hook dependencies. Don't apply it to every function automatically.

#### D. Code splitting: Load pages when needed

Suppose your application has Home, Products, Admin and Checkout pages. Users shouldn't necessarily download all page code when they first open Home.

```jsx
import { lazy, Suspense } from "react";

const Checkout = lazy(() => import("./Checkout"));

function App() {
  return (
    <Suspense fallback={<p>Loading checkout...</p>}>
      <Checkout />
    </Suspense>
  );
}
```

With `lazy`, React loads the component's module when it is first rendered, assuming your build setup supports code splitting.

**Real benefit:** Reduces the initial JavaScript bundle, potentially improving initial page loading.

#### E. List optimization: Use stable keys and virtualization

For a product list, always provide stable keys:

```jsx
{products.map(product => (
  <ProductCard key={product.id} product={product} />
))}
```

Stable keys help React correctly identify items when the list changes. They do not, by themselves, prevent re-renders.

If the list contains 20,000 products, consider virtualization with a library such as `react-window` or another suitable virtual-list implementation. This renders only the visible rows instead of creating thousands of DOM elements at once.

#### F. Debouncing: Reduce unnecessary API calls

Imagine the user searches for a product by typing `laptop`.

Without debouncing, typing each character might trigger an API call:

```text
l
la
lap
lapt
lapto
laptop
```

With debouncing, you can wait until the user stops typing for around 300 milliseconds before triggering the search.

```jsx
useEffect(() => {
  const timer = setTimeout(() => {
    fetchProducts(search);
  }, 300);

  return () => clearTimeout(timer);
}, [search, fetchProducts]);
```

This is a simplified example. Keep `fetchProducts` stable if it is defined inside the component or received as a prop. In production, also handle request cancellation or stale responses so an older search result cannot overwrite a newer one.

#### G. Avoid unnecessary state and effects

If a value can be calculated directly from existing state or props, you often don't need another state variable.

Avoid:

```jsx
const [filteredProducts, setFilteredProducts] = useState([]);

useEffect(() => {
  setFilteredProducts(
    products.filter(product => product.price < maxPrice)
  );
}, [products, maxPrice]);
```

Prefer:

```jsx
const filteredProducts = products.filter(
  product => product.price < maxPrice
);
```

If this calculation is genuinely expensive, use `useMemo`. The simpler version avoids an effect and the additional state update, which can otherwise cause an extra render cycle.

### 3. How do you identify performance problems?

In a real application, I would follow this order:

1. **Measure first:** Use React DevTools Profiler to identify components that render frequently or take a long time.
2. **Find the cause:** Check changing props, state updates, context updates and expensive calculations.
3. **Apply the right optimization:** Use memoization, state separation, virtualization, code splitting or API improvements as appropriate.
4. **Measure again:** Confirm that the change improved actual performance without introducing bugs.

### 4. Senior developer interview scenario

**Interviewer:** Your product page contains 1,000 product cards. When the user adds one product to the cart, the entire list appears to render again. How would you optimize it?

A good answer:

1. Use React DevTools Profiler to confirm which components are rendering and why.
2. Wrap expensive product cards in `React.memo` if their props remain unchanged.
3. Keep callback references stable with `useCallback` when that helps memoized children.
4. Avoid passing newly created objects or arrays as props on every parent render.
5. Use virtualization if the list is large enough that rendering all its DOM elements is expensive.
6. Keep state close to the components that need it, and measure the improvement.