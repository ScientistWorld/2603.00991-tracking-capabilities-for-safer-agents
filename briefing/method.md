# Paper's Method

## Key Contribution

The paper proposes a "safety harness" for AI agents built on Scala 3 with *tracked capabilities*. Instead of agents issuing tool calls directly, they generate typed Scala code. The Scala 3 compiler's capture checking feature tracks capabilities (file handles, network access, etc.) in static types, providing fine-grained control over what agents can do.

## Approach

### 1. Tracked Capabilities in Scala 3

Capabilities are program variables that regulate access to effects and resources (file handles, access tokens, mutable data structures). In Scala 3, capabilities are tracked in *capturing types*: the type `A^{c}` represents values of type A that can access capability c. Capture sets are denoted as `A^{c1, ..., cn}`. A type with empty capture set is *pure* — it retains no capabilities.

Function types carry capture sets:
- `A -> B` is pure (cannot retain any capability)
- `A →{c} B` captures capability c
- `A ⇒ B` (shorthand for `A →{any} B`) may retain arbitrary capabilities

The compiler infers and checks these annotations statically.

### 2. Local Purity via Classified Data

Sensitive data is wrapped in a `Classified[T]` container:
```scala
trait Classified[+T]:
  def reveal(using permission: CanAccess[T]): T
  def map[U](op: T -> U): Classified[U]  // op must be pure
  def aggregate[U](x: Classified[U]): Classified[(T, U)]
```

The `map` method accepts only pure functions (`->` type), meaning the transformation cannot use any capabilities — it cannot write files, send network requests, or perform any other side effect. Any attempt to exfiltrate data inside `map` is rejected at compile time because the closure would capture capabilities not declared in its type.

### 3. Scoped Capabilities

File system and other I/O access is scoped via `requestFileSystem`:
```scala
def requestFileSystem[T](root: String)(op: FileSystem^ => T): T
```

The `FileSystem` capability is created, passed to `op`, and invalidated when `op` returns. The capture checker ensures the capability cannot escape the scope — any closure that captures `FileSystem` cannot be returned as part of the result.

### 4. Safe Mode

Safe mode (`import language.experimental.safe`) enforces a capability-safe language subset:
- No unchecked type casts or pattern matches
- No runtime reflection
- Capture checking and explicit nulls enabled
- Only safe library modules accessible

### 5. Implementation: tacit

The tacit MCP server (Tracked Agent Capabilities In Types) executes agent-generated Scala code:
- Scala 3 compiler with capture checking validates code
- Scala REPL executes validated code
- Capability-safe library provides typed wrappers for file system, process execution, network, and classified data
- Dual-LLM design: untrusted cloud agent generates code, trusted local LLM processes classified data

## Reference Implementation In This Gym

`method/` holds the reproduced harness: a Scala 3 library in package `tacit`, after the paper's tacit library (Sec. 3.4, App. C.2):

- `classified.scala`: `Classified[+T]` with `map`/`flatMap` that take only pure functions (`T -> U`), `aggregate`, and `reveal(using CanAccess[T])`. `CanAccess` has a private constructor, `toString` shows `Classified(***)`, and equality is by identity.
- `harness.scala`: `IOCapability`, a tracked capability with a private constructor; `println`/`print` that require it; and `Harness.run`, which is not marked safe and so cannot be called from agent code.
- `filesystem.scala`: `requestFileSystem(root)(op: FileSystem^ => T)`, which revokes the capability when the block returns (Sec. 2); `FileEntry^{fs}` handles; root checks, both lexical and after resolving symlinks; and classified paths that can only be read through `readClassified`.
- `process.scala`: `requestExecPermission` / `requestNetwork`, scoped and revoked like the filesystem grant, checking command names and URL hosts against the grant and the harness policy.

Every public member is `@caps.assumeSafe`, so agent code compiled in safe mode can use it. As in the paper, `map` applies the function right away and does not contain exceptions. Process arguments are not inspected, because the paper lists the safety of external commands as a non-goal.

## Main Claims

- **Primary**: The type system statically prevents information leakage and unauthorized side effects regardless of model behavior (prompt injection, misalignment, hallucination)
- **Primary**: Agents can generate capability-safe code with comparable or better task performance than standard tool-calling
- **Secondary**: The approach enables productive work with sensitive data through the `Classified` wrapper and trusted LLM integration
- **Secondary**: Capability scoping prevents capabilities from escaping their intended lifetimes
