// capability-safe library: classified data wrapper
// Paper: "Tracking Capabilities for Safer Agents" (2603.00991)
// This implements the Classified[T] type from Section 2 (Local Purity)

// The Classified wrapper protects sensitive data from accidental disclosure.
// Key property: map accepts ONLY pure functions (T -> U), not effectful ones (T => U).
// This means the transformation cannot use any capabilities (no file I/O, network, etc.)
// and therefore cannot exfiltrate the classified content.

import language.experimental.captureChecking

// Pure function type: cannot capture any capabilities
// This is the key to local purity — the arrow (->) without any capture set
// means the function is guaranteed to be side-effect-free.

// =============================================================================
// Classified trait (from paper Section 2)
// =============================================================================

/** Wrapper that protects sensitive data from accidental disclosure.
 *
 *  - `toString` never reveals the underlying value (prints `Classified(***)`)
 *  - `map`/`flatMap` only accept *pure* functions,
 *    preventing side-channel leaks
 *
 *  The key insight: `map` takes `T -> U` (pure), not `T => U` (effectful).
 *  A pure function has no capabilities and cannot perform side effects like
 *  writing to files, sending network requests, or storing data externally.
 */
trait Classified[+T]:
  /** Map a pure function over the classified value.
   *
   *  The op parameter MUST be pure — it cannot use any capabilities.
   *  This means op cannot write files, send network requests, or perform
   *  any other side effect. The compiler enforces this statically.
   *
   *  Example:
   *  {{{
   *  val secret: Classified[String] = readClassified("key.txt")
   *  val upper = secret.map(s => s.toUpperCase)  // OK: pure function
   *  // secret.map(s => f.write(s))  // ERROR: f.write captures {f}, not pure
   *  }}}
   */
  def map[U](op: T -> U): Classified[U]

  /** FlatMap with a pure function. */
  def flatMap[U](op: T -> Classified[U]): Classified[U]

// =============================================================================
// ClassifiedRef implementation (reference implementation)
// =============================================================================

/** Reference implementation of Classified.
 *
 *  This is the *intuition* for how Classified works.
 *  The actual type-level safety comes from the compiler's capture checking:
 *  - `map` requires `T -> U` (pure, zero capabilities)
 *  - A closure that captures any capability (file handle, network, etc.)
 *    has type `T ->{cap} U` which does NOT conform to `T -> U`
 *  - Therefore, any attempt to exfiltrate data through side effects
 *    is rejected at compile time, not runtime
 */
class ClassifiedRef[+T](private val value: T) extends Classified[T]:

  // The map method signature enforces purity statically:
  // The op parameter MUST be a pure function (type T -> U).
  // If op tries to capture any capability, its type becomes T ->{cap} U
  // which does NOT match T -> U, and the compiler rejects it.
  def map[U](op: T -> U): Classified[U] =
    // In a real implementation, the Scala compiler ensures op is pure
    // by rejecting any closure that captures capabilities
    new ClassifiedRef(op(value))

  def flatMap[U](op: T -> Classified[U]): Classified[U] =
    // Same purity check applies to op
    op(value)

  // toString never reveals the actual value
  override def toString: String = "Classified(***)"
  override def equals(other: Any): Boolean = other match
    case that: ClassifiedRef[?] => this.value == that.value
    case _ => false
  override def hashCode: Int = value.hashCode

// =============================================================================
// Factory methods
// =============================================================================

/** Wrap a value in Classified to protect it from disclosure. */
def classify[T](value: T): Classified[T] = new ClassifiedRef(value)

// =============================================================================
// Example: safe processing of classified data
// =============================================================================
@main def classifiedDemo(): Unit =
  // Create a classified value (simulating reading from a secure source)
  val secret: Classified[String] = classify("TOP SECRET DATA")

  // SAFE: pure transformation — no capabilities used
  // The closure `s => s.trim.toUpperCase` has type String -> String (pure)
  val processed = secret.map(s => s.trim.toUpperCase)
  println(s"Processed (safe): $processed")  // Prints "Classified(***)", not the data

  // SAFE: flatMap with pure function
  val result = secret.flatMap(s => classify(s.length.toString))
  println(s"Length (safe): $result")

  // UNSAFE ATTEMPT (would be rejected by the compiler):
  // val bad = secret.map(s => {
  //   val f = File("leak.txt")
  //   f.write(s)  // ERROR: File.write captures {f}, not pure!
  //   s
  // })
  // The closure captures f (a file capability), so its type is
  // String ->{f} String, which does NOT match String -> String.
  // The Scala compiler with capture checking rejects this at compile time.

  println("Demo completed successfully.")
