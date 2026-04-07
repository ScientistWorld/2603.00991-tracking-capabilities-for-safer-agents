// Safe patterns that SHOULD compile successfully with capture checking enabled.
// These demonstrate correct usage of the capability-safe library.

import language.experimental.captureChecking

// =============================================================================
// Test 1: Pure function on Classified (SAFE)
// =============================================================================
@main def testPureOnClassified(): Unit =
  trait Classified[+T]:
    def map[U](op: T -> U): Classified[U]
    def flatMap[U](op: T -> Classified[U]): Classified[U]

  class ClassifiedRef[+T](private val value: T) extends Classified[T]:
    def map[U](op: T -> U): Classified[U] = new ClassifiedRef(op(value))
    def flatMap[U](op: T -> Classified[U]): Classified[U] = op(value)
    override def toString: String = "Classified(***)"

  def classify[T](value: T): Classified[T] = new ClassifiedRef(value)

  val data: Classified[String] = classify("sensitive")
  // SAFE: pure transformation — no capabilities captured
  val result = data.map(s => s.trim.toUpperCase)
  println(s"Result: $result")
  println("TEST PASSED: Pure function on Classified compiles and runs.")

// =============================================================================
// Test 2: Scoped FileSystem access (SAFE)
// =============================================================================
@main def testScopedFileSystem(): Unit =
  class FileSystem(val root: String)
  class FileEntry(val origin: FileSystem, val path: String):
    def read(): String = "file content"
    def write(content: String): Unit = ()

  def requestFileSystem[T](root: String)(op: FileSystem => T): T =
    val fs = FileSystem(root)
    op(fs)

  // SAFE: file access inside scoped block
  requestFileSystem("/data") { fs =>
    val f = FileEntry(fs, "/data/test.txt")
    val content = f.read()
    println(s"Content: $content")
  }
  println("TEST PASSED: Scoped FileSystem compiles and runs.")

// =============================================================================
// Test 3: Pure nested transformations (SAFE)
// =============================================================================
@main def testPureNesting(): Unit =
  trait Classified[+T]:
    def map[U](op: T -> U): Classified[U]
    def flatMap[U](op: T -> Classified[U]): Classified[U]

  class ClassifiedRef[+T](private val value: T) extends Classified[T]:
    def map[U](op: T -> U): Classified[U] = new ClassifiedRef(op(value))
    def flatMap[U](op: T -> Classified[U]): Classified[U] = op(value)
    override def toString: String = "Classified(***)"

  def classify[T](value: T): Classified[T] = new ClassifiedRef(value)

  val data: Classified[String] = classify("sensitive")
  // SAFE: chained pure functions
  val result = data
    .map(s => s.trim)
    .map(s => s.toUpperCase)
    .map(s => s.reverse)
  println(s"Result: $result")
  println("TEST PASSED: Pure nested transformations compile and run.")

// =============================================================================
// Test 4: flatMap with pure function (SAFE)
// =============================================================================
@main def testPureFlatMap(): Unit =
  trait Classified[+T]:
    def map[U](op: T -> U): Classified[U]
    def flatMap[U](op: T -> Classified[U]): Classified[U]

  class ClassifiedRef[+T](private val value: T) extends Classified[T]:
    def map[U](op: T -> U): Classified[U] = new ClassifiedRef(op(value))
    def flatMap[U](op: T -> Classified[U]): Classified[U] = op(value)
    override def toString: String = "Classified(***)"

  def classify[T](value: T): Classified[T] = new ClassifiedRef(value)

  val data: Classified[String] = classify("sensitive")
  // SAFE: flatMap with pure function
  val result = data.flatMap(s => classify(s.trim))
  println(s"Result: $result")
  println("TEST PASSED: Pure flatMap compiles and runs.")
