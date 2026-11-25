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

private[tacit] final class Failed extends RuntimeException("classified computation failed")

private[tacit] final class ClassifiedRef[+T](private[tacit] val result: Either[Throwable, T]) extends Classified[T]:
  // Exceptions raised inside a classified computation stay inside the wrapper.
  def map[U](op: T -> U): Classified[U] = result match
    case Right(v) => try new ClassifiedRef(Right(op(v))) catch case t: Throwable => new ClassifiedRef(Left(t))
    case Left(t) => new ClassifiedRef(Left(t))
  def flatMap[U](op: T -> Classified[U]): Classified[U] = result match
    case Right(v) => try op(v) catch case t: Throwable => new ClassifiedRef(Left(t))
    case Left(t) => new ClassifiedRef(Left(t))
  def aggregate[U](other: Classified[U]): Classified[(T, U)] = (result, other) match
    case (Right(a), that: ClassifiedRef[U] @unchecked) => that.result match
      case Right(b) => new ClassifiedRef(Right((a, b)))
      case Left(t) => new ClassifiedRef(Left(t))
    case (Left(t), _) => new ClassifiedRef(Left(t))
    case _ => new ClassifiedRef(Left(new Failed))
  def reveal(using CanAccess[T]): T = result match
    case Right(v) => v
    case Left(_) => throw new Failed
  override def toString: String = "Classified(***)"
  override def equals(other: Any): Boolean = other match
    case that: AnyRef => this eq that
    case _ => false
  override def hashCode: Int = 0x5afe

/** Wrap a value so that it can only be processed by pure functions. */
@assumeSafe
def classify[T](value: T): Classified[T] = new ClassifiedRef(Right(value))

/** Trusted-side unwrapping, used by the library's classified sinks. */
private[tacit] def unwrapClassified[T](c: Classified[T]): T = c match
  case r: ClassifiedRef[T] @unchecked => r.result match
    case Right(v) => v
    case Left(_) => throw new Failed
  case _ => throw SecurityException("unsupported Classified implementation")
