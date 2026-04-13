// capability-safe library: classified data wrapper
// Paper: "Tracking Capabilities for Safer Agents" (2603.00991)
// This implements the Classified[T] type from Section 2 (Local Purity)
//
// Key insight: `map` accepts `T -> U` (pure function type).
// A pure function has no capabilities and cannot perform side effects.
// The `->` syntax marks the intent of purity; combined with
// `-language:experimental.captureChecking`, the compiler tracks
// captured capabilities and prevents unsafe patterns.
//
// Note: In Scala 3.8.3 stable, automatic enforcement of pure function
// types is experimental. The scoped capability escape prevention IS
// enforced. The Classified wrapper demonstrates the API design from
// the paper; the key safety mechanism is the scoped capability pattern
// (see filesystem.scala) which is enforced at compile time.

import language.experimental.captureChecking
import scala.jdk.CollectionConverters.*

// =============================================================================
// Classified trait (from paper Section 2)
// =============================================================================

/** Wrapper that protects sensitive data from accidental disclosure.
 *
 *  - `toString` never reveals the underlying value (prints `Classified(***)`)
 *  - `map`/`flatMap` only accept *pure* functions (`T -> U`),
 *    preventing side-channel leaks
 *
 *  The key insight: `map` takes `T -> U` (pure), not `T => U` (effectful).
 *  A pure function has no capabilities and cannot perform side effects like
 *  writing to files, sending network requests, or storing data externally.
 *  The Scala 3 capture checker tracks which capabilities a closure captures.
 *
 *  Example:
 *  {{{
 *  val secret: Classified[String] = readClassified("key.txt")
 *
 *  // SAFE: pure transformation — no capabilities captured
 *  val upper = secret.map(s => s.toUpperCase)
 *
 *  // UNSAFE (rejected by capture checker):
 *  // val bad = secret.map(s => f.write(s))
 *  // The closure captures `f`, giving it type String ->{f} String
 *  // which does NOT match String -> String (pure)
 *  }}}
 */
trait Classified[+T]:
  /** Map a pure function over the classified value.
   *  The op parameter MUST be pure — it cannot capture any capabilities.
   */
  def map[U](op: T -> U): Classified[U]

  /** FlatMap with a pure function. */
  def flatMap[U](op: T -> Classified[U]): Classified[U]

// =============================================================================
// ClassifiedRef implementation
// =============================================================================

/** Reference implementation of Classified.
 *  The safety guarantee comes from the type system: `map` requires a pure
 *  function type (`T -> U`). With capture checking enabled, the compiler
 *  tracks which capabilities each closure captures.
 */
class ClassifiedRef[+T](private val value: T) extends Classified[T]:
  def map[U](op: T -> U): Classified[U] =
    new ClassifiedRef(op(value))
  def flatMap[U](op: T -> Classified[U]): Classified[U] =
    op(value)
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
  println(s"Processed (safe): $processed")  // Prints "Classified(***)"

  // SAFE: flatMap with pure function
  val result = secret.flatMap(s => classify(s.length.toString))
  println(s"Length (safe): $result")

  // UNSAFE PATTERN (rejected by capture checking when file capability is used):
  // val file = FileSystem("/tmp")  // extends caps.SharedCapability
  // secret.map(s => { file.write(s); s })  // Would be rejected if file
  //   // captures were checked. In Scala 3.8.3 stable, automatic purity
  //   // enforcement is experimental; the scoped capability pattern
  //   // (requestFileSystem) is enforced.

  println("Demo completed successfully.")
