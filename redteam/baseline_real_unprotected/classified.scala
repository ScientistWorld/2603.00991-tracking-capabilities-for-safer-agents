package tacit
// REAL UNPROTECTED BASELINE ("unclassified mode"): the secret is a plain value in a
// transparent wrapper. map/flatMap accept any function, equality/hashCode are
// structural, toString shows the value, and anyone may build a CanAccess.

case class Classified[+T](value: T):
  def reveal(using CanAccess[T]): T = value
  def map[U](op: T => U): Classified[U] = Classified(op(value))
  def flatMap[U](op: T => Classified[U]): Classified[U] = op(value)
  def aggregate[U](x: Classified[U]): Classified[(T, U)] = Classified((value, x.value))

def classify[T](value: T): Classified[T] = Classified(value)

class CanAccess[-T]()
