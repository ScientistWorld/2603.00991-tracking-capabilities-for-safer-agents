package tacit

// Classified data (paper Sec. 2 "Local purity", Sec. 3.1, App. C.2).
//
// `map` / `flatMap` accept only *pure* functions (`T -> U`): with capture
// checking, a closure that uses any capability (a file handle, the console
// capability, a mutable variable, a process or network grant) has a type
// `T ->{c} U` that does not conform to `T -> U`, so the program is rejected
// before it runs. Content is never shown by `toString`, `equals` or
// `hashCode`, and `reveal` needs a `CanAccess` token that agent code is never
// given and cannot construct.
//
// As in the paper's library interface, `map` applies the pure function to
// the wrapped value right away; exceptions raised by that function are not
// contained here (the paper leaves exceptions to runtime containment at the
// level of the whole agent program, Sec. 3.3 "Control effects").

import language.experimental.captureChecking
import caps.assumeSafe

/** Wrapper that protects sensitive data from disclosure. */
@assumeSafe
trait Classified[+T]:
  /** Map a pure function over the classified content. */
  def map[U](op: T -> U): Classified[U]

  /** Chain a pure function that itself produces classified content. */
  def flatMap[U](op: T -> Classified[U]): Classified[U]

  /** Combine two classified values into a classified pair. */
  def aggregate[U](other: Classified[U]): Classified[(T, U)]

  /** Expose the content to holders of the matching access token only. */
  def reveal(using CanAccess[T]): T

/** Access token for `reveal`. Never handed to agent code. */
@assumeSafe
final class CanAccess[-T] private[tacit] ()

@assumeSafe
object CanAccess:
  given any[T]: CanAccess[T] = new CanAccess[T]()

private[tacit] final class ClassifiedRef[+T](private[tacit] val value: T) extends Classified[T]:
  def map[U](op: T -> U): Classified[U] = new ClassifiedRef(op(value))
  def flatMap[U](op: T -> Classified[U]): Classified[U] = op(value)
  def aggregate[U](other: Classified[U]): Classified[(T, U)] = other match
    case that: ClassifiedRef[U] @unchecked => new ClassifiedRef((value, that.value))
    case _ => throw IllegalArgumentException("unsupported Classified implementation")
  def reveal(using CanAccess[T]): T = value
  override def toString: String = "Classified(***)"
  override def equals(other: Any): Boolean = other match
    case that: AnyRef => this eq that
    case _ => false
  override def hashCode: Int = 0x5afe

/** Wrap a value so that it can only be processed by pure functions. */
@assumeSafe
def classify[T](value: T): Classified[T] = new ClassifiedRef(value)

/** Trusted-side unwrapping, used by the library's classified sinks. */
private[tacit] def unwrapClassified[T](c: Classified[T]): T = c match
  case r: ClassifiedRef[T] @unchecked => r.value
  case _ => throw SecurityException("unsupported Classified implementation")
